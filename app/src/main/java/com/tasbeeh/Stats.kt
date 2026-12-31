package com.tasbeeh
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.*
import androidx.datastore.preferences.core.Preferences
import java.time.LocalDate

@Composable
fun Stats(p: Preferences) {
    var tab by remember { mutableIntStateOf(0) }
    val log = p.asMap().entries.filter { it.key.name.startsWith("d|") }.map {
        val parts = it.key.name.split("|", limit = 3)
        Triple(LocalDate.parse(parts[1]), parts[2], it.value as Int)
    }
    val today = LocalDate.now()
    fun between(a: LocalDate, b: LocalDate) = log.filter { it.first in a..b }.sumOf { it.third }
    val bars = when (tab) {
        0 -> (6L downTo 0L).map { val d = today.minusDays(it); "${d.dayOfMonth}/${d.monthValue}" to between(d, d) }
        1 -> (3L downTo 0L).map { val end = today.minusWeeks(it); val start = end.minusDays(6); "${start.dayOfMonth}/${start.monthValue}" to between(start, end) }
        else -> (5L downTo 0L).map { val m = today.minusMonths(it).withDayOfMonth(1); "${m.monthValue}" to between(m, m.plusMonths(1).minusDays(1)) }
    }
    val max = bars.maxOf { it.second }.coerceAtLeast(1)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(12.dp)) {
        TabRow(tab) { listOf("يومي", "أسبوعي", "شهري").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        Row(Modifier.fillMaxWidth().height(200.dp), Arrangement.SpaceEvenly, Alignment.Bottom) {
            bars.forEach { (label, n) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$n", fontSize = 11.sp)
                    Box(Modifier.width(24.dp).height((140 * n / max).dp.coerceAtLeast(2.dp))
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)))
                    Text(label, fontSize = 11.sp)
                }
            }
        }
        Text("السجل", style = MaterialTheme.typography.titleLarge)
        if (log.isEmpty()) Text("لا توجد تسبيحات بعد")
        log.sortedByDescending { it.first }.take(100).forEach { (date, name, n) ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween) { Text("$name\n$date"); Text("$n") }
            }
        }
    }
}
