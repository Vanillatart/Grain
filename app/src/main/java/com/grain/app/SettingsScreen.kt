package com.grain.app

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, pad: PaddingValues) {
    val s = vm.settings
    val ctx = LocalContext.current
    var dialog by remember { mutableStateOf("") }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    val xlsx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(XLSX_MIME)) { uri ->
        if (uri != null) vm.export(uri, ExportKind.XLSX) { toast(if (it) "Excel file saved" else "Export failed") }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.export(uri, ExportKind.CSV) { toast(if (it) "CSV saved" else "Export failed") }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(uri, ExportKind.BACKUP) { toast(if (it) "Backup saved" else "Backup failed") }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = pad.calculateTopPadding() + 12.dp,
            bottom = pad.calculateBottomPadding() + 24.dp
        )
    ) {
        item {
            Text(
                "Settings",
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // ---- Budget ----
        item { Section("Budget") }
        item {
            Row2(
                "Monthly budget",
                if (s.budget > 0) money(s.budget, s.currency) else "Not set",
                onClick = { dialog = "budget" }
            )
        }
        item { Row2("Currency symbol", s.currency, onClick = { dialog = "currency" }) }
        item { Row2("Categories", "${vm.categories.size} categories", onClick = { dialog = "categories" }) }

        // ---- Appearance ----
        item { Section("Appearance") }
        item {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.values().forEach { m ->
                    FilterChip(
                        selected = s.mode == m,
                        onClick = { vm.updateSettings { it.copy(mode = m) } },
                        label = { Text(m.name.lowercase().replaceFirstChar { c -> c.uppercase() }) }
                    )
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                ListItem(
                    headlineContent = { Text("Match wallpaper colours") },
                    supportingContent = { Text("Material You dynamic colour") },
                    trailingContent = {
                        Switch(checked = s.dynamic, onCheckedChange = { c -> vm.updateSettings { it.copy(dynamic = c) } })
                    }
                )
            }
        }
        item {
            Row(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Palette.values().forEach { p ->
                    val selected = s.palette == p && !s.dynamic
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palettePreview(p))
                            .then(
                                if (selected) Modifier.border(
                                    BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface),
                                    CircleShape
                                ) else Modifier
                            )
                            .clickable { vm.updateSettings { it.copy(palette = p, dynamic = false) } },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) Text("✓", color = androidx.compose.ui.graphics.Color.White, fontSize = 18.sp)
                    }
                }
            }
        }
        item {
            ListItem(
                headlineContent = { Text("Pure black in dark mode") },
                supportingContent = { Text("Saves battery on OLED screens") },
                trailingContent = {
                    Switch(checked = s.amoled, onCheckedChange = { c -> vm.updateSettings { it.copy(amoled = c) } })
                }
            )
        }

        // ---- Data ----
        item { Section("Your data") }
        item {
            Row2("Export to Excel (.xlsx)", "Transactions, monthly and category sheets") {
                xlsx.launch("grain-${LocalDate.now()}.xlsx")
            }
        }
        item { Row2("Export to CSV", "Plain text, opens anywhere") { csv.launch("grain-${LocalDate.now()}.csv") } }
        item { Row2("Back up", "Save everything to a file you keep") { backup.launch("grain-backup-${LocalDate.now()}.json") } }
        item { Row2("Restore from backup", "Replaces what is in the app now") { restore.launch(arrayOf("*/*")) } }

        // ---- About ----
        item { Section("About") }
        item {
            ListItem(
                headlineContent = { Text("Private by design") },
                supportingContent = {
                    Text(
                        "Grain has no internet permission, no account, no analytics, no ads and no trackers. " +
                            "Your data lives only on this phone, and leaves it only when you export it."
                    )
                }
            )
        }
    }

    when (dialog) {
        "budget" -> BudgetDialog(s.budget, s.currency, onClose = { dialog = "" }) { v ->
            vm.updateSettings { it.copy(budget = v) }
        }
        "currency" -> CurrencyDialog(s.currency, onClose = { dialog = "" }) { v ->
            vm.updateSettings { it.copy(currency = v) }
        }
        "categories" -> CategoriesDialog(vm, onClose = { dialog = "" })
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore backup?") },
            text = { Text("This replaces all entries currently in Grain with the ones in the backup file.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    vm.restore(uri) { toast(if (it) "Backup restored" else "That file is not a Grain backup") }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun Row2(title: String, subtitle: String, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) }
    )
}

@Composable
private fun BudgetDialog(current: Double, currency: String, onClose: () -> Unit, onSave: (Double) -> Unit) {
    var text by remember {
        mutableStateOf(if (current > 0) java.math.BigDecimal.valueOf(current).stripTrailingZeros().toPlainString() else "")
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Monthly budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Grain divides what is left of this by the days remaining to give your daily allowance.")
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> if (v.length <= 10 && v.all { it.isDigit() || it == '.' }) text = v },
                    prefix = { Text(currency + " ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.toDoubleOrNull() ?: 0.0); onClose() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencyDialog(current: String, onClose: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Currency symbol") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("₹", "$", "€", "£", "¥", "₩", "₽", "₺", "Rs", "AED").forEach {
                        FilterChip(selected = text == it, onClick = { text = it }, label = { Text(it) })
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(4) },
                    label = { Text("Custom") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim().ifEmpty { "₹" }); onClose() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

@Composable
private fun CategoriesDialog(vm: AppViewModel, onClose: () -> Unit) {
    var emoji by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Categories") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                vm.categories.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(c.emoji, fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, Modifier.weight(1f))
                        IconButton(onClick = { vm.removeCategory(c.name) }, enabled = vm.categories.size > 1) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove ${c.name}")
                        }
                    }
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = it.take(6) },
                        modifier = Modifier.width(76.dp),
                        label = { Text("Icon") },
                        singleLine = true
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(20) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Name") },
                        singleLine = true
                    )
                }
                TextButton(
                    onClick = { vm.addCategory(name, emoji); name = ""; emoji = "" },
                    enabled = name.isNotBlank()
                ) { Text("Add category") }
                Text(
                    "Removing a category never deletes entries that already use it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Done") } }
    )
}
