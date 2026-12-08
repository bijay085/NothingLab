package dev.personal.glyphlab

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.phoenix.nothingwidget.R
import dev.personal.glyphlab.Ui.dp

/** Native pixel editor: drag to draw or erase, then save as 'My design'. */
class EditorActivity : Activity() {
    private val store by lazy { PatternStore(applicationContext) }
    private lateinit var grid: GlyphGridView
    private lateinit var counter: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.enableEdgeToEdge(window)

        val scroller = ScrollView(this).apply { setBackgroundColor(Ui.background) }
        ViewCompat.setOnApplyWindowInsetsListener(scroller) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
        val layout = Ui.column(this).apply { setPadding(dp(20), dp(20), dp(20), dp(36)) }
        scroller.addView(layout)
        setContentView(scroller)

        Ui.add(layout, Ui.label(this, "Pixel editor", 29f, Ui.text, true))
        Ui.add(layout, Ui.label(this, "Draw on your Nothing Phone (4a) Pro 13 × 13 Glyph Matrix.",
            14f, Ui.secondaryText), top = 7)

        val frame = Ui.column(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(13), dp(18), dp(13), dp(18))
            background = Ui.shape(Ui.surface, dp(22).toFloat(), Ui.border)
        }
        grid = GlyphGridView(this).apply {
            editable = true
            isClickable = true
            pattern = savedInstanceState?.getString("draft")?.let(PixelPattern::decode) ?: store.custom()
            onChange = { updateCounter() }
        }
        frame.addView(grid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(290),
        ))
        Ui.add(layout, frame, top = 24)
        counter = Ui.label(this, "", 13f, Ui.muted)
        Ui.add(layout, counter, top = 11)
        updateCounter()

        Ui.add(layout, Ui.label(this, "Tap a dot to toggle it. Drag to draw or erase multiple dots.",
            13f, Ui.muted), top = 10)

        val tools = Ui.row(this)
        val clear = Ui.button(this, "Clear") { grid.pattern = PixelPattern.blank(); updateCounter() }
        val fill = Ui.button(this, "Fill") { grid.pattern = PixelPattern.full(); updateCounter() }
        val invert = Ui.button(this, "Invert") { grid.pattern = grid.pattern.invert(); updateCounter() }
        val options = listOf(clear, fill, invert)
        for ((index, tool) in options.withIndex()) {
            tools.addView(tool, LinearLayout.LayoutParams(0, -2, 1f).apply {
                if (index > 0) leftMargin = dp(7)
            })
        }
        Ui.add(layout, tools, top = 18)
        Ui.add(layout, Ui.button(this, "Save & select my design", primary = true) {
            store.saveCustom(grid.pattern)
            setResult(RESULT_OK)
            finish()
        }, top = 20)
        Ui.add(layout, Ui.button(this, "Cancel") { finish() }, top = 9)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("draft", grid.pattern.encode())
        super.onSaveInstanceState(outState)
    }

    private fun updateCounter() {
        counter.text = getString(
            R.string.editor_pixels_lit,
            grid.pattern.encode().count { it == '1' },
        )
    }
}
