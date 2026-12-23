// mnn_host: the app's MNN engine, run on a Mac.
//
//   mnn_host config [--mmap-dir DIR]
//   mnn_host chat   --model DIR --prompts FILE --out FILE
//                   [--mode reuse|noreuse] [--no-snapshot] [--mmap-dir DIR] [--limit N]
//   mnn_host infer  --model FILE --out DIR --input NAME:DTYPE:SHAPE[:FILL] ...
//                   [--precision 0|1|2] [--threads N] [--module --outputs A,B]
//
// `chat` runs a shipped LLM bundle over prompts dumped from the app
// (MnnPromptDumpTest) through mnn_chat_core.hpp: the config and the call
// order are the app's own code, not a copy. `infer` loads a fixed-graph model
// (OCR, the voice model) the way mnn_infer.cpp does and writes its outputs
// for seeded inputs, to compare two runtimes tensor by tensor.
//
// Results go to --out, never stdout: MNN prints its own lines there.

#include <cctype>
#include <chrono>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <fstream>
#include <iostream>
#include <map>
#include <memory>
#include <sstream>
#include <string>
#include <vector>

#include <MNN/Interpreter.hpp>
#include <MNN/MNNForwardType.h>
#include <MNN/Tensor.hpp>
#include <MNN/expr/Expr.hpp>
#include <MNN/expr/ExprCreator.hpp>
#include <MNN/expr/Module.hpp>

#include "rapidjson/document.h"
#include "rapidjson/stringbuffer.h"
#include "rapidjson/writer.h"

#include "mnn_chat_core.hpp"

using MNN::Transformer::Llm;
using MNN::Transformer::LlmStatus;

namespace {

[[noreturn]] void die(const std::string &message) {
    std::cerr << "mnn_host: " << message << std::endl;
    std::exit(2);
}

// ---------------------------------------------------------------------------
// Arguments: --name value pairs, flags, and repeatable --input.
// ---------------------------------------------------------------------------

struct Args {
    std::map<std::string, std::string> values;
    std::map<std::string, bool> flags;
    std::vector<std::string> inputs;

    static Args parse(int argc, char **argv, int first) {
        static const char *kFlags[] = {"--no-snapshot", "--module"};
        Args args;
        for (int i = first; i < argc; ++i) {
            const std::string name = argv[i];
            bool isFlag = false;
            for (const char *flag : kFlags) isFlag = isFlag || name == flag;
            if (isFlag) {
                args.flags[name] = true;
                continue;
            }
            if (name.rfind("--", 0) != 0 || i + 1 >= argc) die("bad argument: " + name);
            const std::string value = argv[++i];
            if (name == "--input") {
                args.inputs.push_back(value);
            } else {
                args.values[name] = value;
            }
        }
        return args;
    }

    std::string get(const std::string &name, const std::string &fallback = "") const {
        const auto it = values.find(name);
        return it == values.end() ? fallback : it->second;
    }

    std::string require(const std::string &name) const {
        const auto it = values.find(name);
        if (it == values.end()) die("missing " + name);
        return it->second;
    }

