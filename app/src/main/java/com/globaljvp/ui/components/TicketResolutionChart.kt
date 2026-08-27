package com.globaljvp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.globaljvp.data.model.Ticket
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun TicketResolutionChart(tickets: List<Ticket>, modifier: Modifier = Modifier) {
    val dailyData = remember(tickets) {
        val resolvedTickets = tickets.filter { 
            it.status.equals("Resolved", ignoreCase = true) || it.status.equals("Closed", ignoreCase = true) 
        }
        
        // Group by day for the last 30 days
        val today = LocalDate.now()
        val thirtyDaysAgo = today.minusDays(30)
        
        val data = mutableMapOf<Int, Int>()
        for (i in 0..30) {
            data[i] = 0
        }
        
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        
        resolvedTickets.forEach { ticket ->
            try {
                val dateStr = ticket.date.take(10)
                val resolveDate = LocalDate.parse(dateStr, formatter)
                if (!resolveDate.isBefore(thirtyDaysAgo) && !resolveDate.isAfter(today)) {
                    val daysSinceStart = ChronoUnit.DAYS.between(thirtyDaysAgo, resolveDate).toInt()
                    data[daysSinceStart] = (data[daysSinceStart] ?: 0) + 1
                }
            } catch (e: Exception) {
                // ignore parse error
            }
        }
        data
    }
    
    val maxTickets = remember(dailyData) { (dailyData.values.maxOrNull() ?: 1).coerceAtLeast(5) }
    val lineColor = MaterialTheme.colorScheme.primary
    val areaColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resolution Time Trends",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Past 30 Days",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Canvas(modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                val width = size.width
                val height = size.height
                
                val xStep = width / 30f
                val yStep = height / maxTickets.toFloat()
                
                // Draw grid lines
                for (i in 0..maxTickets) {
                    val y = height - (i * yStep)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.2f),
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val path = Path()
                val areaPath = Path()
                
                var startSet = false
                
                for (i in 0..30) {
                    val x = i * xStep
                    val count = dailyData[i] ?: 0
                    val y = height - (count * yStep)
                    
                    if (!startSet) {
                        path.moveTo(x, y)
                        areaPath.moveTo(x, height)
                        areaPath.lineTo(x, y)
                        startSet = true
                    } else {
                        path.lineTo(x, y)
                        areaPath.lineTo(x, y)
                    }
                    
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
                
                areaPath.lineTo(width, height)
                areaPath.close()
                
                drawPath(
                    path = areaPath,
                    color = areaColor
                )
                
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "30d ago",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
