package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.MonthlyRevenueTrend
import com.example.data.MrrExecutiveSummary
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

/**
 * Recharts-inspired Data Visualization Dashboard Component for tracking
 * Monthly Recurring Revenue (MRR), subscription expansions, and walk-in revenues.
 *
 * Implements Recharts specification:
 * - `<Area type="monotone" dataKey="mrr" />` for Recurring Subscription MRR
 * - `<Bar dataKey="oneTimeRevenue" />` for Upfront / Walk-in / POS Revenue
 * - `<Line type="monotone" dataKey="growthRate" />` for MoM Growth Rate %
 * - `<CartesianGrid strokeDasharray="3 3" />` with subtle dashed guidelines
 * - `<Tooltip />` with interactive crosshair inspection
 * - `<Legend />` with clickable toggle pills
 * - Dual Engine: High-performance Compose Canvas & Recharts HTML5/SVG WebView
 */
@Composable
fun RechartsMrrTrendsDashboardCard(
    summary: MrrExecutiveSummary,
    selectedRangeMonths: Int,
    onRangeSelected: (Int) -> Unit,
    onNavigateToRevenue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trends = summary.trends
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }

    var showMrrArea by remember { mutableStateOf(true) }
    var showOneTimeBar by remember { mutableStateOf(true) }
    var showGrowthLine by remember { mutableStateOf(true) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }
    var useWebViewEngine by remember { mutableStateOf(false) }

    val activePoint = selectedPointIndex?.let { index ->
        trends.getOrNull(index)
    } ?: trends.lastOrNull()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_mrr_trends_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // ==========================================
            // HEADER & ENGINE TOGGLE
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "MRR Trends",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "MRR REVENUE TRENDS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = if (useWebViewEngine) "Recharts SVG" else "Recharts Compose",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "Subscriptions vs Upfront Revenue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Range Selector (3M, 6M, 12M) & Engine Switch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(3, 6, 12).forEach { months ->
                        val isSelected = selectedRangeMonths == months
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clickable { onRangeSelected(months) }
                                .testTag("mrr_range_btn_$months")
                        ) {
                            Text(
                                text = "${months}M",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = { useWebViewEngine = !useWebViewEngine },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("toggle_mrr_recharts_engine_btn")
                    ) {
                        Icon(
                            imageVector = if (useWebViewEngine) Icons.Default.Code else Icons.Default.Brush,
                            contentDescription = "Switch Visualization Engine",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ==========================================
            // EXECUTIVE KPI STRIP (Current MRR, ARR, ARPU, Net New)
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MrrMetricCard(
                    label = "Current MRR",
                    value = "₹" + formatCurrencyAbbreviated(summary.currentMrr),
                    badgeText = "${if (summary.mrrGrowthRate >= 0) "+" else ""}${String.format(Locale.US, "%.1f", summary.mrrGrowthRate)}%",
                    isPositive = summary.mrrGrowthRate >= 0,
                    accentColor = Teal600,
                    modifier = Modifier.weight(1f)
                )
                MrrMetricCard(
                    label = "Annual Run Rate",
                    value = "₹" + formatCurrencyAbbreviated(summary.annualRunRate),
                    badgeText = "12x ARR",
                    isPositive = true,
                    accentColor = Blue500,
                    modifier = Modifier.weight(1f)
                )
                MrrMetricCard(
                    label = "ARPU / Sub",
                    value = "₹${summary.arpu.toInt()}",
                    badgeText = "${summary.activeSubscribers} Subs",
                    isPositive = true,
                    accentColor = Amber500,
                    modifier = Modifier.weight(1f)
                )
                MrrMetricCard(
                    label = "Net New MRR",
                    value = (if (summary.netNewMrrThisMonth >= 0) "+₹" else "-₹") + formatCurrencyAbbreviated(kotlin.math.abs(summary.netNewMrrThisMonth)),
                    badgeText = "Expansion",
                    isPositive = summary.netNewMrrThisMonth >= 0,
                    accentColor = Emerald500,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ==========================================
            // RECHARTS VISUALIZATION ENGINE
            // ==========================================
            if (trends.isNotEmpty()) {
                if (useWebViewEngine) {
                    RechartsMrrWebView(
                        trends = trends,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("recharts_mrr_webview_canvas")
                    )
                } else {
                    RechartsMrrComposeCanvas(
                        trends = trends,
                        showMrrArea = showMrrArea,
                        showOneTimeBar = showOneTimeBar,
                        showGrowthLine = showGrowthLine,
                        selectedIndex = selectedPointIndex,
                        onPointSelected = { selectedPointIndex = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .testTag("recharts_mrr_compose_canvas")
                    )
                }

                // Interactive Crosshair Tooltip
                activePoint?.let { point ->
                    RechartsMrrTooltip(point = point)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No subscription revenue recorded in this period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==========================================
            // RECHARTS LEGEND & DEEP DIVE ACTION
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Legend Pills (<Legend /> in Recharts)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RechartsSeriesLegendPill(
                        label = "MRR",
                        color = Teal600,
                        isActive = showMrrArea,
                        isArea = true,
                        onClick = { showMrrArea = !showMrrArea }
                    )
                    RechartsSeriesLegendPill(
                        label = "One-Time",
                        color = Blue500,
                        isActive = showOneTimeBar,
                        isArea = false,
                        onClick = { showOneTimeBar = !showOneTimeBar }
                    )
                    RechartsSeriesLegendPill(
                        label = "Growth %",
                        color = Amber500,
                        isActive = showGrowthLine,
                        isLine = true,
                        onClick = { showGrowthLine = !showGrowthLine }
                    )
                }

                // Deep-Dive Navigation
                TextButton(
                    onClick = onNavigateToRevenue,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("mrr_deep_dive_btn")
                ) {
                    Text(
                        text = "Full MRR Audit →",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

// ==========================================
// COMPONENT: NATIVE COMPOSE CANVAS (RECHARTS STYLE)
// ==========================================
@Composable
private fun RechartsMrrComposeCanvas(
    trends: List<MonthlyRevenueTrend>,
    showMrrArea: Boolean,
    showOneTimeBar: Boolean,
    showGrowthLine: Boolean,
    selectedIndex: Int?,
    onPointSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryTeal = Teal600
    val secondaryBlue = Blue500
    val growthAmber = Amber500
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val crosshairColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)

    val maxRevenue = remember(trends) {
        val peak = trends.maxOfOrNull { it.totalRevenue.coerceAtLeast(it.mrr) } ?: 100000.0
        peak * 1.15
    }

    val maxGrowth = remember(trends) {
        val peak = trends.maxOfOrNull { kotlin.math.abs(it.growthRatePercent) } ?: 20.0
        (peak * 1.25).coerceAtLeast(15.0)
    }

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trends) {
                    detectTapGestures(
                        onTap = { offset ->
                            val startX = 40.dp.toPx()
                            val chartWidth = size.width - startX - 16.dp.toPx()
                            if (trends.size > 1 && offset.x in startX..(startX + chartWidth)) {
                                val colW = chartWidth / trends.size
                                val idx = ((offset.x - startX) / colW)
                                    .toInt()
                                    .coerceIn(0, trends.size - 1)
                                onPointSelected(idx)
                            }
                        }
                    )
                }
                .pointerInput(trends) {
                    detectDragGestures { change, _ ->
                        val startX = 40.dp.toPx()
                        val chartWidth = size.width - startX - 16.dp.toPx()
                        if (trends.size > 1 && change.position.x in startX..(startX + chartWidth)) {
                            val colW = chartWidth / trends.size
                            val idx = ((change.position.x - startX) / colW)
                                .toInt()
                                .coerceIn(0, trends.size - 1)
                            onPointSelected(idx)
                        }
                    }
                }
        ) {
            val width = size.width
            val height = size.height

            val padLeft = 40.dp.toPx()
            val padRight = 16.dp.toPx()
            val padTop = 16.dp.toPx()
            val padBottom = 26.dp.toPx()

            val chartWidth = width - padLeft - padRight
            val chartHeight = height - padTop - padBottom

            // 1. Cartesian Gridlines (<CartesianGrid strokeDasharray="3 3" />)
            val gridCount = 3
            for (i in 0..gridCount) {
                val y = padTop + (chartHeight / gridCount) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padLeft, y),
                    end = Offset(width - padRight, y),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )
            }

            val count = trends.size
            val colWidth = chartWidth / count.coerceAtLeast(1)

            // Calculate coordinates
            val pointCoords = trends.mapIndexed { idx, item ->
                val cx = padLeft + idx * colWidth + colWidth / 2f
                val yMrr = padTop + chartHeight - ((item.mrr / maxRevenue) * chartHeight).toFloat()
                val yOneTime = padTop + chartHeight - ((item.oneTimeRevenue / maxRevenue) * chartHeight).toFloat()
                val yGrowth = padTop + chartHeight * 0.5f - ((item.growthRatePercent / maxGrowth) * (chartHeight * 0.45f)).toFloat()
                Triple(cx, yMrr, Pair(yOneTime, yGrowth))
            }

            // 2. One-Time Revenue Bars (<Bar />)
            if (showOneTimeBar) {
                val barW = colWidth * 0.32f
                trends.forEachIndexed { idx, item ->
                    val cx = pointCoords[idx].first
                    val barH = ((item.oneTimeRevenue / maxRevenue) * chartHeight).toFloat()
                    val barY = padTop + chartHeight - barH
                    val barX = cx - barW / 2f

                    drawRoundRect(
                        color = secondaryBlue.copy(alpha = 0.85f),
                        topLeft = Offset(barX, barY),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            // 3. Smooth Monotone Spline MRR Area (<Area type="monotone" />)
            if (showMrrArea && pointCoords.size > 1) {
                val areaPath = Path()
                val strokePath = Path()

                strokePath.moveTo(pointCoords[0].first, pointCoords[0].second)
                areaPath.moveTo(pointCoords[0].first, padTop + chartHeight)
                areaPath.lineTo(pointCoords[0].first, pointCoords[0].second)

                for (i in 0 until pointCoords.size - 1) {
                    val p0 = pointCoords[i]
                    val p1 = pointCoords[i + 1]

                    val cp1x = p0.first + (p1.first - p0.first) / 2f
                    val cp1y = p0.second
                    val cp2x = p0.first + (p1.first - p0.first) / 2f
                    val cp2y = p1.second

                    strokePath.cubicTo(cp1x, cp1y, cp2x, cp2y, p1.first, p1.second)
                    areaPath.cubicTo(cp1x, cp1y, cp2x, cp2y, p1.first, p1.second)
                }

                areaPath.lineTo(pointCoords.last().first, padTop + chartHeight)
                areaPath.close()

                // Gradient Area Fill
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(primaryTeal.copy(alpha = 0.35f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartHeight
                    )
                )

                // Spline Line
                drawPath(
                    path = strokePath,
                    color = primaryTeal,
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            // 4. Growth Rate % Line (<Line type="monotone" />)
            if (showGrowthLine && pointCoords.size > 1) {
                val growthPath = Path()
                growthPath.moveTo(pointCoords[0].first, pointCoords[0].third.second)

                for (i in 0 until pointCoords.size - 1) {
                    val p0 = pointCoords[i]
                    val p1 = pointCoords[i + 1]
                    val cp1x = p0.first + (p1.first - p0.first) / 2f
                    val cp1y = p0.third.second
                    val cp2x = p0.first + (p1.first - p0.first) / 2f
                    val cp2y = p1.third.second
                    growthPath.cubicTo(cp1x, cp1y, cp2x, cp2y, p1.first, p1.third.second)
                }

                drawPath(
                    path = growthPath,
                    color = growthAmber,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
                    )
                )

                // Draw dots on growth line
                pointCoords.forEach { pt ->
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(pt.first, pt.third.second)
                    )
                    drawCircle(
                        color = growthAmber,
                        radius = 3.dp.toPx(),
                        center = Offset(pt.first, pt.third.second)
                    )
                }
            }

            // 5. Active Crosshair Line (<Tooltip /> crosshair)
            selectedIndex?.let { idx ->
                if (idx in pointCoords.indices) {
                    val cx = pointCoords[idx].first
                    drawLine(
                        color = crosshairColor,
                        start = Offset(cx, padTop),
                        end = Offset(cx, padTop + chartHeight),
                        strokeWidth = 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )

                    // Target Highlight Circle
                    drawCircle(
                        color = primaryTeal,
                        radius = 6.dp.toPx(),
                        center = Offset(cx, pointCoords[idx].second)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.dp.toPx(),
                        center = Offset(cx, pointCoords[idx].second)
                    )
                }
            }
        }

        // X-Axis Month Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 36.dp, end = 12.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            trends.forEachIndexed { i, item ->
                Text(
                    text = item.monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (selectedIndex == i) FontWeight.Bold else FontWeight.Normal,
                    color = if (selectedIndex == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ==========================================
// COMPONENT: INTERACTIVE RECHARTS TOOLTIP
// ==========================================
@Composable
private fun RechartsMrrTooltip(point: MonthlyRevenueTrend) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("recharts_mrr_tooltip")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${point.monthLabel} (${point.yearMonth})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (point.growthRatePercent >= 0) Emerald500.copy(alpha = 0.15f) else Rose500.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "MoM: ${if (point.growthRatePercent >= 0) "+" else ""}${String.format(Locale.US, "%.1f", point.growthRatePercent)}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (point.growthRatePercent >= 0) Emerald500 else Rose500,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TooltipDetail(label = "Recurring MRR", value = "₹${formatCurrencyAbbreviated(point.mrr)}", dotColor = Teal600)
                TooltipDetail(label = "One-Time Upfront", value = "₹${formatCurrencyAbbreviated(point.oneTimeRevenue)}", dotColor = Blue500)
                TooltipDetail(label = "Total Collected", value = "₹${formatCurrencyAbbreviated(point.totalRevenue)}", dotColor = MaterialTheme.colorScheme.primary)
                TooltipDetail(label = "Active Subs", value = "${point.activeSubscriptions}", dotColor = Amber500)
            }
        }
    }
}

@Composable
private fun TooltipDetail(label: String, value: String, dotColor: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

// ==========================================
// COMPONENT: HTML5/SVG RECHARTS WEBVIEW ENGINE
// ==========================================
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun RechartsMrrWebView(
    trends: List<MonthlyRevenueTrend>,
    modifier: Modifier = Modifier
) {
    val labelsJson = trends.joinToString(",") { "\"${it.monthLabel}\"" }
    val mrrDataJson = trends.joinToString(",") { "${it.mrr.toInt()}" }
    val oneTimeDataJson = trends.joinToString(",") { "${it.oneTimeRevenue.toInt()}" }
    val growthDataJson = trends.joinToString(",") { "${String.format(Locale.US, "%.1f", it.growthRatePercent)}" }

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                body {
                    margin: 0;
                    padding: 8px;
                    background-color: #0f172a;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                    color: #94a3b8;
                    box-sizing: border-box;
                    overflow: hidden;
                }
                .chart-container {
                    width: 100%;
                    height: 190px;
                    position: relative;
                }
                svg {
                    width: 100%;
                    height: 100%;
                }
                .grid-line {
                    stroke: #1e293b;
                    stroke-dasharray: 3 3;
                }
                .bar-onetime {
                    fill: #3b82f6;
                    rx: 3;
                }
                .area-mrr {
                    fill: url(#tealGrad);
                }
                .stroke-mrr {
                    fill: none;
                    stroke: #0d9488;
                    stroke-width: 3;
                }
                .line-growth {
                    fill: none;
                    stroke: #f59e0b;
                    stroke-width: 2;
                    stroke-dasharray: 4 3;
                }
                .dot-growth {
                    fill: #f59e0b;
                    stroke: #fff;
                    stroke-width: 1.5;
                }
                text {
                    fill: #94a3b8;
                    font-size: 10px;
                    text-anchor: middle;
                }
            </style>
        </head>
        <body>
            <div class="chart-container">
                <svg id="recharts-mrr-svg" viewBox="0 0 360 180" preserveAspectRatio="none">
                    <defs>
                        <linearGradient id="tealGrad" x1="0" y1="0" x2="0" y2="1">
                            <stop offset="0%" stop-color="#0d9488" stop-opacity="0.45"/>
                            <stop offset="100%" stop-color="#0d9488" stop-opacity="0.0"/>
                        </linearGradient>
                    </defs>

                    <!-- Cartesian Grid -->
                    <line x1="30" y1="30" x2="330" y2="30" class="grid-line"/>
                    <line x1="30" y1="70" x2="330" y2="70" class="grid-line"/>
                    <line x1="30" y1="110" x2="330" y2="110" class="grid-line"/>
                    <line x1="30" y1="150" x2="330" y2="150" stroke="#334155"/>

                    <g id="bars-group"></g>
                    <path id="mrr-area" class="area-mrr" d=""/>
                    <path id="mrr-stroke" class="stroke-mrr" d=""/>
                    <path id="growth-stroke" class="line-growth" d=""/>
                    <g id="dots-group"></g>
                    <g id="labels-group"></g>
                </svg>
            </div>
            <script>
                const labels = [$labelsJson];
                const mrr = [$mrrDataJson];
                const oneTime = [$oneTimeDataJson];
                const growth = [$growthDataJson];

                const maxRevenue = Math.max(...mrr, ...oneTime, 100000) * 1.15;
                const width = 300;
                const height = 120;
                const left = 30;
                const bottom = 150;
                const colW = width / labels.length;

                const barsGroup = document.getElementById("bars-group");
                const dotsGroup = document.getElementById("dots-group");
                const labelsGroup = document.getElementById("labels-group");

                let areaD = "M " + (left + colW / 2) + " " + bottom;
                let strokeD = "";
                let growthD = "";

                labels.forEach((label, i) => {
                    const cx = left + i * colW + colW / 2;
                    const barW = colW * 0.32;

                    // One-Time Bar
                    const hBar = (oneTime[i] / maxRevenue) * height;
                    const yBar = bottom - hBar;
                    const rect = document.createElementNS("http://www.w3.org/2000/svg", "rect");
                    rect.setAttribute("x", cx - barW / 2);
                    rect.setAttribute("y", yBar);
                    rect.setAttribute("width", barW);
                    rect.setAttribute("height", hBar);
                    rect.setAttribute("class", "bar-onetime");
                    barsGroup.appendChild(rect);

                    // MRR Spline Point
                    const yMrr = bottom - (mrr[i] / maxRevenue) * height;
                    if (i === 0) {
                        strokeD += "M " + cx + " " + yMrr;
                        areaD += " L " + cx + " " + yMrr;
                    } else {
                        strokeD += " L " + cx + " " + yMrr;
                        areaD += " L " + cx + " " + yMrr;
                    }

                    // Growth Line Point
                    const yGrowth = bottom - height * 0.5 - (growth[i] / 20) * (height * 0.4);
                    if (i === 0) {
                        growthD += "M " + cx + " " + yGrowth;
                    } else {
                        growthD += " L " + cx + " " + yGrowth;
                    }

                    const dot = document.createElementNS("http://www.w3.org/2000/svg", "circle");
                    dot.setAttribute("cx", cx);
                    dot.setAttribute("cy", yGrowth);
                    dot.setAttribute("r", "3");
                    dot.setAttribute("class", "dot-growth");
                    dotsGroup.appendChild(dot);

                    // X-Axis Month label
                    const txt = document.createElementNS("http://www.w3.org/2000/svg", "text");
                    txt.setAttribute("x", cx);
                    txt.setAttribute("y", "168");
                    txt.textContent = label;
                    labelsGroup.appendChild(txt);
                });

                areaD += " L " + (left + (labels.length - 1) * colW + colW / 2) + " " + bottom + " Z";

                document.getElementById("mrr-area").setAttribute("d", areaD);
                document.getElementById("mrr-stroke").setAttribute("d", strokeD);
                document.getElementById("growth-stroke").setAttribute("d", growthD);
            </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                webViewClient = WebViewClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                setBackgroundColor(0)
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        },
        modifier = modifier
    )
}

// ==========================================
// COMPONENT: METRIC CARD HELPER
// ==========================================
@Composable
private fun MrrMetricCard(
    label: String,
    value: String,
    badgeText: String,
    isPositive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = if (isPositive) Emerald500 else Rose500,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ==========================================
// COMPONENT: RECHARTS SERIES LEGEND PILL
// ==========================================
@Composable
private fun RechartsSeriesLegendPill(
    label: String,
    color: Color,
    isActive: Boolean,
    isArea: Boolean = false,
    isLine: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = if (isActive) color.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLine) {
                Box(
                    modifier = Modifier
                        .width(10.dp)
                        .height(3.dp)
                        .background(if (isActive) color else Color.Gray)
                )
            } else if (isArea) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) color else Color.Gray)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isActive) color else Color.Gray)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) color else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatCurrencyAbbreviated(amount: Double): String {
    return when {
        amount >= 100000.0 -> String.format(Locale.US, "%.1fL", amount / 100000.0)
        amount >= 1000.0 -> String.format(Locale.US, "%.1fk", amount / 1000.0)
        else -> String.format(Locale.US, "%.0f", amount)
    }
}
