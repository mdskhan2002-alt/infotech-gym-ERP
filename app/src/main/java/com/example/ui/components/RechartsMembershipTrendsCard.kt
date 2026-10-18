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
import com.example.data.MonthlyMembershipTrend
import com.example.ui.theme.*
import java.util.Locale

/**
 * Recharts-inspired Data Visualization Component for Monthly Membership Trends and Churn Rate.
 * Provides:
 * - Dual-axis visualization: Left Axis = Member Volume (Active/New), Right Axis = Churn Rate %
 * - Cartesian grid with subtle dashed guidelines (<CartesianGrid strokeDasharray="3 3" />)
 * - Bar series for New Members and Active Member Base (<Bar />)
 * - Smooth Monotone Spline with Dots for Churn Rate % (<Line type="monotone" />)
 * - Interactive Touch Tooltip with crosshair cursor (<Tooltip />)
 * - Interactive Series Legend (<Legend />)
 * - Dual Engine: Native Compose High-Performance Canvas & Interactive HTML5/SVG Recharts WebView
 */
@Composable
fun RechartsMembershipTrendsCard(
    trends: List<MonthlyMembershipTrend>,
    selectedRangeMonths: Int,
    onRangeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showActiveSeries by remember { mutableStateOf(true) }
    var showNewSeries by remember { mutableStateOf(true) }
    var showChurnSeries by remember { mutableStateOf(true) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }
    var useWebViewEngine by remember { mutableStateOf(false) }

    val activePoint = selectedPointIndex?.let { index ->
        trends.getOrNull(index)
    } ?: trends.lastOrNull()

    // Aggregate KPI calculations
    val avgChurnRate = if (trends.isNotEmpty()) trends.map { it.churnRate }.average() else 0.0
    val totalNewMembers = trends.sumOf { it.newMembers }
    val totalChurnedMembers = trends.sumOf { it.churnedMembers }
    val netGrowthTotal = totalNewMembers - totalChurnedMembers
    val latestTrend = trends.lastOrNull()
    val peakActiveMonth = trends.maxByOrNull { it.activeMembers }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recharts_trends_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header with Recharts Branding & Timeframe Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "Membership Trends & Churn Chart",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Membership Trends & Churn Rate",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Recharts Analytics Engine • Monthly Cohorts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Range Toggle (6M vs 12M)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.height(32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selectedRangeMonths == 6) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onRangeSelected(6) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("recharts_toggle_range_6m")
                        ) {
                            Text(
                                text = "6M",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedRangeMonths == 6) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selectedRangeMonths == 12) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onRangeSelected(12) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("recharts_toggle_range_12m")
                        ) {
                            Text(
                                text = "12M",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedRangeMonths == 12) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Recharts Metric Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RechartsMiniMetric(
                    label = "Avg Churn Rate",
                    value = String.format(Locale.US, "%.1f%%", avgChurnRate),
                    isPositive = avgChurnRate <= 5.0,
                    trendText = if (avgChurnRate <= 5.0) "Healthy (<5%)" else "Attention",
                    color = if (avgChurnRate <= 5.0) Emerald500 else Rose500,
                    modifier = Modifier.weight(1f)
                )
                RechartsMiniMetric(
                    label = "Net Member Growth",
                    value = (if (netGrowthTotal >= 0) "+$netGrowthTotal" else "$netGrowthTotal"),
                    isPositive = netGrowthTotal >= 0,
                    trendText = "+$totalNewMembers new",
                    color = Emerald500,
                    modifier = Modifier.weight(1f)
                )
                RechartsMiniMetric(
                    label = "Current Retention",
                    value = String.format(Locale.US, "%.1f%%", latestTrend?.retentionRate ?: 95.0),
                    isPositive = true,
                    trendText = "Peak ${peakActiveMonth?.monthLabel ?: "N/A"}",
                    color = Blue500,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Engine Mode Switcher Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Legend Pills (<Legend /> in Recharts)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RechartsLegendPill(
                        label = "Active Base",
                        color = Blue500,
                        isActive = showActiveSeries,
                        onClick = { showActiveSeries = !showActiveSeries }
                    )
                    RechartsLegendPill(
                        label = "New Joins",
                        color = Emerald500,
                        isActive = showNewSeries,
                        onClick = { showNewSeries = !showNewSeries }
                    )
                    RechartsLegendPill(
                        label = "Churn %",
                        color = Rose500,
                        isLine = true,
                        isActive = showChurnSeries,
                        onClick = { showChurnSeries = !showChurnSeries }
                    )
                }

                // Web/Native Switcher
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { useWebViewEngine = !useWebViewEngine }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (useWebViewEngine) Icons.Default.Html else Icons.Default.BarChart,
                        contentDescription = "Switch Engine",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (useWebViewEngine) "Recharts Web" else "Native Canvas",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main Data Visualization Viewport
            if (useWebViewEngine) {
                RechartsWebViewCanvas(
                    trends = trends,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                )
            } else {
                RechartsNativeComposeCanvas(
                    trends = trends,
                    showActiveSeries = showActiveSeries,
                    showNewSeries = showNewSeries,
                    showChurnSeries = showChurnSeries,
                    selectedIndex = selectedPointIndex,
                    onSelectIndex = { selectedPointIndex = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }

            // Interactive Tooltip Panel (<Tooltip /> in Recharts)
            AnimatedVisibility(
                visible = activePoint != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                activePoint?.let { point ->
                    RechartsTooltipCard(point = point)
                }
            }
        }
    }
}

