package com.glucoafya.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.glucoafya.data.model.GlucoseContext
import com.glucoafya.data.model.GlucoseRecord
import com.glucoafya.data.model.GlucoseStatus
import java.text.SimpleDateFormat
import java.util.*

private val timeSdf = SimpleDateFormat("HH:mm", Locale.getDefault())

/**
 * A single row card displaying one [GlucoseRecord].
 *
 * Layout:
 *   [Value + Context] ---- [Status chip] ---- [Time]
 *
 * Cards use wrapContentHeight so text is never clipped, with a minimum of 16.dp
 * internal padding on all sides.
 */
@Composable
fun GlucoseReadingRow(
    record: GlucoseRecord,
    modifier: Modifier = Modifier
) {
    val status = GlucoseStatus.fromValue(record.valueMgDl)

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: glucose value and context label
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${record.valueMgDl} mg/dL",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = record.context.displayName(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Middle: status chip
            StatusChip(
                status = status,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            // Right: time of reading
            Text(
                text = timeSdf.format(Date(record.timestamp)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusChip(
    status: GlucoseStatus,
    modifier: Modifier = Modifier
) {
    val (backgroundColor, textColor, label) = when (status) {
        GlucoseStatus.LOW -> Triple(
            Color(0xFFBBDEFB),   // blue-100 matte
            Color(0xFF0D47A1),   // blue-900
            "Low"
        )
        GlucoseStatus.NORMAL -> Triple(
            Color(0xFFC8E6C9),   // green-100 matte
            Color(0xFF1B5E20),   // green-900
            "Normal"
        )
        GlucoseStatus.HIGH -> Triple(
            Color(0xFFFFE0B2),   // orange-100 matte
            Color(0xFFBF360C),   // deep-orange-900
            "High"
        )
        GlucoseStatus.VERY_HIGH -> Triple(
            Color(0xFFFFCDD2),   // red-100 matte
            Color(0xFFB71C1C),   // red-900
            "Very High"
        )
    }

    Surface(
        modifier = modifier.wrapContentSize(),
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Human-readable display name for each [GlucoseContext]. */
private fun GlucoseContext.displayName(): String = when (this) {
    GlucoseContext.FASTING -> "Fasting"
    GlucoseContext.BEFORE_MEAL -> "Before meal"
    GlucoseContext.AFTER_MEAL -> "After meal"
    GlucoseContext.BEDTIME -> "Bedtime"
    GlucoseContext.RANDOM -> "Random"
}
