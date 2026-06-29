package com.floatingbubble

import android.content.Context

class DisplayUtils private constructor() {

    companion object {
        /** Convert dp to pixels */
        fun dp(context: Context, value: Int): Int {
            return (value * context.resources.displayMetrics.density).toInt()
        }
    }
}