package com.floatingbubble

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView

class TrashView(context: Context) : FrameLayout(context) {

    private val circle: View
    private val icon: ImageView

    init {
        val size = dp(64)
        val padding = dp(16)

        layoutParams = LayoutParams(size + padding, size + padding)

        // Circle background
        circle = View(context).apply {
            layoutParams = LayoutParams(size, size).apply { gravity = Gravity.CENTER }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.RED)
                setStroke(dp(2), Color.WHITE) // outline
            }
        }
        addView(circle)

        // Trash icon
        icon = ImageView(context).apply {
            layoutParams = LayoutParams(dp(32), dp(32)).apply { gravity = Gravity.CENTER }
            setImageResource(R.drawable.delete) // your vector drawable
            setColorFilter(Color.WHITE)
        }
        addView(icon)
    }

    fun highlight(isHighlighted: Boolean) {
        val targetScale = if (isHighlighted) 1.1f else 1f
        val duration = 80L

        circle.animate().withLayer()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(duration)
            .start()

        icon.animate().withLayer()
            .scaleX(targetScale)
            .scaleY(targetScale)
            .setDuration(duration)
            .start()
    }


    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
