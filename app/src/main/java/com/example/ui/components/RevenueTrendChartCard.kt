package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import com.example.data.MonthlyRevenueTrend
import java.text.NumberFormat
import java.util.Locale

/**
 * Interactive Visual Chart Component for tracking Monthly Recurring Revenue (MRR)
 * and multi-month subscription revenue trends.
 * Built with high-performance Jetpack Compose Canvas, smooth Bezier curves,
 * dynamic gradient area fill, and touch crosshair tooltips.
 */
@Composable
fun RevenueTrendChartCard(
    trends: List<MonthlyRevenueTrend>,
    selectedRangeMonths: Int,
    onRangeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val activePoint = selectedPointIndex?.let { index ->
        trends.getOrNull(index)
    } ?: trends.lastOrNull()

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("revenue_trend_chart_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header with Range Selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            tint = primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "MONTHLY RECURRING REVENUE (MRR)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Subscription Revenue Trajectory",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Range Selector (3M, 6M, 12M)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(3, 6, 12).forEach { months ->
                        FilterChip(
                            selected = selectedRangeMonths == months,
                            onClick = { onRangeSelected(months) },
                            label = { Text("${months}M", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("range_${months}m_chip")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Data Tooltip Box
            if (activePoint != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${activePoint.monthLabel} (${activePoint.yearMonth})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                            Text(
                                text = currencyFormat.format(activePoint.mrr),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Badge(
                                    containerColor = if (activePoint.growthRatePercent >= 0)
                                        Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        text = "${if (activePoint.growthRatePercent >= 0) "+" else ""}${String.format(Locale.US, "%.1f", activePoint.growthRatePercent)}% MoM",
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Active Subs: ${activePoint.activeSubscriptions} • Net: +${currencyFormat.format(activePoint.netNewMrr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Chart Canvas
            if (trends.isNotEmpty()) {
                val maxMrr = (trends.maxOfOrNull { it.mrr } ?: 100000.0) * 1.15
                val minMrr = (trends.minOfOrNull { it.mrr } ?: 0.0) * 0.85

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(trends) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val chartWidth = size.width - 60.dp.toPx()
                                        val startX = 50.dp.toPx()
                                        if (trends.size > 1 && offset.x in startX..(startX + chartWidth)) {
                                            val stepX = chartWidth / (trends.size - 1)
                                            val index = ((offset.x - startX + stepX / 2) / stepX)
                                                .toInt()
                                                .coerceIn(0, trends.size - 1)
                                            selectedPointIndex = index
                                        }
                                    }
                                )
                            }
                            .pointerInput(trends) {
                                detectDragGestures { change, _ ->
                                    val chartWidth = size.width - 60.dp.toPx()
                                    val startX = 50.dp.toPx()
                                    if (trends.size > 1 && change.position.x in startX..(startX + chartWidth)) {
                                        val stepX = chartWidth / (trends.size - 1)
                                        val index = ((change.position.x - startX + stepX / 2) / stepX)
                                            .toInt()
                                            .coerceIn(0, trends.size - 1)
                                        selectedPointIndex = index
                                    }
                                }
                            }
                    ) {
                        val width = size.width
                        val height = size.height

                        val paddingLeft = 50.dp.toPx()
                        val paddingRight = 16.dp.toPx()
                        val paddingTop = 16.dp.toPx()
                        val paddingBottom = 30.dp.toPx()

                        val chartWidth = width - paddingLeft - paddingRight
                        val chartHeight = height - paddingTop - paddingBottom

                        // 1. Draw Horizontal Grid Lines
                        val gridLinesCount = 4
                        for (i in 0..gridLinesCount) {
                            val y = paddingTop + (chartHeight / gridLinesCount) * i
                            drawLine(
                                color = gridColor,
                                start = Offset(paddingLeft, y),
                                end = Offset(width - paddingRight, y),
                                strokeWidth = 1f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        }

                        // Calculate points on canvas
                        val pointOffsets = trends.mapIndexed { index, point ->
                            val x = if (trends.size > 1) {
                                paddingLeft + (chartWidth / (trends.size - 1)) * index
                            } else {
                                paddingLeft + chartWidth / 2
                            }
                            val ratio = ((point.mrr - minMrr) / (maxMrr - minMrr).coerceAtLeast(1.0)).toFloat()
                            val y = paddingTop + chartHeight * (1f - ratio.coerceIn(0f, 1f))
                            Offset(x, y)
                        }

                        // 2. Build Smooth Spline Path
                        if (pointOffsets.size >= 2) {
                            val splinePath = Path()
                            val fillPath = Path()

                            splinePath.moveTo(pointOffsets.first().x, pointOffsets.first().y)
                            fillPath.moveTo(pointOffsets.first().x, paddingTop + chartHeight)
                            fillPath.lineTo(pointOffsets.first().x, pointOffsets.first().y)

                            for (i in 0 until pointOffsets.size - 1) {
                                val current = pointOffsets[i]
                                val next = pointOffsets[i + 1]
                                val controlPoint1 = Offset(current.x + (next.x - current.x) / 2f, current.y)
                                val controlPoint2 = Offset(current.x + (next.x - current.x) / 2f, next.y)

                                splinePath.cubicTo(
                                    controlPoint1.x, controlPoint1.y,
                                    controlPoint2.x, controlPoint2.y,
                                    next.x, next.y
                                )
                                fillPath.cubicTo(
                                    controlPoint1.x, controlPoint1.y,
                                    controlPoint2.x, controlPoint2.y,
                                    next.x, next.y
                                )
                            }

                            fillPath.lineTo(pointOffsets.last().x, paddingTop + chartHeight)
                            fillPath.close()

                            // Draw Gradient Area Fill
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        primaryColor.copy(alpha = 0.35f),
                                        primaryColor.copy(alpha = 0.02f)
                                    ),
                                    startY = paddingTop,
                                    endY = paddingTop + chartHeight
                                )
                            )

                            // Draw Smooth Line
                            drawPath(
                                path = splinePath,
                                color = primaryColor,
                                style = Stroke(width = 3.5.dp.toPx(), miter = 4f)
                            )
                        }

                        // 3. Highlight Selected Point or Crosshair
                        selectedPointIndex?.let { index ->
                            val pt = pointOffsets.getOrNull(index)
                            if (pt != null) {
                                drawLine(
                                    color = primaryColor.copy(alpha = 0.6f),
                                    start = Offset(pt.x, paddingTop),
                                    end = Offset(pt.x, paddingTop + chartHeight),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                                )
                            }
                        }

                        // 4. Draw Data Points (Nodes)
                        pointOffsets.forEachIndexed { index, pt ->
                            val isSelected = index == selectedPointIndex
                            val radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx()

                            // Glow effect for selected node
                            if (isSelected) {
                                drawCircle(
                                    color = primaryColor.copy(alpha = 0.3f),
                                    radius = 12.dp.toPx(),
                                    center = pt
                                )
                            }

                            // Outer stroke
                            drawCircle(
                                color = primaryColor,
                                radius = radius,
                                center = pt
                            )
                            // Inner center
                            drawCircle(
                                color = surfaceColor,
                                radius = radius - 1.5.dp.toPx(),
                                center = pt
                            )
                        }
                    }

                    // Month Labels at the bottom
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(start = 50.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        trends.forEachIndexed { index, trend ->
                            Text(
                                text = trend.monthLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (index == selectedPointIndex) FontWeight.Bold else FontWeight.Normal,
                                color = if (index == selectedPointIndex) primaryColor else onSurfaceColor.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(10.dp))

            // Chart Footer / Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(primaryColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Monthly Recurring Revenue (MRR)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Tap any month for breakdown",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
