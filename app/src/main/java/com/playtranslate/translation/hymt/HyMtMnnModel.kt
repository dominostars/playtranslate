package com.playtranslate.translation.hymt

import android.content.Context
import android.util.Log
import com.playtranslate.language.CatalogEntry
import com.playtranslate.language.LanguagePackCatalogLoader
import com.playtranslate.translation.llm.ModelHelper
import com.playtranslate.translation.llm.MultiFileSha
import com.playtranslate.translation.llm.humanSize
import java.io.File

/**
 * Paths and install state of a Hunyuan-MT model in MNN format. The three
 * generations the app knows ([HyMtModel] 1.5, [HyMt2Model], [HyMt3Model])
 * install the same way and differ only in their catalog entry and their
 * folder, so each is an object of this class.
 *
 * **Directory mode.** MNN's `Llm::createLLM` expects a `config.json` inside
 * the model dir alongside `llm.mnn`, `llm.mnn.weight` and the tokenizer, so
 * [file] is the model's *directory* under `noBackupFilesDir/models/`, not a
 * single file. Each generation has its own folder, so a retired model a user
 * keeps stays a working install beside its successor.
 *
 * **MultiFile distribution.** The catalog entry lists individual files (each
 * with its own url + size + sha256);
 * [com.playtranslate.translation.llm.OnDeviceLlmDownloader] fetches each in
 * sequence, verifies it, renames it inside `<finalDir>.tmp/`, then writes an
 * aggregate-SHA sentinel and safe-swaps the folder into place.
 *
 * **Install state.** After a successful install the folder holds `.sentinel`
 * with the aggregate SHA of the catalog's `files` list
 * ([MultiFileSha.aggregate], which hashes each file's path and sha256, never
 * its url or size). [isInstalled] derives the expected aggregate from the
 * *current* catalog and compares: an edit to a file's sha or path, or a file
 * added or removed, makes every existing copy read as not installed, while a
 * url change does not.
 */
sealed class HyMtMnnModel(
    final override val catalogKey: String,
    /** Folder name under `noBackupFilesDir/models/`. */
    private val dirName: String,
) : ModelHelper {

    override fun catalogEntry(ctx: Context): CatalogEntry? =
        LanguagePackCatalogLoader.entryForKey(ctx, catalogKey)

    override fun file(ctx: Context): File =
        File(ctx.noBackupFilesDir, "models/$dirName").also { it.parentFile?.mkdirs() }

    override fun isDirectoryMode(): Boolean = true

    /**
     * The path passed to `Llm::createLLM` — the model directory's
     * `config.json`. Convenience getter; not on the [ModelHelper] interface
     * because file-mode helpers wouldn't use it.
     */
    fun configFile(ctx: Context): File = File(file(ctx), "config.json")

    override fun isInstalled(ctx: Context): Boolean {
        val entry = catalogEntry(ctx) ?: return false
        // MultiFile entries have a null top-level sha256 by design — the
        // expected sentinel value comes from the aggregate-SHA util. The
        // single-file/single-zip fallback is kept so this function never
        // short-circuits on a legitimately null sha256.
        val expected = entry.files?.let { MultiFileSha.aggregate(it) }
            ?: entry.sha256
            ?: return false
        val dir = file(ctx)
        if (!dir.exists() || !dir.isDirectory) return false
        val sentinel = File(dir, SENTINEL_FILENAME)
        if (!sentinel.exists()) return false
        return try {
            sentinel.readText().trim().equals(expected, ignoreCase = true)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read sentinel at ${sentinel.absolutePath}: ${e.message}")
            false
        }
    }

    /**
     * Total expected bytes the user will need to download. For MultiFile
     * entries the catalog's top-level `size` is purely cosmetic (a
     * sum-of-files for human-readable JSON); we compute the authoritative
     * value on read so the storage preflight and "size" label can't drift
     * if the editor forgets to keep the top-level field in sync.
     */
    override fun expectedSize(ctx: Context): Long {
        val entry = catalogEntry(ctx) ?: return 0L
        return entry.files?.sumOf { it.size } ?: entry.size
    }

    override fun humanSize(ctx: Context): String = humanSize(ctx, expectedSize(ctx))

    override fun delete(ctx: Context): Boolean {
        val dirGone = file(ctx).let {
            if (!it.exists()) true else it.deleteRecursively()
        }
        val partialGone = partialFile(ctx).let { if (!it.exists()) true else it.delete() }
        // Tmp staging directory (mid-install kill artifact) also wiped here so
        // a successful delete clears all related on-disk state.
        val tmpGone = File(file(ctx).parentFile, "${file(ctx).name}.tmp").let {
            if (!it.exists()) true else it.deleteRecursively()
        }
        return dirGone && partialGone && tmpGone
    }

    private companion object {
        /** Written by the downloader after a successful install + swap;
         *  absent or different means an in-progress or stale install. */
        const val SENTINEL_FILENAME = ".sentinel"
        const val TAG = "HyMtMnnModel"
    }
}
