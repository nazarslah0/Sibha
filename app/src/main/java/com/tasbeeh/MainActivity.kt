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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
            val colors = darkColorScheme(primary = gold, onPrimary = Color(0xFF06180F), surface = Color(0xFF06301F), background = Color(0xFF06301F))
            MaterialTheme(colors) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Surface(Modifier.fillMaxSize()) {
                    Image(painterResource(R.drawable.bg), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                    var page by remember { mutableIntStateOf(0) }
                    val prefs by data.data.collectAsState(emptyPreferences())
                    Column(Modifier.safeDrawingPadding()) {
                        Box(Modifier.weight(1f)) { if (page == 0) Home() else Stats(prefs) }
                        NavigationBar(containerColor = Color(0xCC06301F)) {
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
        var open by remember { mutableStateOf(false) }
        val d = p.dhikr
        val goal = p[goalKey(d)] ?: 100
        val today = p[dayKey(d)] ?: 0
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Spacer(Modifier.height(72.dp))
            Text("عداد التسبيح", color = Color(0xFFE6C15A), fontSize = 30.sp)
            Box {
                OutlinedButton({ open = true }, Modifier.widthIn(max = 220.dp)) { Text("$d  ▼", fontSize = 18.sp) }
                DropdownMenu(open, { open = false }) {
                    (DEFAULTS + p[CUSTOM].orEmpty()).forEach { item ->
                        DropdownMenuItem({ Text("$item  (${p[countKey(item)] ?: 0})") }, { save { it[DHIKR] = item }; open = false })
                    }
                }
            }
            val painter = painterResource(R.drawable.device)
            val size = painter.intrinsicSize
            Image(painter, "سبّح", Modifier.width(240.dp).aspectRatio(size.width / size.height)
                .clickable { tap() }
                .drawWithContent {
                    drawContent()
                    if (p[HIDDEN] != true) drawIntoCanvas { drawDigits(it.nativeCanvas, p.count, this.size.width, this.size.height) }
                })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ save { it[HIDDEN] = it[HIDDEN] != true } }) { Text(if (p[HIDDEN] == true) "إظهار الرقم" else "إخفاء الرقم") }
                OutlinedButton({ reset() }) { Text("تصفير") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نقر الظهر", color = Color.White)
                Switch(p[BACKTAP] == true, { on ->
                    save { it[BACKTAP] = on }
                    if (on) startBubble()
                })
                OutlinedButton({ save { it[SENS] = ((it[SENS] ?: 1) + 1) % 3 } }) { Text("الحساسية: ${SENS_NAMES[p[SENS] ?: 1]}") }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("نقرتان لكل تسبيحة (أدق)", color = Color.White)
                Switch(p[DOUBLE] == true, { on -> save { it[DOUBLE] = on } })
            }
            Text("هدف اليوم: $today / $goal", color = Color.White)
            LinearProgressIndicator({ (today.toFloat() / goal).coerceAtMost(1f) }, Modifier.fillMaxWidth())
            Button({ startBubble() }, Modifier.fillMaxWidth()) { Text("تشغيل العداد العائم") }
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
            Spacer(Modifier.height(60.dp))
        }
    }
}