    bool flag(const std::string &name) const { return flags.count(name) > 0; }
};

int64_t nowUs() {
    return std::chrono::duration_cast<std::chrono::microseconds>(
            std::chrono::steady_clock::now().time_since_epoch()).count();
}

const char *statusName(LlmStatus status) {
    switch (status) {
        case LlmStatus::NOT_LOADED:          return "NOT_LOADED";
        case LlmStatus::RUNNING:             return "RUNNING";
        case LlmStatus::NORMAL_FINISHED:     return "NORMAL_FINISHED";
        case LlmStatus::MAX_TOKENS_FINISHED: return "MAX_TOKENS_FINISHED";
        case LlmStatus::USER_CANCEL:         return "USER_CANCEL";
        case LlmStatus::INTERNAL_ERROR:      return "INTERNAL_ERROR";
        case LlmStatus::TIMEOUT:             return "TIMEOUT";
        default:                             return "UNKNOWN";
    }
}

// ---------------------------------------------------------------------------
// chat
// ---------------------------------------------------------------------------

struct PromptRecord {
    int id = 0;
    std::string system;
    std::string user;
    int maxNewTokens = 0;
};

std::vector<PromptRecord> readPrompts(const std::string &path, int limit) {
    std::ifstream in(path);
    if (!in) die("cannot read " + path);
    std::vector<PromptRecord> records;
    std::string line;
    while (std::getline(in, line)) {
        if (line.empty()) continue;
        if (limit > 0 && static_cast<int>(records.size()) >= limit) break;
        rapidjson::Document doc;
        doc.Parse(line.c_str(), line.size());
        if (doc.HasParseError() || !doc.IsObject()) die("bad prompt line in " + path);
        PromptRecord record;
        record.id = doc["id"].GetInt();
        record.system.assign(doc["system"].GetString(), doc["system"].GetStringLength());
        record.user.assign(doc["user"].GetString(), doc["user"].GetStringLength());
        record.maxNewTokens = doc["max_new_tokens"].GetInt();
        records.push_back(std::move(record));
    }
    return records;
}

// A system prefill that leaves the linear-attention snapshot unarmed:
// ptmnn::prefillSystem without its snapshotLinearState() call. It makes a
// patched engine take the path an unpatched one takes on every rewind, which
// on MNN 3.6.2 is upstream's own replay of the kept tokens: the reference the
// snapshot patch is checked against. On the 3.5.0 fork that path leaves a
// mixed-attention model's state polluted, so the switch means nothing there.
ptmnn::SystemPrefill prefillSystemUnarmed(Llm &llm, const std::string &block) {
    llm.reset();
    std::ostringstream sink;
    llm.response(block, &sink, nullptr, /*max_new_tokens=*/0);
    ptmnn::SystemPrefill result;
    result.boundary = llm.getCurrentHistory();
    const auto *ctx = llm.getContext();
    result.ok = !(ctx && ctx->status == LlmStatus::INTERNAL_ERROR);
    return result;
}

int runChat(const Args &args) {
    std::string model = args.require("--model");
    // The app hands Llm::createLLM the model directory's config.json.
    if (model.size() < 5 || model.compare(model.size() - 5, 5, ".json") != 0) model += "/config.json";
    const std::string mode = args.get("--mode", "reuse");
    if (mode != "reuse" && mode != "noreuse") die("--mode is reuse or noreuse");
    const bool reuse = mode == "reuse";
    const bool armSnapshot = !args.flag("--no-snapshot");
    const std::string mmapDir = args.get("--mmap-dir");
    const auto prompts = readPrompts(args.require("--prompts"), std::atoi(args.get("--limit", "0").c_str()));
    std::ofstream out(args.require("--out"));
    if (!out) die("cannot write " + args.require("--out"));

    // Load: MnnChatImpl.loadModel's createLLM, then prepare()'s set_config + load.
    const int64_t loadStart = nowUs();
    std::unique_ptr<Llm> llm(Llm::createLLM(model));
    if (!llm) die("Llm::createLLM returned null for " + model);
    if (!llm->set_config(ptmnn::runtimeConfigJson(mmapDir))) die("Llm::set_config failed");
    if (!llm->load()) die("Llm::load() returned false");
    const int64_t loadUs = nowUs() - loadStart;
    std::cerr << "mnn_host: loaded " << model << " in " << loadUs / 1000 << " ms, mmap="
              << (mmapDir.empty() ? "off" : "on") << ", mode=" << mode
              << (armSnapshot ? "" : ", snapshot unarmed") << std::endl;

    // Per prompt: MnnTranslator.prefillSystemIfChanged, then sendUserPrompt.
    bool haveSystem = false;
    std::string lastSystem;
    size_t boundary = 0;
    int failures = 0;
    for (const PromptRecord &prompt : prompts) {
        const int64_t start = nowUs();
        bool prefillOk = true;
        if (!reuse || !haveSystem || prompt.system != lastSystem) {
            const ptmnn::SystemPrefill prefill = armSnapshot
                    ? ptmnn::prefillSystem(*llm, prompt.system)
                    : prefillSystemUnarmed(*llm, prompt.system);
            boundary = prefill.boundary;
            prefillOk = prefill.ok;
            lastSystem = prompt.system;
            haveSystem = true;
        } else {
            ptmnn::rewindToSystem(*llm, boundary);
        }
        const ptmnn::Generation gen = ptmnn::generate(*llm, prompt.user, prompt.maxNewTokens);
        const int64_t wallUs = nowUs() - start;
        if (!prefillOk || gen.status == LlmStatus::INTERNAL_ERROR) ++failures;

        rapidjson::StringBuffer buffer;
        rapidjson::Writer<rapidjson::StringBuffer> writer(buffer);
        writer.StartObject();
        writer.Key("id");               writer.Int(prompt.id);
        writer.Key("text");             writer.String(gen.text.c_str(), static_cast<rapidjson::SizeType>(gen.text.size()));
        writer.Key("status");           writer.String(statusName(gen.status));
        writer.Key("prefill_ok");       writer.Bool(prefillOk);
        writer.Key("system_tokens");    writer.Uint64(boundary);
        writer.Key("prompt_tokens");    writer.Int(gen.promptTokens);
        writer.Key("prefill_us");       writer.Int64(gen.prefillUs);
        writer.Key("generated_tokens"); writer.Int(gen.generatedTokens);
        writer.Key("decode_us");        writer.Int64(gen.decodeUs);
        writer.Key("wall_us");          writer.Int64(wallUs);
        writer.EndObject();
        out << buffer.GetString() << "\n";
        out.flush();
        // A full disk fails the write and nothing else: without this the run
        // would go on to the end and leave a short file that looks finished.
        if (!out) die("could not write prompt " + std::to_string(prompt.id) + " to --out (is the disk full?)");
    }
    std::cerr << "mnn_host: " << prompts.size() << " prompts, " << failures << " engine failures" << std::endl;
    return failures == 0 ? 0 : 1;
}

// ---------------------------------------------------------------------------
// infer
// ---------------------------------------------------------------------------

// One --input: NAME:DTYPE:SHAPE[:FILL]. NAME "-" is the model's sole input
// (the path MnnInterpreter.run takes). DTYPE is float or int32. SHAPE is
// 1x3x48x320, or "scalar". FILL is "rand" (seeded values in [0,1), the
// default for float), "const=V" (every element V), or "values=A,B,..." (the
// elements in order, repeated if the tensor is longer).
struct InputSpec {
    std::string name;
    bool isFloat = true;
    std::vector<int> dims;
    bool random = true;
    std::vector<double> values = {0};

