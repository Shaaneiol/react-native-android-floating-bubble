package com.floatingbubble

import android.content.Context
import android.content.res.Resources
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.view.*
import android.widget.FrameLayout
import android.widget.TextView

import android.view.LayoutInflater

class BubbleView(
    context: Context,
    private val bubbleId: String
) : FrameLayout(context) {

    private lateinit var windowManager: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private val badge: TextView
    var dragListener: BubbleDragListener? = null
    init {
        LayoutInflater.from(context).inflate(R.layout.bubble_view, this)
        badge = findViewById(R.id.badge)
    }

    fun attach(
        wm: WindowManager,
        lp: WindowManager.LayoutParams
    ) {
        windowManager = wm
        params = lp

        val pos = BubbleStorage.loadPosition(context, bubbleId)
        params.x = pos.x
        params.y = pos.y

        setOnTouchListener(object : OnTouchListener {

            var startX = 0
            var startY = 0
            var startTouchX = 0f
            var startTouchY = 0f
            var isDragging = false

            override fun onTouch(v: View?, e: MotionEvent): Boolean {
                when (e.action) {

                    MotionEvent.ACTION_DOWN -> {
                        excludeSystemGestures()
                        dragListener?.onDragStart()

                        startX = params.x
                        startY = params.y
                        startTouchX = e.rawX
                        startTouchY = e.rawY
                        isDragging = false
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - startTouchX
                        val dy = e.rawY - startTouchY

                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                            isDragging = true
                            params.x = startX + dx.toInt()
                            params.y = startY + dy.toInt()
                            windowManager.updateViewLayout(this@BubbleView, params)
                            dragListener?.onDragMove(this@BubbleView)
                        }
                        return true
                    }

                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> {
                        clearSystemGestures()
                        dragListener?.onDragEnd(this@BubbleView)

                        if (!isDragging) {
                            performClick()
                        } else {
                            snapToEdge()
                            BubbleStorage.savePosition(
                                context,
                                bubbleId,
                                Point(params.x, params.y)
                            )
                        }
                        return true
                    }
                }
                return false
            }
        })

    }



    private fun snapToEdge() {
        val screenWidth = resources.displayMetrics.widthPixels
        val edgeGap = DisplayUtils.dp(context,10) // gap from edges

        params.x = if (params.x + width / 2 < screenWidth / 2) {
            edgeGap // snap to left with gap
        } else {
            screenWidth - width - edgeGap // snap to right with gap
        }

        windowManager.updateViewLayout(this, params)
    }

    fun updateCount(count: Int) {
        badge.text = count.toString()
        badge.visibility = if (count > 0) View.VISIBLE else View.GONE
    }

    private fun excludeSystemGestures() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val screenWidth = Resources.getSystem().displayMetrics.widthPixels
            val screenHeight = Resources.getSystem().displayMetrics.heightPixels

            val rect = Rect(
                -screenWidth,   // extend far left
                -screenHeight,
                screenWidth * 2,
                screenHeight * 2
            )

            systemGestureExclusionRects = listOf(rect)
        }
    }

    private fun clearSystemGestures() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = emptyList()
        }
    }
}
