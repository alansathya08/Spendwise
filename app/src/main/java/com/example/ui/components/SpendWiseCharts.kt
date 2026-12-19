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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.formatCompactCurrency
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroStart
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.Ink900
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
                LegendDot(color = MaterialTheme.colorScheme.primary, label = "Expense")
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
        val expenseColor = MaterialTheme.colorScheme.primary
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
                        brush = Brush.verticalGradient(
                            colors = listOf(semantic.income, semantic.income.copy(alpha = 0.65f)),
                            startY = h - incH,
                            endY = h
                        ),
                        topLeft = Offset(centerX - barW - gap / 2f, h - incH),
                        size = Size(barW, incH),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
                if (expH > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(expenseColor, IndigoLight.copy(alpha = 0.72f)),
                            startY = h - expH,
                            endY = h
                        ),
                        topLeft = Offset(centerX + gap / 2f, h - expH),
                        size = Size(barW, expH),
                        cornerRadius = CornerRadius(8f, 8f)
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
    val peakIdx = remember(points) { points.indices.maxByOrNull { points[it].expense } ?: points.lastIndex }
    var selectedIdx by remember(points) { mutableIntStateOf(peakIdx) }
    val safeSelectedIdx = selectedIdx.coerceIn(0, points.lastIndex)

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textMeasurer = rememberTextMeasurer()

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = points[safeSelectedIdx]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Peak: ${formatCompactCurrency(maxExpense, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${activePoint.label}: ${formatCompactCurrency(activePoint.expense, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                color = lineColor
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size == 1) {
                            selectedIdx = 0
                        } else {
                            val padX = 16f
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                            selectedIdx = (frac * points.lastIndex + 0.5f).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
                }
        ) {
            val topPad = 42f
            val bottomPad = 14f
            val sidePad = 16f
            val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val usableW = (size.width - sidePad * 2f).coerceAtLeast(1f)

            listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                val y = topPad + h * (1f - frac)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f
                else sidePad + (idx.toFloat() / (points.size - 1)) * usableW
                val ratio = (pt.expense / maxExpense).toFloat() * progress
                val y = topPad + (1f - ratio) * h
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
                    lineTo(coords.last().x, topPad + h)
                    lineTo(coords.first().x, topPad + h)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lineColor.copy(alpha = 0.28f),
                            IndigoLight.copy(alpha = 0.08f),
                            lineColor.copy(alpha = 0.0f)
                        ),
                        startY = topPad,
                        endY = topPad + h
                    )
                )
                drawPath(
                    path = strokePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(IndigoLight, lineColor, IndigoHeroStart)
                    ),
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
            }

            // Draw nodes
            coords.forEachIndexed { idx, pt ->
                val isSelected = idx == safeSelectedIdx
                if (isSelected) {
                    drawCircle(color = lineColor.copy(alpha = 0.20f), radius = 16f, center = pt)
                    drawCircle(color = surfaceColor, radius = 9.5f, center = pt)
                    drawCircle(color = lineColor, radius = 6.5f, center = pt)
                } else {
                    drawCircle(color = surfaceColor, radius = 7.5f, center = pt)
                    drawCircle(color = lineColor.copy(alpha = 0.85f), radius = 4.5f, center = pt)
                }
            }

            // Floating dark rounded pill tooltip above selected node
            val tipPoint = coords[safeSelectedIdx]
            val tipText = formatCompactCurrency(points[safeSelectedIdx].expense, currencyCode)
            val measured = textMeasurer.measure(
                text = tipText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                )
            )
            val pillPadH = 14f
            val pillPadV = 7f
            val pillW = measured.size.width + pillPadH * 2f
            val pillH = measured.size.height + pillPadV * 2f
            val pillLeft = (tipPoint.x - pillW / 2f).coerceIn(2f, (size.width - pillW - 2f).coerceAtLeast(2f))
            val pillTop = (tipPoint.y - pillH - 18f).coerceAtLeast(2f)

            drawRoundRect(
                color = Ink900,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
            )
            // Small downward pointer triangle
            val triCenterX = tipPoint.x.coerceIn(pillLeft + 14f, pillLeft + pillW - 14f)
            val triPath = Path().apply {
                moveTo(triCenterX - 7f, pillTop + pillH - 1f)
                lineTo(triCenterX + 7f, pillTop + pillH - 1f)
                lineTo(triCenterX, pillTop + pillH + 7f)
                close()
            }
            drawPath(path = triPath, color = Ink900)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(pillLeft + pillPadH, pillTop + pillPadV)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEachIndexed { idx, pt ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == safeSelectedIdx) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == safeSelectedIdx) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
    centerSummaryLayout: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (breakdown.isEmpty()) {
        ChartEmptyPlaceholder("No expenses recorded in this period.")
        return
    }

    val topItems = breakdown.take(6)
    val totalSpent = breakdown.sumOf { it.amount }.coerceAtLeast(0.0)
    var selectedIdx by remember(breakdown) { mutableIntStateOf(if (centerSummaryLayout) -1 else 0) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(breakdown) { animateIn = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "donut"
    )

    val selected = topItems.getOrNull(selectedIdx)

    if (centerSummaryLayout) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(196.dp)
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
                                    var tapped = -1
                                    topItems.forEachIndexed { idx, item ->
                                        val sweep = (item.amount / sumShown).toFloat() * 360f
                                        if (angle in acc..(acc + sweep)) {
                                            tapped = idx
                                        }
                                        acc += sweep
                                    }
                                    selectedIdx = if (selectedIdx == tapped) -1 else tapped
                                } else {
                                    selectedIdx = -1
                                }
                            }
                        }
                ) {
                    val stroke = 46f
                    val diameter = size.minDimension - stroke - 8f
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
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
                            style = Stroke(width = if (isSelected) stroke + 8f else stroke, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatCompactCurrency(selected?.amount ?: totalSpent, currencyCode),
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selected?.categoryName ?: "Total Spent",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(110.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                topItems.forEachIndexed { idx, item ->
                    val isSelected = idx == selectedIdx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) Color(item.colorHex).copy(alpha = 0.10f)
                                else Color.Transparent
                            )
                            .clickable { selectedIdx = if (selectedIdx == idx) -1 else idx }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(item.colorHex))
                            )
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${String.format("%.0f", item.percentage)}%",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    } else {
        val compactSelected = selected ?: topItems.first()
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
                        text = compactSelected.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(84.dp),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = formatCompactCurrency(compactSelected.amount, currencyCode),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${String.format("%.0f", compactSelected.percentage)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(compactSelected.colorHex),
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
}

@Composable
fun WeeklySpendingBarChart(
    points: List<DailyAmountPoint>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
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
                .height(126.dp),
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
                            color = if (isPeak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height((82f * ratio).dp.coerceAtLeast(if (pt.expense > 0) 8.dp else 4.dp))
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .background(
                                if (isPeak) {
                                    Brush.verticalGradient(listOf(IndigoHeroStart, IndigoHeroEnd))
                                } else if (pt.expense > 0.0) {
                                    Brush.verticalGradient(listOf(IndigoHeroStart.copy(alpha = 0.78f), IndigoLight.copy(alpha = 0.48f)))
                                } else {
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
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
                        color = if (idx == peakIndex) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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
