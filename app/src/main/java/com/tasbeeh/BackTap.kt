package com.tasbeeh
import android.content.Context
import android.hardware.*
import android.os.PowerManager
import kotlin.math.abs
import kotlin.math.max

val SENS_LEVELS = floatArrayOf(1.5f, 2.5f, 4f)
val SENS_NAMES = listOf("عالية", "متوسطة", "منخفضة")

class BackTap(c: Context, private val onTap: () -> Unit) : SensorEventListener {
    private val sensors = c.getSystemService(SensorManager::class.java)
    private val power = c.getSystemService(PowerManager::class.java)
    private val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tasbeeh:tap").apply { setReferenceCounted(false) }
    var threshold = 2.5f
    private var on = false
    private val last = FloatArray(3)
    private var noise = 0f
    private var hit = 0L
    private var after = 0f
    private var lastHit = 0L
    private var offSince = 0L

    fun set(enabled: Boolean) {
        if (enabled == on) return
        val acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        on = enabled
        if (on) { offSince = 0; lock.acquire(); sensors.registerListener(this, acc, 5000) }
        else { sensors.unregisterListener(this); if (lock.isHeld) lock.release() }
    }

    override fun onSensorChanged(e: SensorEvent) {
        val dx = abs(e.values[0] - last[0])
        val dy = abs(e.values[1] - last[1])
        val dz = abs(e.values[2] - last[2])
        e.values.copyInto(last, 0, 0, 3)
        if (power.isInteractive) { offSince = 0; hit = 0; return }
        val t = e.timestamp / 1_000_000
        if (offSince == 0L) offSince = t
        val jerk = max(dz, max(dx, dy))
        if (hit != 0L) {
            // a real tap dies out quickly; walking or shaking does not
            val age = t - hit
            if (age in 40..100) after = max(after, jerk)
            if (age > 100) { if (after < threshold * .5f) onTap(); hit = 0 }
        } else if (t - offSince > 1000 && t - lastHit > 250 && noise < threshold * .25f &&
            dz > threshold && dz > max(dx, dy) * 1.3f) {
            hit = t; lastHit = t; after = 0f
        }
        noise += (jerk - noise) * .05f
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
