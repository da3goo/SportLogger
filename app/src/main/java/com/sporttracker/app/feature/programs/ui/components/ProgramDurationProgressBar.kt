package com.sporttracker.app.feature.programs.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sporttracker.app.feature.programs.domain.model.Program
import com.sporttracker.app.feature.programs.domain.model.ProgramDurationUnit
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ProgramDurationProgress(
    val label: String,
    val progress: Float,
    val isCompleted: Boolean,
)

fun calculateProgramDurationProgress(
    program: Program,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): ProgramDurationProgress? {
    if (program.durationUnit == ProgramDurationUnit.UNSPECIFIED || program.durationValue <= 0) {
        return null
    }

    val startMillis = program.startedAtMillis ?: program.createdAtMillis
    val referenceMillis = if (program.isArchived && program.archivedAtMillis != null) {
        program.archivedAtMillis
    } else {
        nowMillis
    }

    val startDate = Instant.ofEpochMilli(startMillis).atZone(zoneId).toLocalDate()
    val refDate = Instant.ofEpochMilli(referenceMillis).atZone(zoneId).toLocalDate()
    val elapsedDays = ChronoUnit.DAYS.between(startDate, refDate).coerceAtLeast(0L).toInt()

    return when (program.durationUnit) {
        ProgramDurationUnit.DAYS -> {
            val total = program.durationValue
            val currentDay = (elapsedDays + 1).coerceIn(1, total)
            val isCompleted = (elapsedDays + 1) >= total
            ProgramDurationProgress(
                label = "День $currentDay из $total",
                progress = ((elapsedDays + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f),
                isCompleted = isCompleted,
            )
        }

        ProgramDurationUnit.WEEKS -> {
            val totalWeeks = program.durationValue
            val totalDays = totalWeeks * 7
            val currentWeek = ((elapsedDays / 7) + 1).coerceIn(1, totalWeeks)
            val isCompleted = (elapsedDays + 1) >= totalDays
            ProgramDurationProgress(
                label = "Неделя $currentWeek из $totalWeeks",
                progress = ((elapsedDays + 1).toFloat() / totalDays.toFloat()).coerceIn(0f, 1f),
                isCompleted = isCompleted,
            )
        }

        ProgramDurationUnit.UNSPECIFIED -> null
    }
}

@Composable
fun ProgramDurationProgressBar(
    program: Program,
    modifier: Modifier = Modifier,
) {
    val durationProgress = remember(
        program.id,
        program.durationValue,
        program.durationUnit,
        program.startedAtMillis,
        program.createdAtMillis,
        program.isArchived,
        program.archivedAtMillis,
    ) {
        calculateProgramDurationProgress(program)
    } ?: return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = durationProgress.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${(durationProgress.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        LinearProgressIndicator(
            progress = { durationProgress.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}
