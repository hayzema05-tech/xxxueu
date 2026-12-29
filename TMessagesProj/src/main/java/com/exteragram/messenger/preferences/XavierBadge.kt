package com.exteragram.messenger.preferences

import android.graphics.Canvas
import android.graphics.Paint
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ReplacementSpan
import org.telegram.messenger.UserConfig

/** Cosmetic only. Never changes Telegram user flags or permissions. */
object XavierBadge {
    fun interface Eligibility {
        fun allows(viewer: Int, peer: Long): Boolean
    }

    // A release build can install an account-scoped, server-provided entitlement cache.
    @Volatile private var policy = Eligibility { _, peer ->
        (0 until UserConfig.MAX_ACCOUNT_COUNT).any {
            val user = UserConfig.getInstance(it)
            user.isClientActivated && user.clientUserId == peer
        }
    }

    fun restrictTo(ids: Set<Long>) {
        val snapshot = ids.toSet()
        policy = Eligibility { _, peer -> peer in snapshot }
    }

    @JvmStatic fun decorate(viewer: Int, peer: Long, name: CharSequence?): CharSequence? {
        if (name.isNullOrEmpty() || peer <= 0 || !XavierLocal.prefs(viewer).getBoolean("badge", true) ||
            !policy.allows(viewer, peer)) return name
        if (name is Spanned && name.getSpans(0, name.length, Mark::class.java).isNotEmpty()) return name
        return SpannableStringBuilder(name).apply {
            append(" \uFFFC")
            setSpan(Mark(), length - 1, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    private class Mark : ReplacementSpan() {
        private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?) =
            (paint.textSize * 1.34f).toInt()

        override fun draw(canvas: Canvas, text: CharSequence, start: Int, end: Int, x: Float,
                          top: Int, y: Int, bottom: Int, paint: Paint) {
            val size = paint.textSize
            canvas.save()
            canvas.translate(x, y - size * .83f)
            canvas.scale(size, size)
            brush.color = 0xff91c8ff.toInt()
            brush.alpha = paint.alpha
            brush.style = Paint.Style.FILL
            canvas.drawRoundRect(0f, 0f, 1.27f, .92f, .29f, .29f, brush)
            brush.color = 0xff092340.toInt()
            brush.alpha = paint.alpha
            brush.strokeCap = Paint.Cap.ROUND
            brush.strokeWidth = .105f
            canvas.drawLine(.18f, .28f, .48f, .64f, brush)
            canvas.drawLine(.18f, .64f, .48f, .28f, brush)
            canvas.drawLine(.65f, .48f, .79f, .61f, brush)
            canvas.drawLine(.79f, .61f, 1.09f, .29f, brush)
            canvas.restore()
        }
    }
}
