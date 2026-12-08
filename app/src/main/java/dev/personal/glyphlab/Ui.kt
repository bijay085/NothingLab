package dev.personal.glyphlab

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.phoenix.nothingwidget.R

/** Minimal consistent dark UI without extra dependencies. */
object Ui {
    val background = Color.rgb(13, 18, 31)
    val surface = Color.rgb(21, 28, 44)
    val raised = Color.rgb(31, 40, 61)
    val accent = Color.rgb(132, 116, 255)
    val accentPressed = Color.rgb(151, 137, 255)
    val border = Color.rgb(42, 53, 80)
    const val TEXT = Color.WHITE
    val secondaryText = Color.rgb(197, 206, 227)
    val muted = Color.rgb(142, 153, 179)

    fun Context.dp(amount: Int): Int = ((resources.displayMetrics.density * amount) + 0.5f).toInt()

    fun shape(color: Int, radius: Float = 20f, borderColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            borderColor?.let { setStroke(2, it) }
        }

    fun column(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    fun row(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
    }

    fun label(
        context: Context,
        value: String,
        size: Float = 15f,
        color: Int = TEXT,
        bold: Boolean = false,
    ): TextView = TextView(context).apply {
        this.text = value
        textSize = size
        setTextColor(color)
        val font = ResourcesCompat.getFont(context, R.font.space_grotesk)
        setTypeface(font, if (bold) Typeface.BOLD else Typeface.NORMAL)
        includeFontPadding = false
    }

    fun button(context: Context, title: String, primary: Boolean = false, onClick: () -> Unit): Button =
        Button(context).apply {
            text = title
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            typeface = ResourcesCompat.getFont(context, R.font.space_grotesk)
            minHeight = context.dp(52)
            minimumHeight = context.dp(52)
            backgroundTintList = null
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed),
                    shape(if (primary) accentPressed else border, context.dp(15).toFloat()))
                addState(intArrayOf(),
                    shape(if (primary) accent else raised, context.dp(15).toFloat(),
                        if (primary) null else border))
            }
            setPadding(context.dp(16), context.dp(13), context.dp(16), context.dp(13))
            stateListAnimator = null
            elevation = 0f
            setOnClickListener { onClick() }
        }

    fun add(parent: LinearLayout, view: View, top: Int = 0, bottom: Int = 0) {
        val context = view.context
        parent.addView(view, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = context.dp(top)
            bottomMargin = context.dp(bottom)
        })
    }
}
