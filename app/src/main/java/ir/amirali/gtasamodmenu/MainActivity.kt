package ir.amirali.gtasamodmenu

import androidx.activity.ComponentActivity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Color

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private var folderUri: Uri? = null
    private lateinit var folderLabel: TextView

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try { contentResolver.takePersistableUriPermission(uri, flags) } catch (_: Exception) {}
            folderUri = uri
            prefs.edit().putString("tree_uri", uri.toString()).apply()
            folderLabel.text = "پوشه انتخاب‌شده: ذخیره شد"
            Toast.makeText(this, "دسترسی پوشه ذخیره شد", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        folderUri = prefs.getString("tree_uri", null)?.let { Uri.parse(it) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 32, 28, 24)
            setBackgroundColor(Color.rgb(17, 24, 39))
        }
        fun label(text: String, size: Float = 16f) = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 10)
        }
        root.addView(label("AMIR SA MOD MENU", 23f))
        root.addView(label("سازنده مود امیر سیاوشی"))
        root.addView(label("نسخه بازی را انتخاب کن:"))
        val versions = listOf("GTA SA Android 2.00 (تبلت داداش)", "GTA SA Android 2.11.311 (گوشی من)")
        versions.forEachIndexed { index, text ->
            val b = Button(this).apply { this.text = text }
            b.setOnClickListener {
                prefs.edit().putInt("game_version", index).apply()
                Toast.makeText(this, "نسخه انتخاب شد", Toast.LENGTH_SHORT).show()
            }
            root.addView(b)
        }
        root.addView(label("پوشه‌ای را انتخاب کن که فایل‌های GTASAsf*.b داخل آن هستند:"))
        folderLabel = label(if (folderUri == null) "هنوز پوشه‌ای انتخاب نشده" else "پوشه قبلی ذخیره شده")
        root.addView(folderLabel)
        root.addView(Button(this).apply {
            text = "انتخاب پوشه بازی"
            setOnClickListener { folderPicker.launch(null) }
        })
        root.addView(label("بعد از انتخاب پوشه، برای نمایش دکمه شناور مجوز نمایش روی برنامه‌های دیگر لازم است."))
        root.addView(Button(this).apply {
            text = "فعال‌کردن دکمه شناور"
            setOnClickListener {
                if (folderUri == null) {
                    Toast.makeText(this@MainActivity, "اول پوشه ذخیره بازی را انتخاب کن", Toast.LENGTH_LONG).show()
                } else if (!android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                    val i = Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"))
                    startActivity(i)
                } else {
                    startForegroundService(Intent(this@MainActivity, FloatingMenuService::class.java))
                    Toast.makeText(this@MainActivity, "دکمه شناور فعال شد", Toast.LENGTH_SHORT).show()
                }
            }
        })
        root.addView(label("تلگرام سازنده: @Ciahshi"))
        setContentView(root)
    }
}
