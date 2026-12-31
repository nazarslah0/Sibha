package com.tasbeeh
import android.content.Context
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.*
import java.time.LocalDate

val Context.data by preferencesDataStore("tasbeeh")
val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
val DHIKR = stringPreferencesKey("dhikr")
val CUSTOM = stringSetPreferencesKey("custom")
val HIDDEN = booleanPreferencesKey("hidden")
val SIZE = intPreferencesKey("size")
val ALPHA = floatPreferencesKey("alpha")
val COLOR = intPreferencesKey("color")
val RUNNING = booleanPreferencesKey("running")
val BACKTAP = booleanPreferencesKey("backtap")
val DOUBLE = booleanPreferencesKey("double")
val SENS = intPreferencesKey("sens")
val X = floatPreferencesKey("x")
val Y = floatPreferencesKey("y")
val DEFAULTS = listOf("سبحان الله", "الحمد لله", "الله أكبر", "لا إله إلا الله", "أستغفر الله", "اللهم صل وسلم على نبينا محمد")
fun countKey(d: String) = intPreferencesKey("c|$d")
fun goalKey(d: String) = intPreferencesKey("g|$d")
fun dayKey(d: String, date: LocalDate = LocalDate.now()) = intPreferencesKey("d|$date|$d")
val Preferences.dhikr get() = this[DHIKR] ?: DEFAULTS[0]
val Preferences.count get() = this[countKey(dhikr)] ?: 0
fun Preferences.sum(days: Long): Int {
    val from = LocalDate.now().minusDays(days - 1).toString()
    return asMap().entries.filter { it.key.name.startsWith("d|") && it.key.name.substring(2, 12) >= from }.sumOf { it.value as Int }
}
fun Context.save(block: (MutablePreferences) -> Unit) { appScope.launch { data.edit { block(it) } } }
fun Context.tap() {
    appScope.launch {
        var n = 0
        data.edit {
            val d = it.dhikr
            val old = it[countKey(d)] ?: 0
            if (old < 99999) {
                n = old + 1
                it[countKey(d)] = n
                it[dayKey(d)] = (it[dayKey(d)] ?: 0) + 1
            }
        }
        if (n > 0 && n % 100 == 0) buzz()
    }
}
@Suppress("DEPRECATION")
fun Context.buzz() {
    tapMuteUntil = android.os.SystemClock.elapsedRealtime() + 1500
    // USAGE_ALARM so the vibration still happens with the screen off
    getSystemService(Vibrator::class.java).vibrate(
        VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE),
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
}
fun Context.reset() = save { it[countKey(it.dhikr)] = 0 }
