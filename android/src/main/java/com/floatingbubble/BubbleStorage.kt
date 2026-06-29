package com.floatingbubble

import android.content.Context
import android.graphics.Point

object BubbleStorage {

    private const val PREF = "bubble_storage"

    fun savePosition(context: Context, id: String, point: Point) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putInt("${id}_x", point.x)
            .putInt("${id}_y", point.y)
            .apply()
    }

    fun loadPosition(context: Context, id: String): Point {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return Point(
            prefs.getInt("${id}_x", 0),
            prefs.getInt("${id}_y", 200)
        )
    }
}
