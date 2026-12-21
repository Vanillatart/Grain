package com.grain.app

import java.time.LocalDate

data class Category(val name: String, val emoji: String)

/** One entry. [amount] is always positive; [income] says which way it goes. */
data class Txn(
    val id: Long,
    val amount: Double,
    val income: Boolean,
    val category: String,
    val note: String,
    val epochDay: Long
) {
    val date: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}

/** Income entries all share this one label. */
const val INCOME = "Income"

val DEFAULT_CATEGORIES = listOf(
    Category("Food", "🍜"),
    Category("Groceries", "🛒"),
    Category("Transport", "🚌"),
    Category("Shopping", "🛍️"),
    Category("Bills", "🧾"),
    Category("Health", "💊"),
    Category("Fun", "🎬"),
    Category("Other", "✨")
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Palette(val label: String) {
    WHEAT("Wheat"),
    OCEAN("Ocean"),
    FOREST("Forest"),
    BERRY("Berry"),
    SUNSET("Sunset"),
    SLATE("Slate")
}

data class Settings(
    val budget: Double = 0.0,
    val currency: String = "₹",
    val palette: Palette = Palette.WHEAT,
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val dynamic: Boolean = false,
    val amoled: Boolean = false
)

data class AppData(val txns: List<Txn>, val categories: List<Category>)
