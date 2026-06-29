package com.example

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class AppMonitorAccessibilityService : AccessibilityService() {
    companion object {
        private const val CRUNCHYROLL_PKG = "com.crunchyroll.crunchyroid"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        
        if (packageName == CRUNCHYROLL_PKG) {
            val intent = Intent(this, OverlayService::class.java).apply {
                action = OverlayService.ACTION_SHOW
            }
            try {
                startService(intent)
            } catch (e: Exception) {
                Log.e("AppMonitor", "Error starting overlay", e)
            }
        } else if (packageName != "com.example" && packageName != "com.android.systemui") {
            val intent = Intent(this, OverlayService::class.java).apply {
                action = OverlayService.ACTION_HIDE
            }
            try {
                startService(intent)
            } catch (e: Exception) {
                Log.e("AppMonitor", "Error hiding overlay", e)
            }
        }
    }

    override fun onInterrupt() {}
}
