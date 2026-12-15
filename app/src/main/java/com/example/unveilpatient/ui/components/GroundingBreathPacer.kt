package com.example.unveilpatient.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.unveil.core.theme.SanctuaryCard
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryOutlinedButton
import com.unveil.core.theme.SanctuaryPillBadge
import com.unveil.core.theme.SanctuaryPrimaryButton
import kotlinx.coroutines.delay

/**
 * Offline trauma-informed 4-7-8 grounding breath pacer (0% network dependency).
 * Calms autonomic arousal before writing sensitive trauma notes or entering a clinic consultation.
 */
@Composable
fun GroundingBreathPacerCard(
    modifier: Modifier = Modifier
) {
    var isRunning by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRunning) {
        if (!isRunning) {
            elapsedSec = 0
            return@LaunchedEffect
        }
        while (isRunning) {
            delay(1_000L)
            elapsedSec = (elapsedSec + 1) % 19
        }
    }

    val (phaseLabel, phaseRemaining, targetScale) = when {
        !isRunning -> Triple("Ready when you are", 0, 0.78f)
        elapsedSec < 4 -> Triple("Inhale slowly", 4 - elapsedSec, 1.0f)
        elapsedSec < 11 -> Triple("Hold gently", 11 - elapsedSec, 1.0f)
        else -> Triple("Exhale softly", 19 - elapsedSec, 0.72f)
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 900),
        label = "breath_scale"
    )

    SanctuaryCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SanctuaryColors.OatMilkWhite
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "4-7-8 Grounding Breath",
                    style = MaterialTheme.typography.titleMedium,
                    color = SanctuaryColors.EspressoInk
                )
                Text(
                    "Private pre-visit regulation on device",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MochaMuted
                )
            }
            SanctuaryPillBadge(
                text = "Offline Calm",
                containerColor = SanctuaryColors.MintWash,
                contentColor = SanctuaryColors.SirenForestGreen,
                icon = Icons.Default.SelfImprovement
            )
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .scale(animatedScale)
                    .background(SanctuaryColors.MintWash, CircleShape)
                    .border(2.dp, SanctuaryColors.MatchaSage.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isRunning) "${phaseRemaining}s" else "4·7·8",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = SanctuaryColors.SirenForestGreen
                    )
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = SanctuaryColors.EspressoInk,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (isRunning) {
            SanctuaryOutlinedButton(
                text = "Pause Breathing Exercise",
                onClick = { isRunning = false },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            SanctuaryPrimaryButton(
                text = "Start 4-7-8 Grounding",
                onClick = { isRunning = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
