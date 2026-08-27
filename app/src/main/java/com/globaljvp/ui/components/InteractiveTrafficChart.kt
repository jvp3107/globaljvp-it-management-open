package com.globaljvp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.data.model.MetricHistoryPoint
import com.globaljvp.ui.theme.AmberWarning
import com.globaljvp.ui.theme.CrimsonDanger
import com.globaljvp.ui.theme.CyanNeon
import com.globaljvp.ui.theme.EmeraldSuccess
import com.globaljvp.ui.theme.SlateMuted
import com.globaljvp.ui.theme.VioletCloud
import kotlin.math.max

@Composable
fun InteractiveNetworkTrafficChart(
    metrics: List<MetricHistoryPoint>,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    val activePoint = if (selectedIndex != null && selectedIndex!! in metrics.indices) {
        metrics[selectedIndex!!]
    } else {
        metrics.lastOrNull()
    }

    val onSurface = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, CyanNeon.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyanNeon))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "NETWORK TRAFFIC THROUGHPUT",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (activePoint != null) {
                        Text(
                            text = "Timestamp: ${activePoint.labelTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }

                if (activePoint != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(CyanNeon))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "IN: %.0f MB/s".format(activePoint.ingressMbps),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanNeon,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(EmeraldSuccess))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OUT: %.0f MB/s".format(activePoint.egressMbps),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                Canvas(
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(metrics) {
                            detectTapGestures(onPress = { offset ->
                                val step = size.width / (metrics.size - 1).coerceAtLeast(1)
                                val index = (offset.x / step).toInt().coerceIn(0, metrics.size - 1)
                                selectedIndex = index
                            })
                        }
                        .pointerInput(metrics) {
                            detectDragGestures(onDrag = { change, _ ->
                                val step = size.width / (metrics.size - 1).coerceAtLeast(1)
                                val index = (change.position.x / step).toInt().coerceIn(0, metrics.size - 1)
                                selectedIndex = index
                            })
                        }
                ) {
                    val width = size.width
                    val height = size.height
                    val paddingBottom = 16f
                    val paddingTop = 12f
                    val chartHeight = height - paddingBottom - paddingTop

                    val maxVal = max(1000f, metrics.maxOfOrNull { max(it.ingressMbps, it.egressMbps) } ?: 1000f) * 1.15f

                    for (i in 0..3) {
                        val y = paddingTop + (chartHeight / 3) * i
                        drawLine(
                            color = onSurface.copy(alpha = 0.1f),
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        )
                    }

                    if (metrics.size < 2) return@Canvas
                    val stepX = width / (metrics.size - 1)

                    val ingressPath = Path()
                    val ingressAreaPath = Path()
                    val egressPath = Path()
                    val egressAreaPath = Path()

                    metrics.forEachIndexed { i, pt ->
                        val x = i * stepX
                        val yIn = paddingTop + chartHeight * (1f - (pt.ingressMbps / maxVal).coerceIn(0f, 1f))
                        val yOut = paddingTop + chartHeight * (1f - (pt.egressMbps / maxVal).coerceIn(0f, 1f))

                        if (i == 0) {
                            ingressPath.moveTo(x, yIn)
                            ingressAreaPath.moveTo(x, height - paddingBottom)
                            ingressAreaPath.lineTo(x, yIn)
                            egressPath.moveTo(x, yOut)
                            egressAreaPath.moveTo(x, height - paddingBottom)
                            egressAreaPath.lineTo(x, yOut)
                        } else {
                            val prevX = (i - 1) * stepX
                            val prevPt = metrics[i - 1]
                            val prevYIn = paddingTop + chartHeight * (1f - (prevPt.ingressMbps / maxVal).coerceIn(0f, 1f))
                            val prevYOut = paddingTop + chartHeight * (1f - (prevPt.egressMbps / maxVal).coerceIn(0f, 1f))
                            val cX1 = prevX + (x - prevX) / 2f
                            ingressPath.cubicTo(cX1, prevYIn, cX1, yIn, x, yIn)
                            ingressAreaPath.cubicTo(cX1, prevYIn, cX1, yIn, x, yIn)
                            egressPath.cubicTo(cX1, prevYOut, cX1, yOut, x, yOut)
                            egressAreaPath.cubicTo(cX1, prevYOut, cX1, yOut, x, yOut)
                        }
                    }

                    ingressAreaPath.lineTo(width, height - paddingBottom)
                    ingressAreaPath.close()
                    egressAreaPath.lineTo(width, height - paddingBottom)
                    egressAreaPath.close()

                    drawPath(path = ingressAreaPath, brush = Brush.verticalGradient(colors = listOf(CyanNeon.copy(alpha = 0.4f), surfaceColor), startY = paddingTop, endY = height - paddingBottom))
                    drawPath(path = egressAreaPath, brush = Brush.verticalGradient(colors = listOf(EmeraldSuccess.copy(alpha = 0.35f), surfaceColor), startY = paddingTop, endY = height - paddingBottom))
                    drawPath(path = egressPath, color = EmeraldSuccess, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
                    drawPath(path = ingressPath, color = CyanNeon, style = Stroke(width = 2.5f, cap = StrokeCap.Round))

                    if (selectedIndex != null && selectedIndex!! in metrics.indices) {
                        val idx = selectedIndex!!
                        val cursorX = idx * stepX
                        val pt = metrics[idx]
                        val cursorYIn = paddingTop + chartHeight * (1f - (pt.ingressMbps / maxVal).coerceIn(0f, 1f))
                        val cursorYOut = paddingTop + chartHeight * (1f - (pt.egressMbps / maxVal).coerceIn(0f, 1f))

                        drawLine(color = onSurface.copy(alpha = 0.7f), start = Offset(cursorX, paddingTop), end = Offset(cursorX, height - paddingBottom), strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                        drawCircle(color = CyanNeon, radius = 5f, center = Offset(cursorX, cursorYIn))
                        drawCircle(color = surfaceColor, radius = 2.5f, center = Offset(cursorX, cursorYIn))
                        drawCircle(color = EmeraldSuccess, radius = 5f, center = Offset(cursorX, cursorYOut))
                        drawCircle(color = surfaceColor, radius = 2.5f, center = Offset(cursorX, cursorYOut))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = metrics.firstOrNull()?.labelTime ?: "", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontSize = 10.sp)
                Text(text = "Live 30s Window", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontSize = 10.sp)
                Text(text = metrics.lastOrNull()?.labelTime ?: "Now", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun InteractiveLatencyChart(
    metrics: List<MetricHistoryPoint>,
    slaThresholdMs: Float = 250f,
    modifier: Modifier = Modifier
) {
    if (metrics.isEmpty()) return
    val currentPoint = metrics.lastOrNull()

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, VioletCloud.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(VioletCloud))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "LATENCY PROFILE", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                    }
                }
                if (currentPoint != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "p99: %.0f ms".format(currentPoint.latencyP99Ms), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = if (currentPoint.latencyP99Ms > slaThresholdMs) CrimsonDanger else AmberWarning)
                        Text(text = "p50: %.0f ms".format(currentPoint.latencyP50Ms), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = VioletCloud)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    val maxVal = 400f
                    val slaY = height * (1f - (slaThresholdMs / maxVal).coerceIn(0f, 1f))
                    drawLine(color = CrimsonDanger.copy(alpha = 0.6f), start = Offset(0f, slaY), end = Offset(width, slaY), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    if (metrics.size < 2) return@Canvas
                    val stepX = width / (metrics.size - 1)
                    val p99Path = Path()
                    val p50Path = Path()
                    metrics.forEachIndexed { i, pt ->
                        val x = i * stepX
                        val yP99 = height * (1f - (pt.latencyP99Ms / maxVal).coerceIn(0f, 1f))
                        val yP50 = height * (1f - (pt.latencyP50Ms / maxVal).coerceIn(0f, 1f))
                        if (i == 0) { p99Path.moveTo(x, yP99); p50Path.moveTo(x, yP50) }
                        else {
                            val prevX = (i - 1) * stepX
                            val cX = prevX + (x - prevX) / 2f
                            p99Path.cubicTo(cX, height * (1f - (metrics[i - 1].latencyP99Ms / maxVal).coerceIn(0f, 1f)), cX, yP99, x, yP99)
                            p50Path.cubicTo(cX, height * (1f - (metrics[i - 1].latencyP50Ms / maxVal).coerceIn(0f, 1f)), cX, yP50, x, yP50)
                        }
                    }
                    drawPath(path = p99Path, color = AmberWarning, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
                    drawPath(path = p50Path, color = VioletCloud, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

@Composable
fun HttpStatusDistributionCard(
    point: MetricHistoryPoint?,
    modifier: Modifier = Modifier
) {
    if (point == null) return
    val total = (point.reqCount2xx + point.reqCount4xx + point.reqCount5xx).coerceAtLeast(1)
    val pct2xx = (point.reqCount2xx.toFloat() / total) * 100f
    val pct4xx = (point.reqCount4xx.toFloat() / total) * 100f
    val pct5xx = (point.reqCount5xx.toFloat() / total) * 100f

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(text = "HTTP RESPONSE CODES", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                Text(text = "Total: %,d req/s".format(total), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.fillMaxHeight().weight(pct2xx.coerceAtLeast(0.1f)).background(EmeraldSuccess))
                    if (pct4xx > 0.1f) Box(modifier = Modifier.fillMaxHeight().weight(pct4xx).background(AmberWarning))
                    if (pct5xx > 0.1f) Box(modifier = Modifier.fillMaxHeight().weight(pct5xx).background(CrimsonDanger))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("2xx OK: %.1f%%".format(pct2xx), style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                Text("4xx: %.1f%%".format(pct4xx), style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                Text("5xx: %.1f%%".format(pct5xx), style = MaterialTheme.typography.labelSmall, color = CrimsonDanger)
            }
        }
    }
}
