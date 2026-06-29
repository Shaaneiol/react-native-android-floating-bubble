package com.floatingbubble

import android.Manifest
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import kotlin.math.hypot

class FloatingBubbleService : Service() {

    private lateinit var wm: WindowManager
    private val bubbles = mutableMapOf<String, BubbleView>()
    private val TAG = "FLOATING_BUBBLE_SERVICE"
    private var trashView: TrashView? = null
    private var trashParams: WindowManager.LayoutParams? = null
    private var isTrashHighlighted = false // track current highlight state
    var hasVibrated = false

    companion object {
        const val ACTION_HIDE_TRASH = "com.floatingbubble.ACTION_HIDE_TRASH"
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        BubbleState.isServiceRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        when (intent?.action) {
            ACTION_HIDE_TRASH -> {
                Log.d(TAG, "Received ACTION_HIDE_TRASH")
                hideTrash()
                return START_NOT_STICKY
            }
        }


        if (intent?.action != ACTION_HIDE_TRASH) {
            startForeground(1, createNotification())
        }

        BubbleState.bubbles.forEach { (id, info) ->
            if (!bubbles.containsKey(id)) {
                val view = BubbleView(this, id)
                val edgeGap = DisplayUtils.dp(this,10) // margin from screen edges
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    else
                        @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = edgeGap
                    y = DisplayUtils.dp(this@FloatingBubbleService,100)


                }

                // Attach the view to WindowManager
                view.attach(wm, params)
                view.updateCount(info.count)

                                view.setOnClickListener {
                    openApp()
                }

                view.dragListener = object : BubbleDragListener {

                    override fun onDragStart() {
                        showTrash()
                    }

                    @RequiresPermission(Manifest.permission.VIBRATE)
                    override fun onDragMove(bubble: BubbleView) {

                        handleDragMove(bubble)
                    }

                    override fun onDragEnd(bubble: BubbleView) {
                        if (isOverTrash(bubble)) {
                            wm.removeView(bubble)
                            bubbles.remove(id)
                            hideTrash()
//                            stopSelf() // 💥 kill service
                            if (bubbles.isEmpty()) {
                                stopForeground(true)
                                stopSelf()
                            }
                        } else {
                            hideTrash()
                        }
                    }
                }
                // Add the view only once
                wm.addView(view, params)
                bubbles[id] = view
            } else {
                bubbles[id]?.updateCount(info.count)
            }
        }

        return START_STICKY
    }

    private fun openApp() {
        Log.d(TAG, "openApp: Floating Bubble Service")

        // 1️⃣ Launch app
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        launchIntent?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
            startActivity(this)
        }

        // 2️⃣ Remove all bubbles immediately
        bubbles.values.forEach { bubble ->
            try {
                wm.removeView(bubble)
            } catch (e: Exception) {
                // already removed
            }
        }
        bubbles.clear()

        // 3️⃣ Hide trash if visible
        hideTrash()

        // 4️⃣ Stop service safely
        stopForeground(true)
        stopSelf()

        BubbleState.isServiceRunning = false
    }

    private fun showTrash() {
        if (trashView != null) return

        trashView = TrashView(this)

        val size = DisplayUtils.dp(this,96)        // visible circle
        val container = size  // breathing space

        trashParams = WindowManager.LayoutParams(
            container,
            container,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = DisplayUtils.dp(this@FloatingBubbleService,32)
        }

        wm.addView(trashView, trashParams)

        // Animate in
        trashView?.apply {
            scaleX = 0f
            scaleY = 0f
            alpha = 0f
            animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(180)
                .start()
        }
    }



    private fun hideTrash() {
        trashView?.let {
            wm.removeView(it)
            trashView = null
        }
    }

    private fun isOverTrash(bubble: View): Boolean {
        if (trashView == null) return false

        val bubbleLoc = IntArray(2)
        val trashLoc = IntArray(2)

        bubble.getLocationOnScreen(bubbleLoc)
        trashView!!.getLocationOnScreen(trashLoc)

        val bubbleRect = Rect(
            bubbleLoc[0],
            bubbleLoc[1],
            bubbleLoc[0] + bubble.width,
            bubbleLoc[1] + bubble.height
        )

        val trashRect = Rect(
            trashLoc[0],
            trashLoc[1],
            trashLoc[0] + trashView!!.width,
            trashLoc[1] + trashView!!.height
        )

        return Rect.intersects(bubbleRect, trashRect)
    }

    private fun isNearTrash(bubble: View): Boolean {
        if (trashView == null) return false

        val bubbleLoc = IntArray(2)
        val trashLoc = IntArray(2)

        bubble.getLocationOnScreen(bubbleLoc)
        trashView!!.getLocationOnScreen(trashLoc)

        val bubbleCenterX = bubbleLoc[0] + bubble.width / 2
        val bubbleCenterY = bubbleLoc[1] + bubble.height / 2

        val trashCenterX = trashLoc[0] + trashView!!.width / 2
        val trashCenterY = trashLoc[1] + trashView!!.height / 2

        val distance = hypot(
            (bubbleCenterX - trashCenterX).toDouble(),
            (bubbleCenterY - trashCenterY).toDouble()
        )

        val bubbleRadius = bubble.width / 2
        val trashRadius = trashView!!.width / 2

        return distance < bubbleRadius + trashRadius + DisplayUtils.dp(this,16) // react earlier
    }


    @RequiresPermission(Manifest.permission.VIBRATE)
    private fun handleDragMove(bubble: BubbleView) {
        val near = isNearTrash(bubble)

        // Only react if the highlight state changed
        if (near && !isTrashHighlighted) {
            trashView?.highlight(true)
            isTrashHighlighted = true

            // vibrate once
            if (!hasVibrated) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
                    vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    (getSystemService(VIBRATOR_SERVICE) as Vibrator).vibrate(20)
                }
                hasVibrated = true
            }
        } else if (!near && isTrashHighlighted) {
            trashView?.highlight(false)
            isTrashHighlighted = false
            hasVibrated = false
        }
    }


//    override fun onDestroy() {
//        bubbles.values.forEach { wm.removeView(it) }
//        bubbles.clear()
//        BubbleState.isServiceRunning = false
//        super.onDestroy()
//    }

    override fun onDestroy() {
        bubbles.values.forEach {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
                // already removed
            }
        }
        bubbles.clear()
        BubbleState.isServiceRunning = false
        super.onDestroy()
    }



    private fun createNotification(): Notification {
        val channelId = "floating_bubble_service"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Lumi bubble",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Allows Lumi bubble to stay on screen"
                setShowBadge(false)
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Bubble active")
            .setContentText("Tap to return to the app")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }


    override fun onBind(intent: Intent?) = null
}
