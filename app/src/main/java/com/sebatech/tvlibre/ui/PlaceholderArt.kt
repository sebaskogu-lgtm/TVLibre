package com.sebatech.tvlibre.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable

/**
 * Genera una imagen placeholder (color + inicial del canal) para usar cuando
 * un canal no tiene logo. La usan tanto la UI de TV (Leanback) como la de
 * celular, para que ambas se vean consistentes.
 */
object PlaceholderArt {

    private val COLORS = intArrayOf(
        Color.parseColor("#2EA6FF"),
        Color.parseColor("#FF6B6B"),
        Color.parseColor("#4ECDC4"),
        Color.parseColor("#FFB64D"),
        Color.parseColor("#9B6BFF"),
        Color.parseColor("#45D483")
    )

    fun drawable(name: String, widthPx: Int, heightPx: Int): BitmapDrawable {
        return BitmapDrawable(null, bitmap(name, widthPx, heightPx))
    }

    fun bitmap(name: String, widthPx: Int, heightPx: Int): Bitmap {
        val color = COLORS[Math.floorMod(name.hashCode(), COLORS.size)]
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgPaint)

        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = heightPx * 0.45f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val textY = (heightPx / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initial, widthPx / 2f, textY, textPaint)

        return bitmap
    }
}
