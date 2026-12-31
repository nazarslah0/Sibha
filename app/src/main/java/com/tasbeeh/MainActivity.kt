package com.tasbeeh
import android.content.Intent
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import androidx.datastore.preferences.core.emptyPreferences

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent {
            val gold = Color(0xFFE6C15A)
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = gold, background = Color(0xFF06180F))
                else lightColorScheme(primary = Color(0xFF0B5D45))
            MaterialTheme(colors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface(Modifier.fillMaxSize()) {
                    var page by remember { mutableIntStateOf(0) }
                    val prefs by data.data.collectAsState(emptyPreferences())
                    Column(Modifier.safeDrawingPadding()) {
                        Box(Modifier.weight(1f)) { if (page == 0) Home() else Stats(prefs) }
                        NavigationBar {
                            NavigationBarItem(page == 0, { page = 0 }, { Text("📿") }, label = { Text("التسبيح") })
                            NavigationBarItem(page == 1, { page = 1 }, { Text("📊") }, label = { Text("الإحصائيات") })
                        }
                    }
                } }
            }
        }
    }

    private fun startBubble() {
        if (!Settings.canDrawOverlays(this))
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        else startForegroundService(Intent(this, OverlayService::class.java))
    }

    @Composable
    fun Home() {
        val p by data.data.collectAsState(emptyPreferences())
        var name by remember { mutableStateOf("") }
        var goalText by remember { mutableStateOf("") }
        val d = p.dhikr
        val goal = p[goalKey(d)] ?: 100
        val today = p[dayKey(d)] ?: 0
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Text("عداد التسبيح", style = MaterialTheme.typography.headlineMedium)
            Text(d, style = MaterialTheme.typography.titleLarge)
            Text("${p.count}", fontSize = 72.sp)
            Button({ tap() }, Modifier.size(150.dp), shape = CircleShape, border = BorderStroke(6.dp, Color(0xFFE6C15A))) { Text("سبّح", fontSize = 28.sp) }
            Text("هدف اليوم: $today / $goal")
            LinearProgressIndicator({ (today.toFloat() / goal).coerceAtMost(1f) }, Modifier.fillMaxWidth())
            Button({ startBubble() }, Modifier.fillMaxWidth()) { Text("تشغيل العداد العائم") }
            OutlinedButton({ reset() }) { Text("تصفير العداد") }
            Text("اليوم ${p.sum(1)} • الأسبوع ${p.sum(7)} • الشهر ${p.sum(30)} • الإجمالي ${p.sum(36500)}")
            HorizontalDivider()
            (DEFAULTS + p[CUSTOM].orEmpty()).forEach { item ->
                FilterChip(item == d, { save { it[DHIKR] = item } }, { Text("$item  (${p[countKey(item)] ?: 0})") })
            }
            OutlinedTextField(name, { name = it }, label = { Text("ذكر مخصص") })
            OutlinedTextField(goalText, { goalText = it }, label = { Text("الهدف اليومي") })
            Button({
                val n = name.trim(); val g = goalText.toIntOrNull(); val current = d
                save {
                    val target = n.ifEmpty { current }
                    if (n.isNotEmpty()) { if (n !in DEFAULTS) it[CUSTOM] = it[CUSTOM].orEmpty() + n; it[DHIKR] = n }
                    if (g != null && g > 0) it[goalKey(target)] = g
                }
                name = ""; goalText = ""
            }) { Text("حفظ الذكر / الهدف") }
        }
    }
}
