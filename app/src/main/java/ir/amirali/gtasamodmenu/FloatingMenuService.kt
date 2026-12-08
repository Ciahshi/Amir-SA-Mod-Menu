package ir.amirali.gtasamodmenu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class FloatingMenuService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: Button? = null
    private var panel: LinearLayout? = null

    override fun onCreate() {
        super.onCreate()
        val channel = "amir_sa_overlay"
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel, "Amir SA Mod Menu", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, channel).setContentTitle("Amir SA Mod Menu")
                .setContentText("دکمه شناور فعال است").setSmallIcon(android.R.drawable.ic_menu_edit).build()
        else Notification.Builder(this).setContentTitle("Amir SA Mod Menu")
            .setSmallIcon(android.R.drawable.ic_menu_edit).build()
        startForeground(7, notification)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    )

    private fun showBubble() {
        val b = Button(this).apply {
            text = "SA"; textSize = 13f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 120, 90))
            setOnClickListener { if (panel == null) showPanel() else hidePanel() }
        }
        bubble = b
        val p = params(64, 58).apply { gravity = Gravity.TOP or Gravity.START; x = 20; y = 240 }
        b.setOnTouchListener(object : android.view.View.OnTouchListener {
            var sx=0f; var sy=0f; var ox=0; var oy=0; var moved=false
            override fun onTouch(v: android.view.View, e: MotionEvent): Boolean {
                when(e.action) {
                    MotionEvent.ACTION_DOWN -> { sx=e.rawX; sy=e.rawY; ox=p.x; oy=p.y; moved=false; return true }
                    MotionEvent.ACTION_MOVE -> {
                        val dx=(e.rawX-sx).toInt(); val dy=(e.rawY-sy).toInt()
                        if (kotlin.math.abs(dx)+kotlin.math.abs(dy)>8) moved=true
                        p.x=ox+dx; p.y=oy+dy; wm.updateViewLayout(b,p); return true
                    }
                    MotionEvent.ACTION_UP -> { if (!moved) { if(panel==null) showPanel() else hidePanel() }; return true }
                }
                return false
            }
        })
        wm.addView(b,p)
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18,14,18,14); setBackgroundColor(Color.rgb(25,32,44))
        }
        box.addView(TextView(this).apply {
            text="AMIR SA • منوی شناور"; textSize=18f; setTextColor(Color.WHITE)
        })
        val scroll = ScrollView(this)
        val items = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        val notes = listOf(
            "ویرایش پول — در انتظار تأیید ساختار سیو",
            "جان و زره — در انتظار تأیید ساختار سیو",
            "حذف ستاره پلیس — در انتظار تأیید ساختار سیو",
            "عضله و جذابیت — در انتظار تأیید ساختار سیو",
            "استقامت و مهارت‌ها — در انتظار تأیید ساختار سیو",
            "اسلحه‌ها — در انتظار تأیید ساختار سیو",
            "وسایل نقلیه — در انتظار تأیید ساختار سیو",
            "HESOYAM — فقط کد داخل بازی؛ این برنامه آن را اجرا نمی‌کند"
        )
        notes.forEach { s ->
            items.addView(Button(this).apply {
                text=s; isAllCaps=false
                setOnClickListener {
                    Toast.makeText(this@FloatingMenuService,
                        "این قابلیت تا تأیید فرمت فایل ذخیره فعال نمی‌شود؛ فایل اصلی باید امن بماند.",
                        Toast.LENGTH_LONG).show()
                }
            })
        }
        scroll.addView(items); box.addView(scroll)
        box.addView(Button(this).apply { text="بستن منو"; setOnClickListener { hidePanel() } })
        panel=box
        val p=params(300, WindowManager.LayoutParams.WRAP_CONTENT).apply {
            gravity=Gravity.TOP or Gravity.START; x=95; y=220
        }
        wm.addView(box,p)
    }

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel=null
    }

    override fun onDestroy() {
        hidePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubble=null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
