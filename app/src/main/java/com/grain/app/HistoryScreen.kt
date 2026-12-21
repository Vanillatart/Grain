package com.grain.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun HistoryScreen(
    vm: AppViewModel,
    pad: PaddingValues,
    emojis: Map<String, String>,
    onEdit: (Txn) -> Unit
) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val ym = remember(offset, vm.today) { YearMonth.from(vm.today).plusMonths(offset.toLong()) }
    val cur = vm.settings.currency
    val groups = remember(vm.txns, ym) {
        vm.txns.filter { YearMonth.from(it.date) == ym }.groupBy { it.date }.entries.toList()
    }
    val dayFmt = remember { DateTimeFormatter.ofPattern("EEE, d MMM") }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = pad.calculateTopPadding() + 12.dp,
            bottom = pad.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item {
            MonthSwitcher(
                label = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                canNext = offset < 0,
                onPrev = { offset -= 1 },
                onNext = { offset += 1 }
            )
        }

        if (groups.isEmpty()) {
            item {
                Text(
                    "Nothing logged in this month.",
                    Modifier.padding(top = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        groups.forEach { (date, list) ->
            item(key = "h$date") {
                val spent = list.filter { !it.income }.sumOf { it.amount }
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp, start = 4.dp, end = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        date.format(dayFmt),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (spent > 0) {
                        Text(
                            money(spent, cur),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(list, key = { it.id }) { t ->
                TxnRow(t, emojis[t.category] ?: "🏷️", cur, showDate = false, onClick = { onEdit(t) })
            }
        }
    }
}
