package connect.kotlin.glucoafya.ui.components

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
import connect.kotlin.glucoafya.data.model.GlucoseRecord
import connect.kotlin.glucoafya.data.model.GlucoseStatus
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GlucoseTrendChart(
    records: List<GlucoseRecord>,
    modifier: Modifier = Modifier
) {
    if (records.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No readings yet.\nAdd a reading to see your trend.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                softWrap = true
            )
        }
        return
    }

    val sorted = remember(records) {
        records.sortedBy { it.timestampMs }.takeLast(14)
    }

    val minVal = 50f
    val maxVal = 300f
    val normalLow = 70f
    val normalHigh = 180f
    val sdf = SimpleDateFormat("MM/dd", Locale.getDefault())

    Column(modifier = modifier.fillMaxWidth()) {

        // Y-axis labels + chart canvas
        Row(modifier = Modifier.fillMaxWidth().height(220.dp)) {

            // Y-axis
            Column(
                modifier = Modifier.width(36.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(300, 240, 180, 120, 70, 50).forEach { level ->
                    Text(
                        text = "$level",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
                val w = size.width
                val h = size.height
                val range = maxVal - minVal

                // Normal band (70-180)
                val bandTop = h - ((normalHigh - minVal) / range * h)
                val bandBottom = h - ((normalLow - minVal) / range * h)
                drawRect(
                    color = Color(0x2200C853),
                    topLeft = Offset(0f, bandTop),
                    size = Size(w, bandBottom - bandTop)
                )

                // Grid lines
                listOf(50f, 70f, 100f, 140f, 180f, 250f, 300f).forEach { level ->
                    val y = h - ((level - minVal) / range * h)
                    drawLine(
                        color = Color(0x22888888),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f
                    )
                }

                if (sorted.size < 2) {
                    val r = sorted.first()
                    val x = w / 2f
                    val y = h - ((r.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(x, y))
                    drawCircle(Color(0xFF4DB6AC), radius = 4.dp.toPx(), center = Offset(x, y))
                    return@Canvas
                }

                val stepX = w / (sorted.size - 1).toFloat()

                // Area fill
                val fillPath = Path()
                sorted.forEachIndexed { i, r ->
                    val x = i * stepX
                    val y = h - ((r.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    if (i == 0) fillPath.moveTo(x, y) else fillPath.lineTo(x, y)
                }
                fillPath.lineTo((sorted.size - 1) * stepX, h)
                fillPath.lineTo(0f, h)
                fillPath.close()
                drawPath(fillPath, color = Color(0x334DB6AC))

                // Line
                val linePath = Path()
                sorted.forEachIndexed { i, r ->
                    val x = i * stepX
                    val y = h - ((r.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    if (i == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
                }
                drawPath(
                    linePath,
                    color = Color(0xFF4DB6AC),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Status-colored dots
                sorted.forEachIndexed { i, r ->
                    val x = i * stepX
                    val y = h - ((r.valueMgDl.toFloat().coerceIn(minVal, maxVal) - minVal) / range * h)
                    val dotColor = when (r.status) {
                        GlucoseStatus.LOW      -> Color(0xFF1565C0)
                        GlucoseStatus.NORMAL   -> Color(0xFF2E7D32)
                        GlucoseStatus.ELEVATED -> Color(0xFFE65100)
                        GlucoseStatus.HIGH     -> Color(0xFFB71C1C)
                    }
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(x, y))
                    drawCircle(dotColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
                }
            }
        }

        // X-axis date labels
        if (sorted.size >= 2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val step = maxOf(1, sorted.size / 5)
                sorted.filterIndexed { i, _ -> i % step == 0 || i == sorted.size - 1 }.forEach { r ->
                    Text(
                        text = sdf.format(Date(r.timestampMs)),
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Legend
        Row(
            modifier = Modifier.padding(start = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = Color(0xFF4DB6AC), label = "Glucose")
            LegendDot(color = Color(0x6600C853), label = "Target range 70-180")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(10.dp)) { drawCircle(color) }
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
    }
}
