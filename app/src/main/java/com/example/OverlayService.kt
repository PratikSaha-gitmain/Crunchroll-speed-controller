package com.example

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.graphics.PixelFormat
import android.media.session.MediaSessionManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.AdapterView
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    companion object {
        const val ACTION_SHOW = "ACTION_SHOW"
        const val ACTION_HIDE = "ACTION_HIDE"
        const val ACTION_CHANGE_SPEED = "ACTION_CHANGE_SPEED"
        const val EXTRA_SPEED = "EXTRA_SPEED"
        private const val CRUNCHYROLL_PKG = "com.crunchyroll.crunchyroid"
    }

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var isShowing = false
    private var currentSpeedStr = "1.0"
    private var currentSpeedFloat = 1.0f

    private var tvSpeed: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> showOverlay()
            ACTION_HIDE -> hideOverlay()
            ACTION_CHANGE_SPEED -> {
                val newSpeed = intent.getFloatExtra(EXTRA_SPEED, currentSpeedFloat)
                setSpeedValue(newSpeed)
            }
        }
        return START_STICKY
    }

    private fun setSpeedValue(speed: Float) {
        currentSpeedFloat = speed
        currentSpeedStr = String.format(java.util.Locale.US, "%.2f", currentSpeedFloat).replace(".00", ".0")
        tvSpeed?.text = "${currentSpeedStr}x"
        setPlaybackSpeed(currentSpeedFloat)
    }

    private fun showOverlay() {
        if (isShowing) return
        if (!Settings.canDrawOverlays(this)) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 100
        }

        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_speed_controls, null)
        tvSpeed = overlayView!!.findViewById(R.id.tv_speed)
        val btnMinus: TextView = overlayView!!.findViewById(R.id.btn_minus)
        val btnPlus: TextView = overlayView!!.findViewById(R.id.btn_plus)

        tvSpeed?.text = "${currentSpeedStr}x"

        btnMinus.setOnClickListener {
            var newSpeed = currentSpeedFloat - 0.25f
            if (newSpeed < 0.25f) newSpeed = 0.25f
            setSpeedValue(newSpeed)
        }

        btnPlus.setOnClickListener {
            var newSpeed = currentSpeedFloat + 0.25f
            if (newSpeed > 4.0f) newSpeed = 4.0f
            setSpeedValue(newSpeed)
        }

        try {
            windowManager?.addView(overlayView, params)
            isShowing = true
        } catch (e: Exception) {
            e.printStackTrace()
            isShowing = false
        }
    }

    private fun hideOverlay() {
        if (!isShowing) return
        try {
            overlayView?.let { windowManager?.removeView(it) }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        overlayView = null
        tvSpeed = null
        isShowing = false
    }

    private fun setPlaybackSpeed(speed: Float) {
        val mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            val component = ComponentName(this, SpeedNotificationListenerService::class.java)
            val activeSessions = mediaSessionManager.getActiveSessions(component)
            
            for (session in activeSessions) {
                if (session.packageName == CRUNCHYROLL_PKG) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        try {
                            session.transportControls.setPlaybackSpeed(speed)
                            Toast.makeText(this, "Speed set to ${speed}x", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(this, "Error setting speed: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "Requires Android 10+ to change playback speed", Toast.LENGTH_SHORT).show()
                    }
                    return
                }
            }
            // Toast.makeText(this, "Crunchyroll media session not found", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, "Missing Notification Permission", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        hideOverlay()
    }
}
