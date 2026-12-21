package com.grain.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

fun shortDate(d: LocalDate): String = d.format(DateTimeFormatter.ofPattern("d MMM"))

@Composable
fun EmojiBadge(emoji: String, size: Dp = 44.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = (size.value * 0.5f).sp)
    }
}

@Composable
fun TxnRow(
    t: Txn,
    emoji: String,
    currency: String,
    showDate: Boolean,
    onClick: () -> Unit
) {
    val sub = listOfNotNull(
        t.note.ifBlank { null },
        if (showDate) shortDate(t.date) else null
    ).joinToString(" · ")
    val supporting: (@Composable () -> Unit)? =
        if (sub.isNotEmpty()) { @Composable { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) } } else null

    ListItem(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { EmojiBadge(emoji) },
        headlineContent = { Text(t.category, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = supporting,
        trailingContent = {
            Text(
                (if (t.income) "+" else "−") + money(t.amount, currency),
                fontWeight = FontWeight.SemiBold,
                color = if (t.income) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    )
}

@Composable
fun MonthSwitcher(label: String, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        FilledTonalIconButton(onClick = onPrev) { Text("‹", fontSize = 22.sp) }
        Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        FilledTonalIconButton(onClick = onNext, enabled = canNext) { Text("›", fontSize = 22.sp) }
    }
}

/** Simple animated bar chart. [limit] draws a dashed line (e.g. the daily allowance). */
@Composable
fun BarChart(
    values: List<Double>,
    highlight: Int,
    modifier: Modifier = Modifier,
    limit: Double? = null,
    chartHeight: Dp = 120.dp
) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(if (started) 1f else 0f, tween(700), label = "bars")
    val bar = MaterialTheme.colorScheme.primary
    val dim = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val line = MaterialTheme.colorScheme.outline

    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(chartHeight)) {
        val n = values.size.coerceAtLeast(1)
        val maxV = maxOf(values.maxOrNull() ?: 0.0, limit ?: 0.0, 1.0).toFloat()
        val slot = size.width / n
        val gap = slot * 0.28f
        val w = slot - gap
        values.forEachIndexed { i, v ->
            val h = (v.toFloat() / maxV) * size.height * progress
            val x = i * slot + gap / 2
            drawRoundRect(
                color = if (i == highlight) bar else dim,
                topLeft = Offset(x, size.height - maxOf(h, 3f)),
                size = Size(w, maxOf(h, 3f)),
                cornerRadius = CornerRadius(minOf(w, 14f) / 2)
            )
        }
        if (limit != null && limit > 0) {
            val y = size.height - (limit.toFloat() / maxV) * size.height
            drawLine(
                color = line,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
            )
        }
    }
}
