package com.floatingbubble

interface BubbleDragListener {
    fun onDragStart()
    fun onDragMove(bubble: BubbleView) // <--- new
    fun onDragEnd(bubble: BubbleView)
}