/**
 * Native Jetpack Compose Dual-Axis Chart mimicking Recharts:
 * - Left Axis: Members count
 * - Right Axis: Churn percentage
 * - Cartesian grid lines
 * - Bars for New & Active Members
 * - Cubic Spline with Dot markers for Churn Rate %
 * - Touch & Drag Scrubbing
 */
@Composable
fun RechartsNativeComposeCanvas(
    trends: List<MonthlyMembershipTrend>,
    showActiveSeries: Boolean,
    showNewSeries: Boolean,
    showChurnSeries: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (trends.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No trend data available", style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    val maxMembers = (trends.maxOfOrNull { it.activeMembers } ?: 200).coerceAtLeast(50)
    val maxMembersCeil = ((maxMembers / 50) + 1) * 50
    val maxChurnRate = (trends.maxOfOrNull { it.churnRate } ?: 10.0).coerceAtLeast(8.0)
    val maxChurnCeil = ((maxChurnRate / 5).toInt() + 1) * 5.0

    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    val activeBarGradient = listOf(Blue500, Teal600)
    val newBarGradient = listOf(Emerald500, Teal500)

    BoxWithConstraints(modifier = modifier) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        val paddingLeft = 36f
        val paddingRight = 36f
        val paddingTop = 18f
        val paddingBottom = 28f

        val chartWidth = (width - paddingLeft - paddingRight).coerceAtLeast(10f)
        val chartHeight = (height - paddingTop - paddingBottom).coerceAtLeast(10f)

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trends) {
                    detectTapGestures(
                        onPress = { offset ->
                            val relativeX = offset.x - paddingLeft
                            if (relativeX in 0f..chartWidth) {
                                val colWidth = chartWidth / trends.size
                                val index = (relativeX / colWidth).toInt().coerceIn(0, trends.size - 1)
                                onSelectIndex(index)
                            }
                        }
                    )
                }
                .pointerInput(trends) {
                    detectDragGestures(
                        onDrag = { change, _ ->
                            val relativeX = change.position.x - paddingLeft
                            if (relativeX in 0f..chartWidth) {
                                val colWidth = chartWidth / trends.size
                                val index = (relativeX / colWidth).toInt().coerceIn(0, trends.size - 1)
                                onSelectIndex(index)
                            }
                        },
                        onDragEnd = { /* Keep selected */ }
                    )
                }
        ) {
            val gridColor = Color.Gray.copy(alpha = 0.2f)
            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

            // 1. Draw Cartesian Grid Lines (<CartesianGrid strokeDasharray="3 3" />)
            val gridSteps = 4
            for (step in 0..gridSteps) {
                val y = paddingTop + (chartHeight / gridSteps) * step
                drawLine(
                    color = gridColor,
                    start = Offset(paddingLeft, y),
                    end = Offset(width - paddingRight, y),
                    strokeWidth = 1f,
                    pathEffect = dashedEffect
                )
            }

            val colWidth = chartWidth / trends.size

            // 2. Draw Selected Column Highlight Cursor
            selectedIndex?.let { idx ->
                val xCenter = paddingLeft + (idx + 0.5f) * colWidth
                drawLine(
                    color = Color.White.copy(alpha = 0.4f),
                    start = Offset(xCenter, paddingTop),
                    end = Offset(xCenter, height - paddingBottom),
                    strokeWidth = 2f,
                    pathEffect = dashedEffect
                )
                drawCircle(
                    color = highlightColor,
                    radius = colWidth * 0.45f,
                    center = Offset(xCenter, paddingTop + chartHeight / 2)
                )
            }

            // 3. Draw Bars (<Bar dataKey="newMembers" /> and <Bar dataKey="activeMembers" />)
            trends.forEachIndexed { i, item ->
                val colStart = paddingLeft + i * colWidth
                val barAvailableWidth = colWidth * 0.72f
                val barSubWidth = barAvailableWidth / (if (showActiveSeries && showNewSeries) 2f else 1f)
                val barGap = colWidth * 0.14f

                var currentX = colStart + barGap

                // Active Base Bar
                if (showActiveSeries) {
                    val activeBarHeight = (item.activeMembers.toFloat() / maxMembersCeil) * chartHeight
                    val barY = paddingTop + (chartHeight - activeBarHeight)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = activeBarGradient
                        ),
                        topLeft = Offset(currentX, barY),
                        size = Size(barSubWidth * 0.9f, activeBarHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    currentX += barSubWidth
                }

                // New Joinings Bar
                if (showNewSeries) {
                    val newBarHeight = (item.newMembers.toFloat() / maxMembersCeil) * chartHeight * 3.5f // Scaled for visible trend
                    val clampedHeight = newBarHeight.coerceAtMost(chartHeight)
                    val barY = paddingTop + (chartHeight - clampedHeight)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = newBarGradient
                        ),
                        topLeft = Offset(currentX, barY),
                        size = Size(barSubWidth * 0.9f, clampedHeight),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }

            // 4. Draw Churn Rate Line (<Line type="monotone" dataKey="churnRate" />)
            if (showChurnSeries && trends.isNotEmpty()) {
                val linePoints = trends.mapIndexed { i, item ->
                    val x = paddingLeft + (i + 0.5f) * colWidth
                    val normalizedChurn = (item.churnRate.toFloat() / maxChurnCeil.toFloat()).coerceIn(0f, 1f)
                    val y = paddingTop + (chartHeight * (1f - normalizedChurn))
                    Offset(x, y)
                }

                // Smooth Spline Path
                val path = Path()
                if (linePoints.isNotEmpty()) {
                    path.moveTo(linePoints[0].x, linePoints[0].y)
                    for (k in 0 until linePoints.size - 1) {
                        val p0 = linePoints[k]
                        val p1 = linePoints[k + 1]
                        val midX = (p0.x + p1.x) / 2
                        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                // Draw Smooth Line
                drawPath(
                    path = path,
                    color = Rose500,
                    style = Stroke(width = 3.5f)
                )

                // Draw Dots (<Dot r={4} />)
                linePoints.forEachIndexed { idx, point ->
                    val isSelected = selectedIndex == idx
                    // Outer dot glow
                    drawCircle(
                        color = if (isSelected) Rose500.copy(alpha = 0.4f) else Color.White,
                        radius = if (isSelected) 8f else 4.5f,
                        center = point
                    )
                    // Inner dot fill
                    drawCircle(
                        color = Rose500,
                        radius = if (isSelected) 5f else 3f,
                        center = point
                    )
                }
            }
        }

        // 5. X-Axis Label Overlay (Month names)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp)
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

/**
 * Interactive Tooltip Component (<Tooltip /> in Recharts)
 */
@Composable
fun RechartsTooltipCard(point: MonthlyMembershipTrend) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .testTag("recharts_tooltip")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = point.fullLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (point.churnRate <= 4.5) Emerald500.copy(alpha = 0.15f) else Rose500.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "Churn: ${point.churnRate}%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (point.churnRate <= 4.5) Emerald500 else Rose500,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TooltipItem(label = "Active Members", value = "${point.activeMembers}", dotColor = Blue500)
                TooltipItem(label = "New Joins", value = "+${point.newMembers}", dotColor = Emerald500)
                TooltipItem(label = "Churned / Expired", value = "${point.churnedMembers}", dotColor = Rose500)
                TooltipItem(label = "Net Flow", value = (if (point.netGrowth >= 0) "+${point.netGrowth}" else "${point.netGrowth}"), dotColor = Teal600)
            }
        }
    }
}

