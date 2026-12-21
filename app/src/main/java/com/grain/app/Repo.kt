package com.grain.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** JSON used both for the on-device file and for backup/restore. */
object DataJson {
    fun encode(d: AppData): String {
        val o = JSONObject()
        o.put("app", "grain")
        o.put("version", 1)
        val t = JSONArray()
        d.txns.forEach {
            t.put(
                JSONObject()
                    .put("id", it.id)
                    .put("amount", it.amount)
                    .put("income", it.income)
                    .put("category", it.category)
                    .put("note", it.note)
                    .put("day", it.epochDay)
            )
        }
        val c = JSONArray()
        d.categories.forEach {
            c.put(JSONObject().put("name", it.name).put("emoji", it.emoji))
        }
        o.put("txns", t)
        o.put("categories", c)
        return o.toString()
    }

    fun decode(s: String): AppData {
        val o = JSONObject(s)
        val t = o.optJSONArray("txns") ?: JSONArray()
        val txns = List(t.length()) { i ->
            val x = t.getJSONObject(i)
            Txn(
                id = x.getLong("id"),
                amount = x.getDouble("amount"),
                income = x.optBoolean("income", false),
                category = x.getString("category"),
                note = x.optString("note", ""),
                epochDay = x.getLong("day")
            )
        }
        val c = o.optJSONArray("categories")
        val cats = if (c == null) DEFAULT_CATEGORIES else List(c.length()) { i ->
            val x = c.getJSONObject(i)
            Category(x.getString("name"), x.optString("emoji", "🏷️"))
        }
        return AppData(txns, cats.ifEmpty { DEFAULT_CATEGORIES })
    }
}

/** All storage is local: one JSON file plus SharedPreferences for settings. */
class Repo(context: Context) {
    private val file = File(context.filesDir, "grain.json")
    private val prefs = context.getSharedPreferences("grain_settings", Context.MODE_PRIVATE)

    fun loadData(): AppData {
        val empty = AppData(emptyList(), DEFAULT_CATEGORIES)
        if (!file.exists()) return empty
        return try {
            DataJson.decode(file.readText())
        } catch (e: Exception) {
            // Keep the unreadable file instead of overwriting it.
            file.renameTo(File(file.parentFile, "grain.json.bad"))
            empty
        }
    }

    fun saveData(d: AppData) {
        val tmp = File(file.parentFile, "grain.json.tmp")
        tmp.writeText(DataJson.encode(d))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }

    fun loadSettings(): Settings {
        val d = Settings()
        return Settings(
            budget = prefs.getString("budget", null)?.toDoubleOrNull() ?: d.budget,
            currency = prefs.getString("currency", d.currency) ?: d.currency,
            palette = runCatching { Palette.valueOf(prefs.getString("palette", "")!!) }.getOrDefault(d.palette),
            mode = runCatching { ThemeMode.valueOf(prefs.getString("mode", "")!!) }.getOrDefault(d.mode),
            dynamic = prefs.getBoolean("dynamic", d.dynamic),
            amoled = prefs.getBoolean("amoled", d.amoled)
        )
    }

    fun saveSettings(s: Settings) {
        prefs.edit()
            .putString("budget", s.budget.toString())
            .putString("currency", s.currency)
            .putString("palette", s.palette.name)
            .putString("mode", s.mode.name)
            .putBoolean("dynamic", s.dynamic)
            .putBoolean("amoled", s.amoled)
            .apply()
    }
}
