package com.mauridev.maurivoice

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object MauriUi {
    const val BG = 0xFF0B1020.toInt()
    const val PANEL = 0xFF151E33.toInt()
    const val TEXT = 0xFFF4F7FF.toInt()
    const val MUTED = 0xFFA9B5CC.toInt()
    const val CYAN = 0xFF45D6E8.toInt()
    const val PURPLE = 0xFF8667FF.toInt()
    fun dp(view: View, n: Int) = (n * view.resources.displayMetrics.density).toInt()
    fun rounded(color: Int, radius: Int = 22, stroke: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat(); if (stroke != 0) setStroke(1, stroke)
    }
    fun gradient() = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF273B69.toInt(), 0xFF171D36.toInt())).apply { cornerRadius = 30f }
    fun text(context: android.content.Context, value: String, size: Float, color: Int = TEXT, bold: Boolean = false) =
        TextView(context).apply { text = value; textSize = size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD) }
    fun card(context: android.content.Context) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL; setPadding(22, 20, 22, 20)
        background = rounded(PANEL, 26, 0xFF293653.toInt()); elevation = 9f
    }
    fun button(context: android.content.Context, label: String, primary: Boolean = false, action: () -> Unit) =
        Button(context).apply {
            text = label; isAllCaps = false; textSize = 14f; setTextColor(TEXT)
            background = rounded(if (primary) 0xFF5544C8.toInt() else 0xFF25334F.toInt(), 18, if (primary) CYAN else 0xFF3C4B68.toInt())
            elevation = 5f; setOnClickListener { action() }
        }
    fun gap(context: android.content.Context, height: Int = 12) = View(context).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(this, height))
    }
}
