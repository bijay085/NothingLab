package com.phoenix.nothingwidget.widgets.utility

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import dev.personal.glyphlab.GlyphDevice
import dev.personal.glyphlab.PatternStore

/**
 * Invisible stop for the Carousel's Activate button. Like the Glyph section, it says what is off
 * and opens that page; a widget's broadcast is not allowed to open one.
 */
class GlyphCarouselTapActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val turningOn = PatternStore(this).carouselSession(id) == null
        if (GlyphDevice.isInterfaceEnabled(this) == false) {
            tell("Turn on Glyph Interface to show this Glyph.")
            open(listOf(GlyphDevice.glyphPage()))
        } else {
            sendBroadcast(
                Intent(this, GlyphListReceiver::class.java)
                    .setAction(GlyphListWidget.ACTION_ACTIVATE)
                    .setData(intent.data)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
            )
            if (turningOn && GlyphDevice.isAlwaysOnToyActive(this) == false) {
                tell("Turn on the Always-on Glyph Toy and choose Personal Glyph Lab.")
                open(GlyphDevice.toyPages())
            }
        }
        finish()
    }

    private fun tell(message: String) = Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()

    private fun open(pages: List<Intent>) {
        pages.any { runCatching { startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
    }
}
