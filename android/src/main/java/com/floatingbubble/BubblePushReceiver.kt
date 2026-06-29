//package com.floatingbubble
//
//import android.content.Intent
//import android.util.Log
//import com.google.firebase.messaging.FirebaseMessagingService
//import com.google.firebase.messaging.RemoteMessage
//
//
//open class BubblePushReceiver : FirebaseMessagingService() {
//
//    private val TAG = "ExpoFCM"
//
//
//    override fun onMessageReceived(remoteMessage: RemoteMessage) {
//        Log.d(TAG, "Bubble FCM received: ${remoteMessage}")
//
//
//
////        // 2️⃣ Emit internal broadcast for native plugins
////        val intent = Intent("APP_INTERNAL_FCM").apply {
////            putExtra("data", HashMap(remoteMessage.data))
////        }
////        sendBroadcast(intent)
//    }
//
//
//}
//


//package com.floatingbubble
//
//import android.content.BroadcastReceiver
//import android.content.Context
//import android.content.Intent
//import android.util.Log
//
//class BubblePushReceiver : BroadcastReceiver() {
//
//    private val TAG = "BubbleFcmReceiver"
//
//    override fun onReceive(context: Context, intent: Intent) {
//        if (intent.action != "APP_INTERNAL_FCM") return
//
//        val data =
//            intent.getSerializableExtra("data") as? HashMap<*, *> ?: return
//
//        Log.d(TAG, "Bubble received FCM data: $data")
//
//        val type = data["type"] as? String ?: return
//        if (type != "bubble_update") return
//
//        val bubbleId = data["bubbleId"] as? String ?: return
//        val count = (data["count"] as? String)?.toIntOrNull() ?: return
//
//        BubbleState.bubbles[bubbleId]?.count = count
////
////        if (BubbleState.isServiceRunning) {
////            FloatingBubbleService.updateBubble(bubbleId, count)
////        }
//    }
//}
//


package com.floatingbubble

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BubblePushReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BubbleFcmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Bubble BroadcastReceiver onReceive called")
        Log.d(TAG, "Intent action: ${intent.action}")

        if (intent.action != "APP_INTERNAL_FCM") {
            Log.d(TAG, "Not APP_INTERNAL_FCM action, ignoring")
            return
        }

        @Suppress("UNCHECKED_CAST")
        val data = intent.getSerializableExtra("data") as? HashMap<String, Any>

        if (data == null) {
            Log.e(TAG, "No data in FCM broadcast")
            return
        }

        Log.d(TAG, "Bubble received FCM data: $data")

        // Extract notification data

        val bubbleId = "LUMI_MAIN_BUBBLE"







        // Update bubble state
        BubbleState.bubbles[bubbleId]?.let { bubbleInfo ->
            bubbleInfo.count += 1;
            Log.d(TAG, "Updated bubble $bubbleId with count: "+bubbleInfo.count)

            // If the service is running, trigger an update
            if (BubbleState.isServiceRunning) {
                val serviceIntent = Intent(context, FloatingBubbleService::class.java).apply {
                    action = "UPDATE_BUBBLE"
                    putExtra("bubbleId", bubbleId)
                    putExtra("count", bubbleInfo.count)
                }
                context.startService(serviceIntent)
            }
        } ?: run {
            Log.w(TAG, "Bubble $bubbleId not found in state")
        }
    }
}