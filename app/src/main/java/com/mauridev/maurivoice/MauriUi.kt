package com.mauridev.maurivoice

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Sistema visual común de MauriVoice.
 * Mantiene los controles nativos y la lógica existente, pero aplica una estética
 * premium oscura con superficies elevadas, bordes luminosos y degradados.
 */
object MauriUi {
    const val BG = 0xFF050A1F.toInt()
    const val PANEL = 0xFF0B1430.toInt()
    const val TEXT = 0xFFF5F8FF.toInt()
    const val MUTED = 0xFF9EACC7.toInt()
    const val CYAN = 0xFF38DDF2.toInt()
    const val PURPLE = 0xFF936BFF.toInt()
    const val GREEN = 0xFF32E69A.toInt()
    const val ORANGE = 0xFFFFB44C.toInt()

    fun dp(view: View, n: Int) = (n * view.resources.displayMetrics.density).toInt()

    fun rounded(color: Int, radius: Int = 22, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
        if (stroke != 0) setStroke( dpRadius(radius), stroke)
    }

    private fun dpRadius(value: Int) = value.coerceAtLeast(1) / 18 + 1
    private fun d(context: Context, value: Int) = (value * context.resources.displayMetrics.density).toInt()

    fun gradient() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(0xFF173B69.toInt(), 0xFF252052.toInt(), 0xFF111A32.toInt())
    ).apply {
        cornerRadius = 30f
        setStroke(1, 0xFF397EBA.toInt())
    }

    fun glowGradient(start: Int = 0xFF073A66.toInt(), end: Int = 0xFF171B3D.toInt(), edge: Int = CYAN) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(start, end)).apply {
            cornerRadius = 28f
            setStroke(2, edge)
        }

    fun text(context: Context, value: String, size: Float, color: Int = TEXT, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setLineSpacing(dp(this, 2).toFloat(), 1.04f)
            if (size >= 20f) letterSpacing = -0.02f
        }

    fun eyebrow(context: Context, value: String) = text(context, value.uppercase(), 11f, CYAN, true).apply {
        letterSpacing = 0.13f
    }

    fun card(context: Context) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(this, 20), dp(this, 18), dp(this, 20), dp(this, 18))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xDD17264A.toInt(), 0xE6091028.toInt())
        ).apply {
            cornerRadius = d(context, 26).toFloat()
            setStroke(d(context, 1), 0xFF2878B8.toInt())
        }
        elevation = dp(this, 9).toFloat()
    }

    fun featureCard(context: Context, accent: Int = CYAN) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(this, 16), dp(this, 18), dp(this, 16), dp(this, 18))
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf((accent and 0x00FFFFFF) or 0xAA000000.toInt(), 0xFF10172F.toInt())
        ).apply {
            cornerRadius = d(context, 24).toFloat()
            setStroke(d(context, 2), accent)
        }
        elevation = dp(this, 14).toFloat()
    }

    fun button(context: Context, label: String, primary: Boolean = false, action: () -> Unit) =
        Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            letterSpacing = 0.01f
            setTextColor(TEXT)
            minHeight = dp(this, 50)
            setPadding(dp(this, 16), dp(this, 10), dp(this, 16), dp(this, 10))
            background = if (primary) {
                GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    intArrayOf(0xFF087FC8.toInt(), 0xFF6650D8.toInt())).apply {
                    cornerRadius = d(context, 18).toFloat()
                    setStroke(d(context, 1), 0xFF61DDF3.toInt())
                }
            } else {
                GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xFF263B5D.toInt(), 0xFF1A2540.toInt())).apply {
                    cornerRadius = d(context, 18).toFloat()
                    setStroke(d(context, 1), 0xFF3B557A.toInt())
                }
            }
            elevation = dp(this, if (primary) 8 else 4).toFloat()
            stateListAnimator = null
            setOnClickListener { action() }
        }

    fun gap(context: Context, height: Int = 12) = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(this, height))
    }

    fun applyDarkSystemBars(activity: android.app.Activity) {
        activity.window.statusBarColor = BG
        activity.window.navigationBarColor = BG
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            activity.window.isNavigationBarContrastEnforced = false
            activity.window.isStatusBarContrastEnforced = false
        }
    }
}
