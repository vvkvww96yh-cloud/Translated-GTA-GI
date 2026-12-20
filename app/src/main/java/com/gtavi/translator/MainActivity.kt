package com.gtavi.translator

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val overlayPermissionRequest = 2001

    private val paletteColors = listOf(
        Color.rgb(15, 23, 42),    // كحلي داكن
        Color.BLACK,              // أسود
        Color.rgb(30, 41, 59),    // رمادي أردوازي
        Color.rgb(88, 28, 135),   // بنفسجي Vice
        Color.rgb(136, 19, 55)    // عنابي
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("overlay_prefs", MODE_PRIVATE)

        val tvStatus = TextView(this).apply {
            text = "إعدادات خانة الترجمة العائمة"
            textSize = 20f
            setPadding(0, 0, 0, 20)
        }

        val etSampleText = EditText(this).apply {
            setText("We got GTA VI before we got a break.")
            hint = "نص اختبار للخانة"
        }

        val tvAlphaLabel = TextView(this)
        val seekAlpha = SeekBar(this).apply {
            max = 100
            progress = prefs.getInt("alpha_percent", 75)
        }

        val tvFontLabel = TextView(this)
        val seekFont = SeekBar(this).apply {
            max = 40 // 16sp إلى 56sp
            progress = (prefs.getFloat("font_size", 22f) - 16f).toInt().coerceIn(0, 40)
        }

        val cbOutline = CheckBox(this).apply {
            text = "حد أسود (ظل) حول الخط"
            isChecked = prefs.getBoolean("text_outline", true)
        }

        var selectedColorIndex = prefs.getInt("bg_color_idx", 0).coerceIn(0, paletteColors.lastIndex)
        val btnColor = Button(this).apply {
            text = "تغيير لون الخانة (${selectedColorIndex + 1}/${paletteColors.size})"
            setOnClickListener {
                selectedColorIndex = (selectedColorIndex + 1) % paletteColors.size
                text = "تغيير لون الخانة (${selectedColorIndex + 1}/${paletteColors.size})"
                prefs.edit()
                    .putInt("bg_color_idx", selectedColorIndex)
                    .putInt("bg_color", paletteColors[selectedColorIndex])
                    .apply()
                pushUpdateToService(etSampleText.text.toString())
            }
        }

        fun refreshLabels() {
            val fontSp = 16 + seekFont.progress
            tvAlphaLabel.text = "الشفافية: ${seekAlpha.progress}%"
            tvFontLabel.text = "حجم الخط: ${fontSp}sp"
        }
        refreshLabels()

        seekAlpha.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                prefs.edit().putInt("alpha_percent", progress).apply()
                refreshLabels()
                pushUpdateToService(etSampleText.text.toString())
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        seekFont.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                prefs.edit().putFloat("font_size", (16 + progress).toFloat()).apply()
                refreshLabels()
                pushUpdateToService(etSampleText.text.toString())
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        cbOutline.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("text_outline", isChecked).apply()
            pushUpdateToService(etSampleText.text.toString())
        }

        val btnStart = Button(this).apply {
            text = "تشغيل الخانة فوق الشاشة"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    requestOverlayPermission()
                } else {
                    prefs.edit().putInt("bg_color", paletteColors[selectedColorIndex]).apply()
                    startOverlayService(etSampleText.text.toString())
                }
            }
        }

        val btnStop = Button(this).apply {
            text = "إيقاف الخانة"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
            addView(tvStatus)
            addView(etSampleText)
            addView(tvAlphaLabel)
            addView(seekAlpha)
            addView(tvFontLabel)
            addView(seekFont)
            addView(cbOutline)
            addView(btnColor)
            addView(btnStart)
            addView(btnStop)
        }

        setContentView(layout)
    }

    private fun requestOverlayPermission() {
        Toast.makeText(this, "فعّل صلاحية الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show()
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivityForResult(intent, overlayPermissionRequest)
    }

    private fun startOverlayService(sampleText: String) {
        val intent = Intent(this, OverlayService::class.java).apply {
            action = OverlayService.ACTION_UPDATE
            putExtra(OverlayService.EXTRA_TEXT, sampleText)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun pushUpdateToService(sampleText: String) {
        if (Settings.canDrawOverlays(this)) {
            startOverlayService(sampleText)
        }
    }
}
