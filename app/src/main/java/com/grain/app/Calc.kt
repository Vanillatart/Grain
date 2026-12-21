package com.grain.app

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

// ---------- money formatting ----------

private val inFmt: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
    maximumFractionDigits = 2
    minimumFractionDigits = 0
}
private val usFmt: NumberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
    maximumFractionDigits = 2
    minimumFractionDigits = 0
}

fun money(v: Double, cur: String, whole: Boolean = false): String {
    val x = if (whole) v.roundToLong().toDouble() else v
    val f = if (cur == "₹") inFmt else usFmt
    val neg = x < -0.004
    return (if (neg) "−" else "") + cur + f.format(abs(x))
}

// ---------- the daily allowance ----------

data class Allowance(
    val perDay: Double,
    val spentToday: Double,
    val leftToday: Double,
    val daysLeft: Int,
    val monthSpent: Double,
    val monthLeft: Double
)

/**
 * Month budget (+ any income logged this month) minus everything spent before today,
 * spread over the days that remain including today. Unspent money rolls forward
 * automatically; overspending shrinks tomorrow's allowance.
 */
fun computeAllowance(txns: List<Txn>, budget: Double, today: LocalDate): Allowance {
    val ym = YearMonth.from(today)
    var income = 0.0
    var spentElsewhere = 0.0
    var spentToday = 0.0
    for (t in txns) {
        val d = t.date
        if (YearMonth.from(d) != ym) continue
        if (t.income) income += t.amount
        else if (d == today) spentToday += t.amount
        else spentElsewhere += t.amount
    }
    val daysLeft = ym.lengthOfMonth() - today.dayOfMonth + 1
    val pool = budget + income - spentElsewhere
    val perDay = pool / daysLeft
    val monthSpent = spentElsewhere + spentToday
    return Allowance(
        perDay = perDay,
        spentToday = spentToday,
        leftToday = perDay - spentToday,
        daysLeft = daysLeft,
        monthSpent = monthSpent,
        monthLeft = budget + income - monthSpent
    )
}

// ---------- month statistics for Insights ----------

data class MonthStats(
    val spent: Double,
    val income: Double,
    val daily: List<Double>,
    val cats: List<Pair<String, Double>>,
    val count: Int,
    val biggest: Txn?
)

fun monthStats(txns: List<Txn>, ym: YearMonth): MonthStats {
    val inMonth = txns.filter { YearMonth.from(it.date) == ym }
    val exp = inMonth.filter { !it.income }
    val daily = MutableList(ym.lengthOfMonth()) { 0.0 }
    exp.forEach { daily[it.date.dayOfMonth - 1] = daily[it.date.dayOfMonth - 1] + it.amount }
    val cats = exp.groupBy { it.category }
        .map { (k, v) -> k to v.sumOf { it.amount } }
        .sortedByDescending { it.second }
    return MonthStats(
        spent = exp.sumOf { it.amount },
        income = inMonth.filter { it.income }.sumOf { it.amount },
        daily = daily,
        cats = cats,
        count = inMonth.size,
        biggest = exp.maxByOrNull { it.amount }
    )
}