    static InputSpec parse(const std::string &text) {
        std::vector<std::string> parts;
        std::stringstream stream(text);
        for (std::string part; std::getline(stream, part, ':');) parts.push_back(part);
        if (parts.size() < 3 || parts.size() > 4) die("--input is NAME:DTYPE:SHAPE[:FILL], got " + text);
        InputSpec spec;
        spec.name = parts[0];
        if (parts[1] == "float") spec.isFloat = true;
        else if (parts[1] == "int32") spec.isFloat = false;
        else die("dtype is float or int32, got " + parts[1]);
        if (parts[2] != "scalar") {
            std::stringstream dims(parts[2]);
            for (std::string dim; std::getline(dims, dim, 'x');) spec.dims.push_back(std::atoi(dim.c_str()));
        }
        spec.random = spec.isFloat;
        if (parts.size() == 4) {
            if (parts[3] == "rand") {
                spec.random = true;
            } else if (parts[3].rfind("const=", 0) == 0) {
                spec.random = false;
                spec.values = {std::atof(parts[3].c_str() + 6)};
            } else if (parts[3].rfind("values=", 0) == 0) {
                spec.random = false;
                spec.values.clear();
                std::stringstream list(parts[3].substr(7));
                for (std::string value; std::getline(list, value, ',');) spec.values.push_back(std::atof(value.c_str()));
                if (spec.values.empty()) die("values= needs at least one value");
            } else {
                die("fill is rand, const=V or values=A,B,..., got " + parts[3]);
            }
        }
        return spec;
    }

