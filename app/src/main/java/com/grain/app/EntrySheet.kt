package com.grain.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * The whole "add an expense" flow lives here: amount on a big keypad, tap a category, Save.
 * Everything else (note, date, income) is optional.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrySheet(
    initial: Txn?,
    categories: List<Category>,
    defaultCategory: String,
    currency: String,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (amount: Double, income: Boolean, category: String, note: String, day: LocalDate) -> Unit,
    onDelete: (() -> Unit)?
) {
    var income by remember { mutableStateOf(initial?.income ?: false) }
    var amountText by remember {
        mutableStateOf(initial?.let { BigDecimal.valueOf(it.amount).stripTrailingZeros().toPlainString() } ?: "")
    }
    var category by remember {
        mutableStateOf(
            initial?.takeIf { !it.income && categories.any { c -> c.name == it.category } }?.category
                ?: defaultCategory
        )
    }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var day by remember { mutableStateOf(initial?.date ?: today) }
    var showPicker by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    fun press(k: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (k) {
            "⌫" -> amountText = amountText.dropLast(1)
            "." -> if (!amountText.contains('.')) {
                amountText = if (amountText.isEmpty()) "0." else "$amountText."
            }
            else -> {
                val dot = amountText.indexOf('.')
                val blocked = (dot >= 0 && amountText.length - dot > 2) || (dot < 0 && amountText.length >= 9)
                if (!blocked) amountText = if (amountText == "0") k else amountText + k
            }
        }
    }

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !income, onClick = { income = false }, label = { Text("Expense") })
                FilterChip(selected = income, onClick = { income = true }, label = { Text("Income") })
                Spacer(Modifier.weight(1f))
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Text(
                currency + " " + amountText.ifEmpty { "0" },
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = if (amountText.isEmpty()) MaterialTheme.colorScheme.outline
                else MaterialTheme.colorScheme.onSurface
            )

            if (!income) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.name }) { c ->
                        FilterChip(
                            selected = category == c.name,
                            onClick = { category = c.name },
                            label = { Text(c.emoji + " " + c.name) }
                        )
                    }
                }
            }

            val yesterday = today.minusDays(1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = day == today, onClick = { day = today }, label = { Text("Today") })
                FilterChip(selected = day == yesterday, onClick = { day = yesterday }, label = { Text("Yesterday") })
                FilterChip(
                    selected = day != today && day != yesterday,
                    onClick = { showPicker = true },
                    label = { Text(if (day != today && day != yesterday) shortDate(day) else "Pick date") }
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Note (optional)") }
            )

            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫")
            )
            keys.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        Surface(
                            onClick = { press(k) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(52.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(k, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(amount, income, category, note, day) },
                enabled = amount > 0,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(if (initial == null) "Add" else "Save", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showPicker) {
        val st = rememberDatePickerState(
            initialSelectedDateMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    st.selectedDateMillis?.let {
                        day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = st) }
    }
}
