package com.playtranslate

import android.content.pm.PackageManager

/**
 * Where a card is saved: an Anki app and a deck of that app's collection,
 * read in one step ([Prefs.ankiDeckTarget]). A deck id names nothing
 * outside its own app, and seconds pass between a Save tap and the insert
 * (audio, the words, the screenshot's crop), in which the user can choose
 * another app. So the two travel as one value from the tap to the
 * provider: nothing on the way can be handed a deck without its app, or
 * read the app again.
 */
data class AnkiDeckTarget(val app: AnkiApp, val deckId: Long) {
    /** A deck is picked ([deckId] is -1 while none is). */
    val hasDeck: Boolean get() = deckId >= 0L
}

/**
 * An app PlayTranslate can save cards to: AnkiDroid, or a fork of it that
 * serves the same content-provider API under its own package id. A fork
 * names its provider authority and its permission after that id, so the
 * id is all that tells two of them apart.
 *
 * Android lets an app ask only for permissions its own manifest lists, and
 * sees only the packages its `<queries>` name. Every entry here therefore
 * needs its `<uses-permission>` and its `<queries><package>` line in the
 * manifest; `AnkiAppTest` fails for an entry without the permission line.
 */
enum class AnkiApp(
    val packageName: String,
    /** The app's own name: a brand, shown as it is in every language. */
    val label: String,
    /** Where a user without the app gets it. */
    val downloadUrl: String,
) {
    ANKIDROID(
        packageName = "com.ichi2.anki",
        label = "AnkiDroid",
        downloadUrl = "https://play.google.com/store/apps/details?id=com.ichi2.anki",
    ),

    /** kuma3 Anki: its release builds are `io.github.pedrubik2000.kuma3`,
     *  installed beside AnkiDroid with a collection of their own, and are
     *  published on GitHub only. */
    KUMA3(
        packageName = "io.github.pedrubik2000.kuma3",
        label = "kuma3 Anki",
        downloadUrl = "https://github.com/Pedrubik2000/kuma3-anki-app/releases/latest",
    ),
    ;

    /** The authority of the app's card provider. */
    val authority: String get() = "$packageName.flashcards"

    /** The runtime permission the app's provider asks of its callers. */
    val permission: String get() = "$packageName.permission.READ_WRITE_DATABASE"

    fun isInstalled(pm: PackageManager): Boolean = try {
        pm.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    companion object {
        /** The app taken while the user has saved none ([Prefs.ankiApp]):
         *  kuma3 where it is installed and AnkiDroid is not, AnkiDroid in
         *  every other case, so a device with neither is offered
         *  AnkiDroid. */
        fun defaultInstalled(pm: PackageManager): AnkiApp =
            if (KUMA3.isInstalled(pm) && !ANKIDROID.isInstalled(pm)) KUMA3 else ANKIDROID
    }
}
