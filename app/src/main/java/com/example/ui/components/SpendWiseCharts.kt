package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCurrency
import com.example.core.formatCurrency
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import com.example.viewmodel.CategoryBreakdown
import com.example.viewmodel.DailyAmountPoint
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun IncomeExpenseBarChart(
    points: List<DailyAmountPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    var selectedIdx by remember(points) { mutableIntStateOf(-1) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animateIn = true }
    val progress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "barChart"
    )

    if (points.isEmpty()) {
        ChartEmptyPlaceholder("Add income or expenses to see cashflow trends.")
        return
    }

    val maxVal = points.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1.0)
    val selected = points.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(color = semantic.income, label = "Income")
                LegendDot(color = semantic.expense, label = "Expense")
            }
            if (selected != null) {
                Text(
                    text = "${selected.label}: +${formatCompactCurrency(selected.income, currencyCode)} / -${formatCompactCurrency(selected.expense, currencyCode)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty()) {
                            val groupWidth = size.width / points.size.toFloat()
                            val idx = (offset.x / groupWidth).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = if (selectedIdx == idx) -1 else idx
                        }
                    }
                }
        ) {
            val h = size.height - 8f
            val w = size.width
            // Horizontal gridlines
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = h * (1f - frac)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val groupW = w / points.size.toFloat()
            val barW = (groupW * 0.28f).coerceIn(8f, 26f)
            val gap = (barW * 0.28f).coerceAtLeast(3f)

            points.forEachIndexed { idx, pt ->
                val centerX = idx * groupW + groupW / 2f
                val incH = ((pt.income / maxVal).toFloat() * h * progress).coerceAtLeast(if (pt.income > 0) 4f else 0f)
                val expH = ((pt.expense / maxVal).toFloat() * h * progress).coerceAtLeast(if (pt.expense > 0) 4f else 0f)

                if (selectedIdx == idx) {
                    drawRoundRect(
                        color = gridColor.copy(alpha = 0.22f),
                        topLeft = Offset(idx * groupW + 2f, 0f),
                        size = Size(groupW - 4f, h),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                if (incH > 0f) {
                    drawRoundRect(
                        color = semantic.income,
                        topLeft = Offset(centerX - barW - gap / 2f, h - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        color = semantic.expense,
                        topLeft = Offset(centerX + gap / 2f, h - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selectedIdx == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (selectedIdx == idx) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseTrendLineChart(
    points: List<DailyAmountPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(points) { animateIn = true }
    val progress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "lineChart"
    )

    if (points.isEmpty() || points.all { it.expense == 0.0 }) {
        ChartEmptyPlaceholder("No expense trend data in this period yet.")
        return
    }

    val maxExpense = points.maxOf { it.expense }.coerceAtLeast(1.0)
    val lineColor = semantic.expense
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Peak: ${formatCompactCurrency(maxExpense, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Latest: ${formatCompactCurrency(points.last().expense, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                color = lineColor
            )
        }
        Spacer(Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val h = size.height - 16f
            val w = size.width
            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = h * (1f - frac) + 8f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
                val ratio = (pt.expense / maxExpense).toFloat() * progress
                val y = (1f - ratio) * h + 8f
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, h + 8f)
                    lineTo(coords.first().x, h + 8f)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.0f))
                    )
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = surfaceColor, radius = 8f, center = pt)
                drawCircle(color = lineColor, radius = 5f, center = pt)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    breakdown: List<CategoryBreakdown>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (breakdown.isEmpty()) {
        ChartEmptyPlaceholder("No expenses recorded in this period.")
        return
    }

    val topItems = breakdown.take(6)
    val total = breakdown.sumOf { it.amount }.coerceAtLeast(1.0)
    var selectedIdx by remember(breakdown) { mutableIntStateOf(0) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(breakdown) { animateIn = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "donut"
    )

    val selected = topItems.getOrNull(selectedIdx) ?: topItems.first()

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(152.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(152.dp)
                    .pointerInput(topItems) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            if (dist >= cx * 0.35f) {
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0f) angle += 360f
                                val sumShown = topItems.sumOf { it.amount }.coerceAtLeast(1.0)
                                var acc = 0f
                                topItems.forEachIndexed { idx, item ->
                                    val sweep = (item.amount / sumShown).toFloat() * 360f
                                    if (angle in acc..(acc + sweep)) {
                                        selectedIdx = idx
                                    }
                                    acc += sweep
                                }
                            }
                        }
                    }
            ) {
                val stroke = 34f
                val diameter = size.minDimension - stroke
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                var startAngle = -90f
                val sumShown = topItems.sumOf { it.amount }.coerceAtLeast(1.0)
                topItems.forEachIndexed { idx, item ->
                    val sweep = ((item.amount / sumShown).toFloat() * 360f) * sweepScale
                    val isSelected = idx == selectedIdx
                    drawArc(
                        color = Color(item.colorHex),
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = if (isSelected) stroke + 7f else stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(84.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = formatCompactCurrency(selected.amount, currencyCode),
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${String.format("%.0f", selected.percentage)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(selected.colorHex),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            topItems.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) Color(item.colorHex).copy(alpha = 0.10f)
                            else Color.Transparent
                        )
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(item.colorHex))
                        )
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    Text(
                        text = formatCompactCurrency(item.amount, currencyCode),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklySpendingBarChart(
    points: List<DailyAmountPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    if (points.isEmpty() || points.all { it.expense == 0.0 }) {
        ChartEmptyPlaceholder("No spending recorded in the last 7 days.")
        return
    }
    val maxExpense = points.maxOf { it.expense }.coerceAtLeast(1.0)
    val peakIndex = points.indices.maxByOrNull { points[it].expense } ?: -1

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, pt ->
                val ratio = (pt.expense / maxExpense).toFloat().coerceIn(0f, 1f)
                val isPeak = idx == peakIndex && pt.expense > 0.0
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (pt.expense > 0.0) {
                        Text(
                            text = formatCompactCurrency(pt.expense, currencyCode),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMono,
                            color = if (isPeak) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height((76f * ratio).dp.coerceAtLeast(if (pt.expense > 0) 6.dp else 3.dp))
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(
                                if (isPeak) semantic.expense
                                else if (pt.expense > 0.0) semantic.expense.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            points.forEachIndexed { idx, pt ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == peakIndex) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ChartEmptyPlaceholder(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
