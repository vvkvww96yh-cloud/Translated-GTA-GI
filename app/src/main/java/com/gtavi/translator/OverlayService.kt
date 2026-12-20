package com.gtavi.translator

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var tvSubtitle: TextView
    private var isAdded = false

    companion object {
        const val CHANNEL_ID = "gta_overlay_channel"
        const val NOTIFICATION_ID = 101
        const val ACTION_UPDATE = "com.gtavi.translator.ACTION_UPDATE"
        const val EXTRA_TEXT = "extra_text"
    }

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        createOverlayView()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isAdded) {
            createOverlayView()
        }
        val text = intent?.getStringExtra(EXTRA_TEXT)
        if (!text.isNullOrBlank()) {
            tvSubtitle.text = text
        }
        applySavedStyle()
        return START_STICKY
    }

    private fun createOverlayView() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val prefs = getSharedPreferences("overlay_prefs", MODE_PRIVATE)
        val savedY = prefs.getInt("overlay_y", 140)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = 0
            y = savedY
        }

        tvSubtitle = TextView(this).apply {
            text = "جاهز لترجمة GTA VI — اسحب الخانة لضبط مكانها"
            gravity = Gravity.CENTER
            setPadding(36, 22, 36, 22)
        }

        applySavedStyle()
        enableDrag(params)

        windowManager.addView(tvSubtitle, params)
        isAdded = true
    }

    private fun applySavedStyle() {
        val prefs = getSharedPreferences("overlay_prefs", MODE_PRIVATE)
        val bgColor = prefs.getInt("bg_color", Color.rgb(15, 23, 42))
        val textColor = prefs.getInt("text_color", Color.WHITE)
        val alphaPercent = prefs.getInt("alpha_percent", 75).coerceIn(0, 100)
        val fontSize = prefs.getFloat("font_size", 22f).coerceIn(16f, 56f)
        val hasOutline = prefs.getBoolean("text_outline", true)

        val alphaInt = ((alphaPercent / 100f) * 255).toInt()
        val bgDrawable = GradientDrawable().apply {
            cornerRadius = 28f
            setColor(Color.argb(alphaInt, Color.red(bgColor), Color.green(bgColor), Color.blue(bgColor)))
        }

        tvSubtitle.background = bgDrawable
        tvSubtitle.setTextColor(textColor)
        tvSubtitle.textSize = fontSize
        if (hasOutline) {
            tvSubtitle.setShadowLayer(10f, 0f, 0f, Color.BLACK)
        } else {
            tvSubtitle.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        }
    }

    private fun enableDrag(params: WindowManager.LayoutParams) {
        var initialY = 0
        var initialTouchY = 0f

        tvSubtitle.setOnTouchListener { view, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialY = params.y
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaY = (initialTouchY - event.rawY).toInt()
                    params.y = (initialY + deltaY).coerceAtLeast(0)
                    windowManager.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    getSharedPreferences("overlay_prefs", MODE_PRIVATE)
                        .edit()
                        .putInt("overlay_y", params.y)
                        .apply()
                    view.performClick()
                    true
                }
                else -> false
            }
        }
    }

    private fun startForegroundNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "GTA VI Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("مترجم GTA VI العائم نشط")
            .setContentText("خانة الترجمة جاهزة للظهور فوق الشاشة")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isAdded) {
            windowManager.removeView(tvSubtitle)
            isAdded = false
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
