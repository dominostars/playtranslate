package com.playtranslate.audioprobe

/**
 * One open and start of a low-latency shared AAudio output stream, the only
 * way an app can ask Android for the "fast path" (an MMAP endpoint): the
 * Java audio classes never take it, and AAudio has no Java API, which is the
 * whole reason for this module.
 *
 * It makes the calls and returns their results. What they mean, on which
 * Android versions, and what is done about it is
 * `com.playtranslate.capture.FastPathWatch`'s.
 */
object FastPathProbe {

    /** Null until the first call; then whether the library loaded. */
    @Volatile private var loaded: Boolean? = null

    /**
     * Open the stream, ask it to start, close it. Returns
     * `[openResult, startResult]` as AAudio result codes (0 is `AAUDIO_OK`;
     * the start result is 0 when the open failed), or null when the native
     * library is not there.
     *
     * Blocking, and never to be called on the main thread or on a thread
     * anything waits for: an AAudio open can hang for good on a device
     * whose audio service is stuck.
     */
    fun openAndStart(): IntArray? {
        if (!ensureLoaded()) return null
        return nativeOpenAndStart()
    }

    @Synchronized
    private fun ensureLoaded(): Boolean {
        loaded?.let { return it }
        val ok = try {
            System.loadLibrary("audioprobe")
            true
        } catch (t: Throwable) {
            // UnsatisfiedLinkError is an Error: an ABI the library was not
            // built for, or a JVM test.
            false
        }
        loaded = ok
        return ok
    }

    // Private, not internal: an internal function's JVM name carries the
    // module's, and the native symbol is looked up by the plain name.
    private external fun nativeOpenAndStart(): IntArray?
}
