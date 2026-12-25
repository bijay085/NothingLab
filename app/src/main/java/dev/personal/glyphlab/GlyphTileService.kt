package dev.personal.glyphlab

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.phoenix.nothingwidget.core.widget_state.launchWidgetWork
import com.phoenix.nothingwidget.widgets.utility.GlyphListReceiver
import com.phoenix.nothingwidget.widgets.utility.GlyphListWidget
import com.phoenix.nothingwidget.widgets.utility.GlyphStatusWidget

/** Quick Settings switch for the current Glyph. */
class GlyphTileService : TileService() {
    private val store by lazy { PatternStore(applicationContext) }

    override fun onStartListening() = render()

    override fun onClick() {
        if (!store.isGlyphOff) store.saveCustom(PixelPattern.blank()) else turnOn()
        render()
        val app = applicationContext
        launchWidgetWork("GlyphTile") {
            GlyphListWidget.refresh(app)
            GlyphStatusWidget.refresh(app)
        }
    }

    private fun turnOn() {
        val last = store.lastSelectedId?.takeIf {
            GlyphPatterns.isSelectable(it) && GlyphAnimationCatalog.isAvailable(it, GlyphDevice.isPhone3(store))
        }
        if (last == null) {
            Toast.makeText(this, "Choose a Glyph in Nothing Lab first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (GlyphDevice.isInterfaceEnabled(this) == false) {
            open(GlyphDevice.glyphPage(), "Turn on Glyph Interface to show your Glyph.")
            return
        }
        // With a Carousel on the home screen it can play without the Always-on toy.
        val carousel = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, GlyphListReceiver::class.java))
            .firstOrNull()
        if (carousel != null && store.selectFromCarousel(carousel, last)) {
            GlyphToyService.showFromCarousel(this)
            return
        }
        store.selectedId = last
        if (GlyphDevice.isAlwaysOnToyActive(this) == false) {
            open(GlyphDevice.toyPages().first(), "Turn on the Always-on Glyph Toy and choose Personal Glyph Lab.")
        }
    }

    private fun open(page: Intent, message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        runCatching {
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this, 0, page.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
    }

    private fun render() {
        val tile = qsTile ?: return
        tile.state = if (store.isGlyphOff) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.updateTile()
    }
}
