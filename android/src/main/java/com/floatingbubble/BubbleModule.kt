package com.floatingbubble

import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod

class BubbleModule(
    private val reactContext: ReactApplicationContext
) : ReactContextBaseJavaModule(reactContext) {

    val TAG = "BUBBLE_MODULE";
    override fun getName(): String = "Bubble"


    @RequiresApi(Build.VERSION_CODES.N)
    @ReactMethod
    fun show(id: String) {
        if (!reactContext.hasActiveCatalystInstance()) {
            Log.w(TAG, "React context not ready, skipping show")
            return
        }
        Log.d(TAG, "showing bubble module: $id")
        if (!BubblePermissionHelper.hasPermission(reactContext)) {
            BubblePermissionHelper.requestPermission(reactContext)
            return
        }

        BubbleState.bubbles.putIfAbsent(id, BubbleInfo())

        if (!BubbleState.isServiceRunning) {
            val intent = Intent(reactContext, FloatingBubbleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                reactContext.startForegroundService(intent)
            } else {
                reactContext.startService(intent)
            }
        }
    }

    @ReactMethod
    fun hide(id: String) {
        if (!reactContext.hasActiveCatalystInstance()) {
            Log.w(TAG, "React context not ready, skipping hide")
            return
        }

        Log.d(TAG, "hiding bubble module: $id")
        BubbleState.bubbles.remove(id)

        // 🔥 Tell service to hide trash
        val hideTrashIntent = Intent(reactContext, FloatingBubbleService::class.java).apply {
            action = FloatingBubbleService.ACTION_HIDE_TRASH
        }


            reactContext.startService(hideTrashIntent)


        if (BubbleState.bubbles.isEmpty()) {
            reactContext.stopService(
                Intent(reactContext, FloatingBubbleService::class.java)
            )
        }
    }

    @ReactMethod
    fun updateCount(id: String, count: Double) {
        BubbleState.bubbles[id]?.count = count.toInt()
    }
}
