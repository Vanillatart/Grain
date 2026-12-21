package com.grain.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    vm: AppViewModel,
    pad: PaddingValues,
    emojis: Map<String, String>,
    onEdit: (Txn) -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = vm.settings
    val today = vm.today
    val txns = vm.txns
    val cur = s.currency

    val a = remember(txns, s.budget, today) { computeAllowance(txns, s.budget, today) }
    val week = remember(txns, today) {
        (6 downTo 0).map { off ->
            val d = today.minusDays(off.toLong())
            txns.filter { !it.income && it.date == d }.sumOf { it.amount }
        }
    }
    val weekLabels = remember(today) {
        (6 downTo 0).map { off ->
            today.minusDays(off.toLong()).dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
        }
    }
    val todays = remember(txns, today) { txns.filter { it.date == today } }
    val todaySpent = todays.filter { !it.income }.sumOf { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = pad.calculateTopPadding() + 12.dp,
            bottom = pad.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Grain", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            if (s.budget <= 0) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Set a monthly budget",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Grain turns it into a daily allowance: what you can spend today and still stay on track.",
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Button(onClick = onOpenSettings) { Text("Set budget") }
                    }
                }
            } else {
                val over = a.leftToday < 0
                val frac = if (a.perDay <= 0) 1f else (a.spentToday / a.perDay).toFloat().coerceIn(0f, 1f)
                val animFrac by animateFloatAsState(frac, tween(500), label = "allowance")
                val onC = MaterialTheme.colorScheme.onPrimaryContainer
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Left to spend today", style = MaterialTheme.typography.labelLarge, color = onC)
                        Text(
                            money(a.leftToday, cur, whole = true),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (over) MaterialTheme.colorScheme.error else onC
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { animFrac },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = onC.copy(alpha = 0.15f)
                        )
                        Text(
                            if (a.perDay <= 0) "No allowance left this month"
                            else "Spent ${money(a.spentToday, cur, true)} of ${money(a.perDay, cur, true)} daily allowance",
                            style = MaterialTheme.typography.bodySmall,
                            color = onC
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Stat("Spent this month", money(a.monthSpent, cur, true), Modifier.weight(1f))
                            Stat("Left this month", money(a.monthLeft, cur, true), Modifier.weight(1f))
                            Stat("Days left", a.daysLeft.toString(), Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Last 7 days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    BarChart(
                        values = week,
                        highlight = 6,
                        limit = if (s.budget > 0 && a.perDay > 0) a.perDay else null
                    )
                    Row(Modifier.fillMaxWidth()) {
                        weekLabels.forEach {
                            Text(
                                it,
                                Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(money(todaySpent, cur), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (todays.isEmpty()) {
            item {
                Text(
                    "Nothing logged yet today. Tap Add to enter your first expense.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(todays, key = { it.id }) { t ->
                TxnRow(t, emojis[t.category] ?: "🏷️", cur, showDate = false, onClick = { onEdit(t) })
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
