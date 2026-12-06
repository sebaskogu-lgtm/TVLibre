package com.sebatech.tvlibre.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable

/**
 * Genera la imagen placeholder (fondo oscuro apagado + inicial del canal en
 * gris claro) para cuando un canal no tiene logo. Paleta sobria, estilo Apple:
 * nada de bloques de colores saturados.
 */
object PlaceholderArt {

    private val COLORS = intArrayOf(
        Color.parseColor("#2E3A4A"), // azul grisáceo apagado
        Color.parseColor("#3A3A3E"), // gris neutro
        Color.parseColor("#43382E"), // marrón apagado
        Color.parseColor("#2E4438"), // verde apagado
        Color.parseColor("#3E3444"), // violeta apagado
        Color.parseColor("#44322E")  // terracota apagado
    )

    private val TEXT_COLOR = Color.parseColor("#AEAEB2")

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
            this.color = TEXT_COLOR
            textSize = heightPx * 0.38f
            textAlign = Paint.Align.CENTER
        }
        val textY = (heightPx / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initial, widthPx / 2f, textY, textPaint)

        return bitmap
    }
}
