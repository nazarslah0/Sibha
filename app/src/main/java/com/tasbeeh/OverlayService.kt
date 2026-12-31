package com.tasbeeh
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlin.math.hypot

class OverlayService : Service() {
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val scope = MainScope()
    private var prefs: Preferences = emptyPreferences()
    private var bubble: Bubble? = null
    private val backTap by lazy { BackTap(this) { tap() } }
    private var close: TextView? = null
    private var menu: View? = null
    private lateinit var lp: WindowManager.LayoutParams
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private val maxX get() = resources.displayMetrics.widthPixels - lp.width
    private val maxY get() = resources.displayMetrics.heightPixels - lp.height - dp(48)
    private fun params(w: Int, h: Int, extra: Int = 0) = WindowManager.LayoutParams(w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or extra, PixelFormat.TRANSLUCENT)

    override fun onBind(i: Intent?) = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("o", "العداد العائم", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, "o").setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("العداد العائم يعمل").setContentIntent(open).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        save { it[RUNNING] = true }
        if (bubble == null) show()
        return START_STICKY
    }

    private fun show() {
        val b = Bubble(this); bubble = b
        lp = params(dp(90), (dp(90) * b.ratio).toInt()).apply { gravity = Gravity.TOP or Gravity.LEFT }
        wm.addView(b, lp)
        scope.launch {
            var first = true
            data.data.collect { p ->
                prefs = p
                backTap.threshold = SENS_LEVELS[p[SENS] ?: 1]
                backTap.double = p[DOUBLE] == true
                backTap.set(p[BACKTAP] == true)
                val s = dp(p[SIZE] ?: 90)
                if (first || s != lp.width) {
                    lp.width = s; lp.height = (s * b.ratio).toInt()
                    place(); first = false
                }
                b.alpha = p[ALPHA] ?: 1f
                b.invalidate()
            }
        }
    }

    private fun place() {
        val b = bubble ?: return
        lp.x = ((prefs[X] ?: 1f) * maxX).toInt().coerceIn(0, maxX)
        lp.y = ((prefs[Y] ?: .3f) * maxY).toInt().coerceIn(0, maxY)
        wm.updateViewLayout(b, lp)
    }

    override fun onConfigurationChanged(c: Configuration) { closeMenu(); place() }

    private inner class Bubble(c: Context) : View(c) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        private val slop = ViewConfiguration.get(c).scaledTouchSlop
        private var sx = 0f; private var sy = 0f; private var ox = 0; private var oy = 0
        private var drag = false; private var long = false
        private val press = Runnable { long = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }

        private val image = BitmapFactory.decodeResource(resources, R.drawable.device)
        val ratio = image.height.toFloat() / image.width
        override fun onDraw(cv: Canvas) {
            cv.drawBitmap(image, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
            if (prefs[HIDDEN] != true) drawDigits(cv, prefs.count, width.toFloat(), height.toFloat())
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    closeMenu(); sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; drag = false; long = false
                    postDelayed(press, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (!drag && hypot(dx, dy) > slop) { drag = true; removeCallbacks(press); showClose() }
                    if (drag) {
                        lp.x = (ox + dx.toInt()).coerceIn(0, maxX); lp.y = (oy + dy.toInt()).coerceIn(0, maxY)
                        wm.updateViewLayout(this, lp)
                        val over = overClose(e.rawX, e.rawY)
                        close?.animate()?.scaleX(if (over) 1.4f else 1f)?.scaleY(if (over) 1.4f else 1f)?.setDuration(100)?.start()
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    removeCallbacks(press)
                    val up = e.actionMasked == MotionEvent.ACTION_UP
                    if (drag) {
                        val stop = up && overClose(e.rawX, e.rawY)
                        hideClose()
                        if (stop) quit() else {
                            val fx = lp.x.toFloat() / maxX; val fy = lp.y.toFloat() / maxY
                            save { it[com.tasbeeh.X] = fx; it[com.tasbeeh.Y] = fy }
                        }
                    } else if (up) { if (long) showMenu() else tap() }
                }
            }
            return true
        }
    }

    private fun quit() { save { it[RUNNING] = false }; stopSelf() }

    private fun showClose() {
        val v = TextView(this).apply {
            text = "✕"; textSize = 28f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0xDDD32F2F.toInt()) }
        }
        val p = params(dp(72), dp(72), WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; p.y = dp(48)
        wm.addView(v, p); close = v
    }
    private fun overClose(x: Float, y: Float): Boolean {
        val v = close ?: return false
        if (!v.isLaidOut) return false
        val l = IntArray(2); v.getLocationOnScreen(l)
        return hypot(x - l[0] - v.width / 2f, y - l[1] - v.height / 2f) < dp(72)
    }
    private fun hideClose() { close?.let { wm.removeView(it) }; close = null }
    private fun closeMenu() { menu?.let { wm.removeView(it) }; menu = null }

    private fun showMenu() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xF2111111.toInt()) }
        }
        fun item(label: String, action: () -> Unit) = box.addView(TextView(this).apply {
            text = label; textSize = 16f; setTextColor(Color.WHITE); setPadding(dp(20), dp(11), dp(20), dp(11))
            setOnClickListener { closeMenu(); action() }
        })
        item(if (prefs[HIDDEN] == true) "إظهار الرقم" else "إخفاء الرقم") { save { it[HIDDEN] = it[HIDDEN] != true } }
        item("تصفير العداد") { reset() }
        item("تغيير الحجم") { save { it[SIZE] = when (it[SIZE] ?: 90) { 70 -> 90; 90 -> 110; else -> 70 } } }
        item("تغيير الشفافية") { save { val a = it[ALPHA] ?: 1f; it[ALPHA] = if (a > .9f) .7f else if (a > .6f) .45f else 1f } }
        item(if (prefs[BACKTAP] == true) "إيقاف نقر الظهر" else "تشغيل نقر الظهر") { save { it[BACKTAP] = it[BACKTAP] != true } }
        item("إيقاف العداد العائم") { quit() }
        item("فتح التطبيق") { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        item("إغلاق القائمة") {}
        val p = params(-2, -2, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
        box.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_OUTSIDE) closeMenu(); false }
        wm.addView(box, p); menu = box
    }

    override fun onDestroy() {
        scope.cancel(); backTap.set(false); hideClose(); closeMenu()
        bubble?.let { wm.removeView(it) }; bubble = null
    }
}
