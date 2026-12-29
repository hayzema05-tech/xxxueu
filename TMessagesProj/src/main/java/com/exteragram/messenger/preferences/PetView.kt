package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import org.telegram.ui.ActionBar.XavierPalette
import kotlin.math.sin

internal class PetView(context: Context, name: String, private val character: Int,
                       private val fed: Boolean, private val stroked: Boolean) : View(context) {
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ears = Path().apply {
        moveTo(-49f, -10f); lineTo(-45f, -53f); quadTo(-43f, -58f, -15f, -33f)
        lineTo(15f, -33f); quadTo(43f, -58f, 45f, -53f); lineTo(49f, -10f); close()
    }
    private val smile = Path().apply {
        moveTo(-11f, 12f); quadTo(-5f, 19f, 0f, 11f); quadTo(5f, 19f, 11f, 12f)
    }
    private val fur = intArrayOf(0xff98caff.toInt(), 0xffb8b4fa.toInt(), 0xffffbb79.toInt(),
        0xffacbfd3.toInt(), 0xff90e4d2.toInt(), 0xffffb6d4.toInt())[character]

    init { contentDescription = "Питомец $name" }

    override fun onDraw(c: Canvas) {
        val t = SystemClock.uptimeMillis()
        val unit = resources.displayMetrics.density
        val bob = sin(t * .0025).toFloat()
        c.save()
        c.translate(width / 2f, height / 2f)
        c.scale(unit, unit)
        brush.style = Paint.Style.FILL
        brush.color = 0xff0c1d32.toInt()
        val edge = width / (2 * unit) - 12f
        c.drawRoundRect(-edge, -76f, edge, 76f, 24f, 24f, brush)
        brush.color = 0xff274465.toInt()
        c.drawOval(-47f, 47f, 47f, 57f, brush)
        c.translate(0f, 4f * bob)
        brush.color = fur
        c.drawPath(ears, brush)
        c.drawRoundRect(-50f, -33f, 50f, 42f, 35f, 35f, brush)
        for (x in -1..1 step 2) {
            brush.color = fur
            c.drawCircle(26f*x, 40f, 10f, brush)
            brush.color = 0xff12283d.toInt()
            if (t % 3900 < 170 || character == 1 || stroked) {
                c.drawRoundRect(x*20f - 6, -4f, x*20f + 6, 0f, 2f, 2f, brush)
            } else {
                c.drawOval(x*20f - 4, -10f, x*20f + 4, 3f, brush)
            }
            brush.color = 0x99ff8da5.toInt()
            c.drawOval(31f*x - 7, 7f, 31f*x + 7, 14f, brush)
        }
        brush.color = 0xff12283d.toInt()
        c.drawCircle(0f, 8f, 3f, brush)
        brush.style = Paint.Style.STROKE
        brush.strokeCap = Paint.Cap.ROUND
        brush.strokeWidth = 2.5f
        c.drawPath(smile, brush)
        brush.style = Paint.Style.FILL
        brush.textSize = 20f
        brush.color = XavierPalette.TEXT
        c.drawText(if (stroked) "♥" else if (character == 1) "zZ" else "✦", 59f, -28f - bob * 4f, brush)
        if (fed) c.drawText("★", -81f, 24f + bob * 4f, brush)
        c.restore()
        if (isShown && windowVisibility == VISIBLE) postInvalidateDelayed(66)
    }
}
