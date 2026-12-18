package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Same drawing path runs in the editor and in the composition export overlay. */
internal class SignatureTransitionRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    fun draw(canvas: Canvas, width: Float, height: Float, style: SignatureTransition, amount: Float) {
        if (amount <= 0f || width <= 0 || height <= 0) return
        val a = amount.coerceIn(0f, 1f)
        paint.shader = null
        paint.color = Color.BLACK
        when (style) {
            SignatureTransition.IRIS -> {
                val radius = hypot(width / 2f, height / 2f) * (1f - a)
                path.rewind()
                path.fillType = Path.FillType.EVEN_ODD
                path.addRect(0f, 0f, width, height, Path.Direction.CW)
                if (radius > 0f) path.addCircle(width / 2f, height / 2f, radius, Path.Direction.CW)
                canvas.drawPath(path, paint)
            }
            SignatureTransition.FLARE -> {
                paint.shader = LinearGradient(
                    0f, height, width, 0f,
                    intArrayOf(
                        Color.argb((a * 255).roundToInt(), 255, 220, 174),
                        Color.argb((a * 255).roundToInt(), 255, 247, 233),
                        Color.argb((a * a * 255).roundToInt(), 255, 159, 95)
                    ),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, width, height, paint)
                paint.shader = null
            }
            SignatureTransition.SHUTTER -> {
                val edge = height * 0.5f * a
                canvas.drawRect(0f, 0f, width, edge, paint)
                canvas.drawRect(0f, height - edge, width, height, paint)
            }
        }
    }
}
