package com.grain.app

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repo(app)
    private val lock = Mutex()
    private val initial = repo.loadData()

    var txns by mutableStateOf(sorted(initial.txns))
        private set
    var categories by mutableStateOf(initial.categories)
        private set
    var settings by mutableStateOf(repo.loadSettings())
        private set
    var today by mutableStateOf(LocalDate.now())
        private set

    private fun sorted(l: List<Txn>) =
        l.sortedWith(compareByDescending<Txn> { it.epochDay }.thenByDescending { it.id })

    private fun persist() {
        val snapshot = AppData(txns, categories)
        viewModelScope.launch(Dispatchers.IO) { lock.withLock { repo.saveData(snapshot) } }
    }

    fun refreshToday() {
        val now = LocalDate.now()
        if (now != today) today = now
    }

    fun newId(): Long = maxOf(System.currentTimeMillis(), (txns.maxOfOrNull { it.id } ?: 0L) + 1)

    fun upsert(t: Txn) {
        txns = sorted(txns.filter { it.id != t.id } + t)
        persist()
    }

    fun delete(id: Long) {
        txns = txns.filter { it.id != id }
        persist()
    }

    fun updateSettings(f: (Settings) -> Settings) {
        settings = f(settings)
        repo.saveSettings(settings)
    }

    fun addCategory(name: String, emoji: String) {
        val n = name.trim()
        if (n.isEmpty() || n.equals(INCOME, ignoreCase = true)) return
        if (categories.any { it.name.equals(n, ignoreCase = true) }) return
        categories = categories + Category(n, emoji.trim().ifEmpty { "🏷️" })
        persist()
    }

    fun removeCategory(name: String) {
        if (categories.size <= 1) return
        categories = categories.filter { it.name != name }
        persist()
    }

    private fun replaceAll(d: AppData) {
        txns = sorted(d.txns)
        categories = d.categories
        persist()
    }

    fun export(uri: Uri, kind: ExportKind, onDone: (Boolean) -> Unit) {
        val data = AppData(txns, categories)
        val cur = settings.currency
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("no stream")
                    out.use {
                        when (kind) {
                            ExportKind.XLSX -> Exporter.xlsx(it, data.txns, cur)
                            ExportKind.CSV -> it.write(Exporter.csv(data.txns).toByteArray(Charsets.UTF_8))
                            ExportKind.BACKUP -> it.write(DataJson.encode(data).toByteArray(Charsets.UTF_8))
                        }
                    }
                }.isSuccess
            }
            onDone(ok)
        }
    }

    fun restore(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.use { it.readBytes().toString(Charsets.UTF_8) } ?: error("no stream")
                    DataJson.decode(text)
                }.getOrNull()
            }
            if (data != null) replaceAll(data)
            onDone(data != null)
        }
    }
}