@Composable
private fun TooltipItem(label: String, value: String, dotColor: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

/**
 * Legend Pill for toggling data series (<Legend /> in Recharts)
 */
@Composable
fun RechartsLegendPill(
    label: String,
    color: Color,
    isActive: Boolean,
    isLine: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) color.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = if (isActive) color.copy(alpha = 0.5f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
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

/**
 * Metric Badge helper for the Recharts summary strip
 */
@Composable
fun RechartsMiniMetric(
    label: String,
    value: String,
    isPositive: Boolean,
    trendText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(
                text = trendText,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = if (isPositive) Emerald500 else Rose500,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * HTML5 Recharts Web Engine rendered inside a WebView for 100% Recharts SVG fidelity.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RechartsWebViewCanvas(
    trends: List<MonthlyMembershipTrend>,
    modifier: Modifier = Modifier
) {
    val labelsJson = trends.joinToString(",") { "\"${it.monthLabel}\"" }
    val activeDataJson = trends.joinToString(",") { "${it.activeMembers}" }
    val newDataJson = trends.joinToString(",") { "${it.newMembers}" }
    val churnDataJson = trends.joinToString(",") { "${it.churnRate}" }

    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                body {
                    margin: 0;
                    padding: 8px;
                    background-color: #0f172a;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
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
                .axis line, .axis path {
                    stroke: #334155;
                    stroke-width: 1;
                }
                .grid line {
                    stroke: #1e293b;
                    stroke-dasharray: 3 3;
                }
                .bar-active {
                    fill: #0ea5e9;
                    rx: 3;
                }
                .bar-new {
                    fill: #10b981;
                    rx: 3;
                }
                .line-churn {
                    fill: none;
                    stroke: #f43f5e;
                    stroke-width: 2.5;
                }
                .dot {
                    fill: #f43f5e;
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
                <svg id="recharts-svg" viewBox="0 0 360 180" preserveAspectRatio="none">
                    <!-- Cartesian Grid -->
                    <line x1="30" y1="30" x2="330" y2="30" stroke="#1e293b" stroke-dasharray="3 3"/>
                    <line x1="30" y1="70" x2="330" y2="70" stroke="#1e293b" stroke-dasharray="3 3"/>
                    <line x1="30" y1="110" x2="330" y2="110" stroke="#1e293b" stroke-dasharray="3 3"/>
                    <line x1="30" y1="150" x2="330" y2="150" stroke="#334155"/>

                    <!-- Left Axis Labels (Members) -->
                    <text x="18" y="34" style="text-anchor: end;">200</text>
                    <text x="18" y="74" style="text-anchor: end;">100</text>
                    <text x="18" y="114" style="text-anchor: end;">50</text>
                    <text x="18" y="154" style="text-anchor: end;">0</text>

                    <!-- Right Axis Labels (Churn %) -->
                    <text x="345" y="34" style="text-anchor: start;">8%</text>
                    <text x="345" y="74" style="text-anchor: start;">6%</text>
                    <text x="345" y="114" style="text-anchor: start;">4%</text>
                    <text x="345" y="154" style="text-anchor: start;">0%</text>

                    <!-- Dynamic SVG Bars & Line generated from trends data -->
                    <g id="bars-group"></g>
                    <path id="churn-path" class="line-churn" d=""/>
                    <g id="dots-group"></g>
                    <g id="labels-group"></g>
                </svg>
            </div>
            <script>
                const labels = [$labelsJson];
                const active = [$activeDataJson];
                const newJoins = [$newDataJson];
                const churn = [$churnDataJson];

                const maxActive = Math.max(...active, 200);
                const maxChurn = 10;
                const width = 300;
                const height = 120;
                const left = 30;
                const bottom = 150;

                const colWidth = width / labels.length;
                let pathD = "";

                const barsGroup = document.getElementById("bars-group");
                const dotsGroup = document.getElementById("dots-group");
                const labelsGroup = document.getElementById("labels-group");

                labels.forEach((label, i) => {
                    const cx = left + i * colWidth + colWidth / 2;
                    const barW = colWidth * 0.35;

                    // Active bar
                    const hAct = (active[i] / maxActive) * height;
                    const yAct = bottom - hAct;
                    const rectAct = document.createElementNS("http://www.w3.org/2000/svg", "rect");
                    rectAct.setAttribute("x", cx - barW - 1);
                    rectAct.setAttribute("y", yAct);
                    rectAct.setAttribute("width", barW);
                    rectAct.setAttribute("height", hAct);
                    rectAct.setAttribute("class", "bar-active");
                    barsGroup.appendChild(rectAct);

                    // New bar
                    const hNew = (newJoins[i] / 50) * height * 0.8;
                    const yNew = bottom - hNew;
                    const rectNew = document.createElementNS("http://www.w3.org/2000/svg", "rect");
                    rectNew.setAttribute("x", cx + 1);
                    rectNew.setAttribute("y", yNew);
                    rectNew.setAttribute("width", barW);
                    rectNew.setAttribute("height", hNew);
                    rectNew.setAttribute("class", "bar-new");
                    barsGroup.appendChild(rectNew);

                    // Churn Line Point
                    const yChurn = bottom - (churn[i] / maxChurn) * height;
                    if (i === 0) {
                        pathD += "M " + cx + " " + yChurn;
                    } else {
                        pathD += " L " + cx + " " + yChurn;
                    }

                    const dot = document.createElementNS("http://www.w3.org/2000/svg", "circle");
                    dot.setAttribute("cx", cx);
                    dot.setAttribute("cy", yChurn);
                    dot.setAttribute("r", "3.5");
                    dot.setAttribute("class", "dot");
                    dotsGroup.appendChild(dot);

                    // Month text
                    const txt = document.createElementNS("http://www.w3.org/2000/svg", "text");
                    txt.setAttribute("x", cx);
                    txt.setAttribute("y", "168");
                    txt.textContent = label;
                    labelsGroup.appendChild(txt);
                });

                document.getElementById("churn-path").setAttribute("d", pathD);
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
                loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
        },
        modifier = modifier
    )
}