    size_t count() const {
        size_t n = 1;
        for (int dim : dims) n *= static_cast<size_t>(dim);
        return n;
    }
};

// The same values on every run and every runtime: xorshift64*, seeded per
// input from its position.
struct Fill {
    uint64_t state;
    explicit Fill(uint64_t seed) : state(seed * 0x9E3779B97F4A7C15ull + 0x2545F4914F6CDD1Dull) {}
    double next() {
        state ^= state >> 12;
        state ^= state << 25;
        state ^= state >> 27;
        return static_cast<double>((state * 0x2545F4914F6CDD1Dull) >> 11) / 9007199254740992.0;
    }
};

std::vector<float> floatValues(const InputSpec &spec, uint64_t seed) {
    std::vector<float> values(spec.count());
    Fill fill(seed);
    for (size_t i = 0; i < values.size(); ++i) {
        values[i] = static_cast<float>(spec.random ? fill.next() : spec.values[i % spec.values.size()]);
    }
    return values;
}

std::vector<int32_t> intValues(const InputSpec &spec, uint64_t seed) {
    std::vector<int32_t> values(spec.count());
    Fill fill(seed);
    for (size_t i = 0; i < values.size(); ++i) {
        values[i] = static_cast<int32_t>(spec.random ? fill.next() * 1000.0 : spec.values[i % spec.values.size()]);
    }
    return values;
}

std::string safeName(std::string name) {
    for (char &c : name) {
        if (!(std::isalnum(static_cast<unsigned char>(c)) || c == '-' || c == '_' || c == '.')) c = '_';
    }
    return name.empty() ? "output" : name;
}

// One output tensor: raw little-endian values in <out>/<name>.bin, and its
// name, dtype and shape as a line of <out>/outputs.jsonl.
void writeOutput(const std::string &outDir, std::ofstream &index, const std::string &name, bool isFloat,
                 const std::vector<int> &shape, const void *data, size_t count) {
    const std::string file = safeName(name) + ".bin";
    std::ofstream bin(outDir + "/" + file, std::ios::binary);
    if (!bin) die("cannot write " + outDir + "/" + file);
    bin.write(static_cast<const char *>(data), static_cast<std::streamsize>(count * 4));
    rapidjson::StringBuffer buffer;
    rapidjson::Writer<rapidjson::StringBuffer> writer(buffer);
    writer.StartObject();
    writer.Key("name");  writer.String(name.c_str());
    writer.Key("dtype"); writer.String(isFloat ? "float" : "int32");
    writer.Key("shape"); writer.StartArray();
    for (int dim : shape) writer.Int(dim);
    writer.EndArray();
    writer.Key("count"); writer.Uint64(count);
    writer.Key("file");  writer.String(file.c_str());
    writer.EndObject();
    index << buffer.GetString() << "\n";
}

// MnnInterpreter's path (mnn_infer.cpp nativeCreate / nativeRun / nativeRunMulti):
// the Session API on the CPU, the caller's thread count and precision flag.
int runSession(const Args &args, const std::vector<InputSpec> &specs, const std::string &outDir, std::ofstream &index) {
    const std::string model = args.require("--model");
    std::shared_ptr<MNN::Interpreter> net(MNN::Interpreter::createFromFile(model.c_str()), MNN::Interpreter::destroy);
    if (!net) die("Interpreter::createFromFile returned null for " + model);

    MNN::ScheduleConfig config;
    config.type = MNN_FORWARD_CPU;
    const int threads = std::atoi(args.get("--threads", "4").c_str());
    config.numThread = threads > 0 ? threads : 4;
    MNN::BackendConfig backendConfig;
    switch (std::atoi(args.get("--precision", "0").c_str())) {
        case 1:  backendConfig.precision = MNN::BackendConfig::Precision_High; break;
        case 2:  backendConfig.precision = MNN::BackendConfig::Precision_Low; break;
        default: backendConfig.precision = MNN::BackendConfig::Precision_Normal; break;
    }
    backendConfig.power = MNN::BackendConfig::Power_Normal;
    config.backendConfig = &backendConfig;
    MNN::Session *session = net->createSession(config);
    if (!session) die("createSession returned null for " + model);

    const std::map<std::string, MNN::Tensor *> inputs = net->getSessionInputAll(session);
    std::vector<MNN::Tensor *> targets;
    for (const InputSpec &spec : specs) {
        MNN::Tensor *target = nullptr;
        if (spec.name == "-") {
            target = net->getSessionInput(session, nullptr);
        } else {
            const auto it = inputs.find(spec.name);
            if (it != inputs.end()) target = it->second;
        }
        if (!target) {
            std::string known;
            for (const auto &entry : inputs) known += " " + entry.first;
            die("model has no input " + spec.name + "; inputs:" + known);
        }
        net->resizeTensor(target, spec.dims);
        targets.push_back(target);
    }
    net->resizeSession(session);

    for (size_t i = 0; i < specs.size(); ++i) {
        const InputSpec &spec = specs[i];
        // CAFFE = NCHW; the copy handles the backend's internal NC4HW4 layout.
        std::unique_ptr<MNN::Tensor> host(new MNN::Tensor(targets[i], MNN::Tensor::CAFFE));
        if (spec.isFloat) {
            const auto values = floatValues(spec, i + 1);
            std::memcpy(host->host<float>(), values.data(), values.size() * sizeof(float));
        } else {
            const auto values = intValues(spec, i + 1);
            std::memcpy(host->host<int32_t>(), values.data(), values.size() * sizeof(int32_t));
        }
        targets[i]->copyFromHostTensor(host.get());
    }

    const MNN::ErrorCode code = net->runSession(session);
    if (code != MNN::NO_ERROR) die("runSession failed with code " + std::to_string(static_cast<int>(code)));

    for (const auto &entry : net->getSessionOutputAll(session)) {
        MNN::Tensor *tensor = entry.second;
        std::unique_ptr<MNN::Tensor> host(new MNN::Tensor(tensor, MNN::Tensor::CAFFE));
        tensor->copyToHostTensor(host.get());
        const bool isFloat = host->getType().code == halide_type_float;
        writeOutput(outDir, index, entry.first, isFloat, host->shape(), host->host<void>(),
                    static_cast<size_t>(host->elementSize()));
    }
    return 0;
}

// MnnModule's path (mnn_infer.cpp MnnModule_nativeCreate / nativeForward): the
// Express Module API with MNN's default config, inputs as constants in the
// order given.
int runModule(const Args &args, const std::vector<InputSpec> &specs, const std::string &outDir, std::ofstream &index) {
    const std::string model = args.require("--model");
    std::vector<std::string> inputNames;
    for (const InputSpec &spec : specs) inputNames.push_back(spec.name);
    std::vector<std::string> outputNames;
    std::stringstream outputs(args.require("--outputs"));
    for (std::string name; std::getline(outputs, name, ',');) outputNames.push_back(name);

    std::shared_ptr<MNN::Express::Module> module(
            MNN::Express::Module::load(inputNames, outputNames, model.c_str()), MNN::Express::Module::destroy);
    if (!module) die("Module::load returned null for " + model);

    std::vector<MNN::Express::VARP> vars;
    for (size_t i = 0; i < specs.size(); ++i) {
        const InputSpec &spec = specs[i];
        if (spec.isFloat) {
            const auto values = floatValues(spec, i + 1);
            vars.push_back(MNN::Express::_Const(values.data(), spec.dims, MNN::Express::NCHW, halide_type_of<float>()));
        } else {
            const auto values = intValues(spec, i + 1);
            vars.push_back(MNN::Express::_Const(values.data(), spec.dims, MNN::Express::NCHW, halide_type_of<int32_t>()));
        }
    }
    const std::vector<MNN::Express::VARP> outs = module->onForward(vars);
    if (outs.empty()) die("onForward returned no outputs");
    for (size_t i = 0; i < outs.size(); ++i) {
        const auto *info = outs[i]->getInfo();
        if (!info) die("output " + std::to_string(i) + " has no info");
        const bool isFloat = info->type.code == halide_type_float;
        const void *data = isFloat ? static_cast<const void *>(outs[i]->readMap<float>())
                                   : static_cast<const void *>(outs[i]->readMap<int32_t>());
        const std::string name = i < outputNames.size() ? outputNames[i] : "output" + std::to_string(i);
        writeOutput(outDir, index, name, isFloat, info->dim, data, info->size);
    }
    return 0;
}

int runInfer(const Args &args) {
    if (args.inputs.empty()) die("infer needs at least one --input");
    std::vector<InputSpec> specs;
    for (const std::string &text : args.inputs) specs.push_back(InputSpec::parse(text));
    const std::string outDir = args.require("--out");
    std::ofstream index(outDir + "/outputs.jsonl");
    if (!index) die("cannot write " + outDir + "/outputs.jsonl (does the folder exist?)");
    return args.flag("--module") ? runModule(args, specs, outDir, index) : runSession(args, specs, outDir, index);
}

} // namespace

int main(int argc, char **argv) {
    if (argc < 2) die("usage: mnn_host config|chat|infer ... (see the top of mnn_host.cpp)");
    const std::string command = argv[1];
    const Args args = Args::parse(argc, argv, 2);
    if (command == "config") {
        std::cout << ptmnn::runtimeConfigJson(args.get("--mmap-dir")) << std::endl;
        return 0;
    }
    if (command == "chat") return runChat(args);
    if (command == "infer") return runInfer(args);
    die("unknown command " + command);
}
