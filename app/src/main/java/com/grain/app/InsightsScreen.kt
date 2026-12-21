package com.grain.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun InsightsScreen(
    vm: AppViewModel,
    pad: PaddingValues,
    emojis: Map<String, String>,
    onEdit: (Txn) -> Unit
) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val today = vm.today
    val ym = remember(offset, today) { YearMonth.from(today).plusMonths(offset.toLong()) }
    val cur = vm.settings.currency
    val budget = vm.settings.budget
    val st = remember(vm.txns, ym) { monthStats(vm.txns, ym) }
    val isCurrent = offset == 0
    val daysElapsed = if (isCurrent) today.dayOfMonth else ym.lengthOfMonth()

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = pad.calculateTopPadding() + 12.dp,
            bottom = pad.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MonthSwitcher(
                label = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                canNext = offset < 0,
                onPrev = { offset -= 1 },
                onNext = { offset += 1 }
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard("Spent", money(st.spent, cur, true), Modifier.weight(1f), highlight = true)
                SummaryCard("Income", money(st.income, cur, true), Modifier.weight(1f))
                SummaryCard("Avg / day", money(st.spent / daysElapsed, cur, true), Modifier.weight(1f))
            }
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Daily spending", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    BarChart(
                        values = st.daily,
                        highlight = if (isCurrent) today.dayOfMonth - 1 else -1,
                        limit = if (budget > 0) budget / ym.lengthOfMonth() else null
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            (ym.lengthOfMonth() / 2).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            ym.lengthOfMonth().toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (budget > 0) {
                        Text(
                            "Dashed line = budget spread evenly over the month",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("By category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    if (st.cats.isEmpty()) {
                        Text("No expenses this month.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    st.cats.forEach { (name, sum) ->
                        val share = if (st.spent > 0) (sum / st.spent).toFloat() else 0f
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            EmojiBadge(emojis[name] ?: "🏷️", size = 40.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name)
                                    Text(
                                        money(sum, cur) + "  ·  " + (share * 100).toInt() + "%",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.End
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { share },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        st.biggest?.let { big ->
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
                        Text(
                            "Biggest expense",
                            Modifier.padding(start = 8.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TxnRow(big, emojis[big.category] ?: "🏷️", cur, showDate = true, onClick = { onEdit(big) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier, highlight: Boolean = false) {
    Card(
        modifier,
        colors = if (highlight) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else CardDefaults.cardColors()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
