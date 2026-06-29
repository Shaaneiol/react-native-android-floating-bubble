package com.floatingbubble

import android.graphics.Point

data class BubbleInfo(
    var count: Int = 0,
    var position: Point = Point(0, 200)
)

object BubbleState {
    val bubbles = mutableMapOf<String, BubbleInfo>()
    var isServiceRunning = false
}
