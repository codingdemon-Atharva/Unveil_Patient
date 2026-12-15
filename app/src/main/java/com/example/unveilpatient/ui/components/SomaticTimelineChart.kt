package com.example.unveilpatient.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.unveil.core.theme.SanctuaryCard
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryPillBadge

/**
 * Pure Compose Canvas trajectory chart contrasting emotional stress vs physical symptom intensity
 * chronologically over patient-approved entries.
 */
@Composable
fun SomaticTimelineChartCard(
    approvedEntries: List<JournalEntryEntity>,
    modifier: Modifier = Modifier
) {
    val chronological = approvedEntries.sortedBy { it.entryDate }.takeLast(14)
    val emotionalSeries = chronological
        .filter { it.category.equals("Emotional", true) || !it.mood.isNullOrBlank() }
        .map { (it.intensity ?: 5).coerceIn(0, 10) }
    val physicalSeries = chronological
        .filter { it.category.equals("Physical", true) || it.category.equals("Sleep", true) }
        .map { (it.intensity ?: 5).coerceIn(0, 10) }

    SanctuaryCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Timeline,
                    contentDescription = null,
                    tint = SanctuaryColors.SirenForestGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        "Somatic & Emotional Trajectory",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                    Text(
                        "Visualizing overlap over approved entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
            }
            SanctuaryPillBadge(
                text = "${chronological.size} pts",
                containerColor = SanctuaryColors.MintWash,
                contentColor = SanctuaryColors.SirenForestGreen
            )
        }

        Spacer(Modifier.height(14.dp))

        if (emotionalSeries.size < 2 && physicalSeries.size < 2) {
            Text(
                "Approve at least 2 chronological entries to plot emotional vs physical trajectory.",
                style = MaterialTheme.typography.bodyMedium,
                color = SanctuaryColors.MochaMuted
            )
        } else {
            val gridColor = SanctuaryColors.ParchmentBorder
            val emotionalColor = SanctuaryColors.CaramelWarmth
            val physicalColor = SanctuaryColors.SirenForestGreen

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                val w = size.width
                val h = size.height
                val padY = 12f
                val plotH = h - 2 * padY

                // Subtle horizontal reference grid (0, 5, 10)
                for (step in listOf(0f, 0.5f, 1f)) {
                    val y = padY + step * plotH
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 2f
                    )
                }

                fun plotLine(values: List<Int>, lineColor: androidx.compose.ui.graphics.Color) {
                    if (values.size < 2) return
                    val path = Path()
                    val stepX = w / (values.size - 1).coerceAtLeast(1)
                    values.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val norm = 1f - (v / 10f)
                        val y = padY + norm * plotH
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = lineColor, radius = 6f, center = Offset(x, y))
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }

                plotLine(physicalSeries, physicalColor)
                plotLine(emotionalSeries, emotionalColor)
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    "● Physical & Sleep Intensity",
                    color = SanctuaryColors.SirenForestGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "● Emotional Load",
                    color = SanctuaryColors.CaramelWarmth,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
