/*
 * One open-and-start of a low-latency shared AAudio output stream, for
 * com.playtranslate.audioprobe.FastPathProbe. What the two results mean is
 * the caller's to say (com.playtranslate.capture.FastPathWatch); this file
 * only makes the calls and hands their results back.
 *
 * No data callback and nothing written: the stream is asked to start and is
 * closed at once, so it never plays a frame of its own.
 */
#include <aaudio/AAudio.h>
#include <jni.h>

JNIEXPORT jintArray JNICALL
Java_com_playtranslate_audioprobe_FastPathProbe_nativeOpenAndStart(JNIEnv *env, jobject thiz) {
    (void) thiz;
    /* [0] = the open's result, [1] = requestStart's (left 0 when no stream
     * opened, which the open result already says). */
    jint results[2] = {AAUDIO_OK, AAUDIO_OK};

    AAudioStreamBuilder *builder = NULL;
    aaudio_result_t opened = AAudio_createStreamBuilder(&builder);
    if (opened == AAUDIO_OK && builder == NULL) opened = AAUDIO_ERROR_NO_MEMORY;

    if (opened == AAUDIO_OK) {
        AAudioStream *stream = NULL;
        AAudioStreamBuilder_setDirection(builder, AAUDIO_DIRECTION_OUTPUT);
        AAudioStreamBuilder_setPerformanceMode(builder, AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
        AAudioStreamBuilder_setSharingMode(builder, AAUDIO_SHARING_MODE_SHARED);
        /* Rate, channels, format and device stay unspecified: an existing
         * shared endpoint is matched on the ones a request names, so naming
         * none matches whichever one is open. */
        opened = AAudioStreamBuilder_openStream(builder, &stream);
        AAudioStreamBuilder_delete(builder);
        if (opened == AAUDIO_OK && stream == NULL) opened = AAUDIO_ERROR_INTERNAL;

        if (opened == AAUDIO_OK) {
            results[1] = AAudioStream_requestStart(stream);
            if (results[1] == AAUDIO_OK) AAudioStream_requestStop(stream);
            AAudioStream_close(stream);
        }
    }
    results[0] = opened;

    jintArray out = (*env)->NewIntArray(env, 2);
    if (out != NULL) (*env)->SetIntArrayRegion(env, out, 0, 2, results);
    return out;
}
