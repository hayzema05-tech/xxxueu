package com.exteragram.messenger.preferences

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

class ProfileBanner {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lastWidth = 0
    private var lastMode = 0
    private val shades = intArrayOf(0xff173c75.toInt(), 0xff483374.toInt(), 0xff145c67.toInt(), 0xff713c56.toInt())

    fun draw(canvas: Canvas, width: Int, height: Int, account: Int) {
        val mode = XavierLocal.prefs(account).getInt("banner", 0)
        if (mode !in 1..shades.size || width == 0 || height <= 0) return
        if (width != lastWidth || lastMode != mode) {
            lastWidth = width
            lastMode = mode
            paint.shader = LinearGradient(0f, 0f, width.toFloat(), width / 3f, 0xff071322.toInt(),
                shades[mode - 1], Shader.TileMode.CLAMP)
        }
        canvas.save()
        canvas.clipRect(0, 0, width, height)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        val shader = paint.shader
        paint.shader = null
        paint.color = 0x16ffffff
        canvas.drawCircle(width * .97f, height * .35f, width * .29f, paint)
        canvas.drawCircle(width * .86f, height * 1.06f, width * .25f, paint)
        paint.color = 0x60ffffff
        for (i in 0..29) canvas.drawCircle(width * ((i * 37 + 9) % 103) / 103f,
            height * ((i * 41 + 16) % 97) / 97f, width * (.001f + i % 3 * .0008f), paint)
        paint.color = 0xffffffff.toInt()
        paint.shader = shader
        canvas.restore()
    }
}
