package com.glucoafya.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glucoafya.data.model.GlucoseRecord
import com.glucoafya.data.model.GlucoseStatus
import com.glucoafya.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GlucoseChartVico(
    records: List<GlucoseRecord>,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No glucose readings yet.\nAdd a reading to see your trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                softWrap = true
            )
        }
        return
    }

    val sorted = remember(records) { records.sortedBy { it.timestamp }.takeLast(14) }
    val minVal = 50f
    val maxVal = 300f
    val normalLow = 70f
    val normalHigh = 180f
    val sdf = SimpleDateFormat("MM/dd", Locale.getDefault())

    Column(modifier = modifier.fillMaxWidth()) {
        // Y-axis labels + chart canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(300, 250, 200, 180, 70, 50).forEach { level ->
                    Text(
                        text = "$level",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                val w = size.width
                val h = size.height
                val range = maxVal - minVal

                // Normal band fill (70–180)
                val bandTop    = h - ((normalHigh - minVal) / range * h)
                val bandBottom = h - ((normalLow  - minVal) / range * h)
                drawRect(
                    color     = ChartNormalBandFill,
                    topLeft   = Offset(0f, bandTop),
                    size      = Size(w, bandBottom - bandTop)
                )

                // Horizontal grid lines
                listOf(50f, 70f, 100f, 140f, 180f, 250f, 300f).forEach { level ->
                    val y = h - ((level - minVal) / range * h)
                    drawLine(
                        color       = ChartGrid,
                        start       = Offset(0f, y),
                        end         = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                if (sorted.size < 2) {
                    // Single point fallback
                    val r = sorted.first()
                    val x = w / 2f
                    val y = h - ((r.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(x, y))
                    drawCircle(ChartLine,  radius = 4.dp.toPx(), center = Offset(x, y))
                    return@Canvas
                }

                val stepX = w / (sorted.size - 1).toFloat()

                // Area fill under the line
                val fillPath = Path()
                sorted.forEachIndexed { i, record ->
                    val x = i * stepX
                    val y = h - ((record.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    if (i == 0) fillPath.moveTo(x, y) else fillPath.lineTo(x, y)
                }
                fillPath.lineTo((sorted.size - 1) * stepX, h)
                fillPath.lineTo(0f, h)
                fillPath.close()
                drawPath(fillPath, color = ChartFill)

                // Line
                val linePath = Path()
                sorted.forEachIndexed { i, record ->
                    val x = i * stepX
                    val y = h - ((record.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    if (i == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                }
                drawPath(
                    linePath,
                    color = ChartLine,
                    style = Stroke(
                        width = 3.dp.toPx(),
                        cap   = StrokeCap.Round,
                        join  = StrokeJoin.Round
                    )
                )

                // Dots colored by status
                sorted.forEachIndexed { i, record ->
                    val x = i * stepX
                    val y = h - ((record.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    val dotColor = when (GlucoseStatus.fromValue(record.valueMgDl)) {
                        GlucoseStatus.LOW       -> GlucoseLow
                        GlucoseStatus.NORMAL    -> GlucoseNormal
                        GlucoseStatus.HIGH      -> GlucoseHigh
                        GlucoseStatus.VERY_HIGH -> GlucoseVeryHigh
                    }
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(x, y))
                    drawCircle(dotColor,    radius = 4.dp.toPx(), center = Offset(x, y))
                }
            }
        }

        // X-axis date labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val step = maxOf(1, sorted.size / 5)
            sorted.filterIndexed { i, _ ->
                i % step == 0 || i == sorted.size - 1
            }.forEach { record ->
                Text(
                    text  = sdf.format(Date(record.timestamp)),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Legend row
        Row(
            modifier = Modifier.padding(start = 44.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(color = ChartLine, label = "Glucose")
            LegendItem(color = ChartNormalBandFill.copy(alpha = 0.8f), label = "Normal range (70–180)")
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment   = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(12.dp)) { drawCircle(color = color) }
        Text(
            text  = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            softWrap = true
        )
    }
}
