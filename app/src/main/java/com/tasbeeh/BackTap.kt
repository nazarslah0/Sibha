package com.tasbeeh
import android.content.Context
import android.hardware.*
import android.os.PowerManager
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

val SENS_LEVELS = floatArrayOf(1.5f, 2.5f, 4f)
val SENS_NAMES = listOf("عالية", "متوسطة", "منخفضة")
@Volatile var tapMuteUntil = 0L // set while the phone itself is vibrating

class BackTap(c: Context, private val onTap: () -> Unit) : SensorEventListener {
    private val sensors = c.getSystemService(SensorManager::class.java)
    private val power = c.getSystemService(PowerManager::class.java)
    private val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tasbeeh:tap").apply { setReferenceCounted(false) }
    var threshold = 2.5f
    var double = false
    private var on = false
    private val last = FloatArray(3)
    private var noise = 0f      // recent vibration level
    private var turn = 0f       // recent rotation level
    private var blockUntil = 0L
    private var offSince = 0L
    private var hit = 0L
    private var peak = 0f
    private var after = 0f
    private var lastHit = 0L
    private var first = 0L      // first tap of a double tap

    fun set(enabled: Boolean) {
        if (enabled == on) return
        val acc = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        on = enabled
        if (on) {
            reset(); lock.acquire()
            sensors.registerListener(this, acc, 5000)
            sensors.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let { sensors.registerListener(this, it, 5000) }
        } else { sensors.unregisterListener(this); if (lock.isHeld) lock.release() }
    }

    private fun reset() { offSince = 0; hit = 0; first = 0; noise = 0f; turn = 0f }

    override fun onSensorChanged(e: SensorEvent) {
        if (power.isInteractive) { reset(); return }
        if (e.sensor.type == Sensor.TYPE_GYROSCOPE) {
            val (x, y, z) = e.values
            turn += (sqrt(x * x + y * y + z * z) - turn) * .05f
            return
        }
        val dx = abs(e.values[0] - last[0])
        val dy = abs(e.values[1] - last[1])
        val dz = abs(e.values[2] - last[2])
        e.values.copyInto(last, 0, 0, 3)
        val t = e.timestamp / 1_000_000
        if (offSince == 0L) { offSince = t; return }
        val jerk = max(dz, max(dx, dy))
        // the phone is being moved, turned or is vibrating: ignore for a while
        if (turn > .8f || noise > threshold * .6f || SystemClock.elapsedRealtime() < tapMuteUntil) {
            blockUntil = t + 600; hit = 0; first = 0
        }
        if (t < blockUntil || t - offSince < 1200) { noise += (jerk - noise) * .05f; return }

        if (hit != 0L) {
            val age = t - hit
            if (age <= 30) peak = max(peak, dz)
            if (age in 45..110) after = max(after, jerk)
            if (age > 110) {
                if (after < max(threshold * .4f, peak * .3f)) accept(hit)
                hit = 0
            }
        } else if (t - lastHit > (if (double) 130 else 250) &&
            noise < threshold * .25f && dz > max(threshold, noise * 8) && dz > max(dx, dy) * 1.4f) {
            hit = t; lastHit = t; peak = dz; after = 0f
        }
        noise += (jerk - noise) * .05f
    }

    private fun accept(t: Long) {
        if (!double) onTap()
        else if (first != 0L && t - first <= 600) { first = 0; onTap() }
        else first = t
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}
