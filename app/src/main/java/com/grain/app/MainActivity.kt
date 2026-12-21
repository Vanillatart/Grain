package com.grain.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GrainTheme(vm.settings) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    GrainApp(vm)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday() // new day? the allowance rolls over
    }
}

private val TABS: List<Pair<String, ImageVector>> = listOf(
    "Home" to Icons.Filled.Home,
    "Insights" to Icons.Filled.DateRange,
    "History" to Icons.AutoMirrored.Filled.List,
    "Settings" to Icons.Filled.Settings
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrainApp(vm: AppViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showEntry by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Txn?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val emojis = remember(vm.categories) {
        vm.categories.associate { it.name to it.emoji } + (INCOME to "💰")
    }

    fun openNew() { editing = null; showEntry = true }
    fun openEdit(t: Txn) { editing = t; showEntry = true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab != 3) {
                ExtendedFloatingActionButton(
                    onClick = { openNew() },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add") }
                )
            }
        }
    ) { pad ->
        Crossfade(targetState = tab, label = "tabs") { t ->
            when (t) {
                0 -> HomeScreen(vm, pad, emojis, onEdit = { openEdit(it) }, onOpenSettings = { tab = 3 })
                1 -> InsightsScreen(vm, pad, emojis, onEdit = { openEdit(it) })
                2 -> HistoryScreen(vm, pad, emojis, onEdit = { openEdit(it) })
                else -> SettingsScreen(vm, pad)
            }
        }
    }

    if (showEntry) {
        val e = editing
        val fallback = vm.categories.first().name
        val last = vm.txns.firstOrNull { !it.income }?.category
        val del: (() -> Unit)? = if (e != null) {
            {
                vm.delete(e.id)
                showEntry = false
                scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val r = snackbar.showSnackbar("Entry deleted", actionLabel = "Undo")
                    if (r == SnackbarResult.ActionPerformed) vm.upsert(e)
                }
            }
        } else null

        EntrySheet(
            initial = e,
            categories = vm.categories,
            defaultCategory = if (last != null && vm.categories.any { it.name == last }) last else fallback,
            currency = vm.settings.currency,
            today = vm.today,
            onDismiss = { showEntry = false },
            onSave = { amount, income, category, note, day ->
                vm.upsert(
                    Txn(
                        id = e?.id ?: vm.newId(),
                        amount = amount,
                        income = income,
                        category = if (income) INCOME else category,
                        note = note.trim(),
                        epochDay = day.toEpochDay()
                    )
                )
                showEntry = false
            },
            onDelete = del
        )
    }
}
