package com.playtranslate.ui

import android.content.Context
import com.playtranslate.AnkiApp
import com.playtranslate.R
import com.playtranslate.themeColor

/**
 * Populates an [OverlayAlert.Builder] as the Anki page's app picker: one
 * button per [AnkiApp], the [chosen] one in the accent style and the others
 * in the divider/cancel style, any that is not installed with a download
 * icon, then Cancel. The look and the caller's part are [OcrPicker]'s: the
 * caller shows the builder the way its surface shows an alert.
 *
 * Every app is listed whether or not it is installed: picking one that is
 * not is how its download button is reached. A tap on any button, the
 * chosen one included, is a pick ([onPicked]): the chosen app may be one
 * the user never picked ([com.playtranslate.Prefs.ankiApp]'s default), and
 * a tap on it settles it.
 */
object AnkiAppPicker {

    fun populate(
        builder: OverlayAlert.Builder,
        ctx: Context,
        chosen: AnkiApp,
        onPicked: (AnkiApp) -> Unit,
    ): OverlayAlert.Builder {
        builder.setTitle(ctx.getString(R.string.anki_app_row_label))
            .setMessage(ctx.getString(R.string.anki_app_picker_message))
        val pm = ctx.packageManager
        for (app in AnkiApp.entries) {
            val isChosen = app == chosen
            val bg = ctx.themeColor(if (isChosen) R.attr.ptAccent else R.attr.ptDivider)
            val fg = ctx.themeColor(if (isChosen) R.attr.ptAccentOn else R.attr.ptText)
            val icon = if (app.isInstalled(pm)) null else R.drawable.ic_download
            builder.addButton(app.label, bg, fg, icon) { onPicked(app) }
        }
        return builder.addCancelButton(ctx.getString(R.string.btn_cancel))
    }
}
