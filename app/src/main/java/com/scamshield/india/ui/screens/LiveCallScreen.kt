package com.scamshield.india.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.scamshield.india.data.model.*
import com.scamshield.india.ui.theme.*

// ══════════════════════════════════════════════════════════════════
//  LIVE CALL MONITORING SCREEN
//  Shown as an overlay/activity during an active suspicious call
// ══════════════════════════════════════════════════════════════════

@Composable
fun LiveCallScreen(
    callState : CallState,
    onSafe    : () -> Unit,
    onLockNow : () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue  = 0.3f,
        targetValue   = 1.0f,
        animationSpec = infiniteRepeatable(
            animation  = tween(800, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val bgColor = when (callState.riskLevel) {
        RiskLevel.CONFIRMED_SCAM -> MaterialTheme.colorScheme.errorContainer
        RiskLevel.LIKELY_SCAM   -> MaterialTheme.colorScheme.primaryContainer
        RiskLevel.SUSPICIOUS    -> MaterialTheme.colorScheme.secondaryContainer
        RiskLevel.SAFE          -> MaterialTheme.colorScheme.tertiaryContainer
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor.copy(alpha = 0.95f))
    ) {
        LazyColumn(
            modifier            = Modifier.fillMaxSize(),
            contentPadding      = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Header ────────────────────────────────────────────────
            item {
                Column(
                    modifier            = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(24.dp))
                    // Pulsing shield
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(
                                when (callState.riskLevel) {
                                    RiskLevel.CONFIRMED_SCAM,
                                    RiskLevel.LIKELY_SCAM -> MaterialTheme.colorScheme.error.copy(alpha = pulseAlpha * 0.2f)
                                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (callState.riskLevel) {
                                RiskLevel.CONFIRMED_SCAM -> Icons.Default.GppBad
                                RiskLevel.LIKELY_SCAM   -> Icons.Default.Warning
                                RiskLevel.SUSPICIOUS    -> Icons.Default.Shield
                                RiskLevel.SAFE          -> Icons.Default.VerifiedUser
                            },
                            contentDescription = null,
                            tint = when (callState.riskLevel) {
                                RiskLevel.CONFIRMED_SCAM,
                                RiskLevel.LIKELY_SCAM -> MaterialTheme.colorScheme.error
                                RiskLevel.SUSPICIOUS  -> MaterialTheme.colorScheme.secondary
                                RiskLevel.SAFE        -> MaterialTheme.colorScheme.tertiary
                            },
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = when (callState.riskLevel) {
                            RiskLevel.CONFIRMED_SCAM -> "🚨 ठगी की पुष्टि! / SCAM CONFIRMED!"
                            RiskLevel.LIKELY_SCAM   -> "⚠️ ठगी संभव / LIKELY SCAM"
                            RiskLevel.SUSPICIOUS    -> "👁️ निगरानी जारी / Monitoring..."
                            RiskLevel.SAFE          -> "✅ सुरक्षित लगता है / Looks Safe"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text  = callState.phoneNumber,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // ── Risk Score Gauge ──────────────────────────────────────
            item {
                RiskScoreGauge(score = callState.confidenceScore, riskLevel = callState.riskLevel)
            }

            // ── Layer Status ──────────────────────────────────────────
            item {
                LayerStatusCard(callState = callState)
            }

            // ── Live Transcript ───────────────────────────────────────
            if (callState.transcriptBuffer.isNotBlank()) {
                item {
                    LiveTranscriptCard(transcript = callState.transcriptBuffer)
                }
            }

            // ── Keyword Hits ──────────────────────────────────────────
            if (callState.keywordHits.isNotEmpty()) {
                item {
                    KeywordHitsLive(hits = callState.keywordHits)
                }
            }

            // ── Action Buttons ────────────────────────────────────────
            item {
                ActionButtons(
                    riskLevel = callState.riskLevel,
                    onSafe    = onSafe,
                    onLockNow = onLockNow
                )
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
fun RiskScoreGauge(score: Int, riskLevel: RiskLevel) {
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(600),
        label = "score_anim"
    )

    val trackColor = when (riskLevel) {
        RiskLevel.CONFIRMED_SCAM -> MaterialTheme.colorScheme.error
        RiskLevel.LIKELY_SCAM   -> MaterialTheme.colorScheme.primary
        RiskLevel.SUSPICIOUS    -> MaterialTheme.colorScheme.secondary
        RiskLevel.SAFE          -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("जोखिम स्कोर", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Risk Score", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text  = "$animatedScore",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = trackColor
                )
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedScore / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape),
                color      = trackColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            // Threshold markers row
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(0.60f))
                Text("⚠️60", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.weight(0.20f))
                Text("🔒80", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.weight(0.20f))
            }
        }
    }
}

@Composable
fun LayerStatusCard(callState: CallState) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("सुरक्षा परतें / Defense Layers",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            LayerRow(
                num   = "1",
                label = "कीवर्ड स्पॉटर / Keyword Spotter",
                sub   = "On-device • <300ms • ${callState.keywordHits.size} hits",
                active = true,
                color  = MaterialTheme.colorScheme.tertiary
            )
            Spacer(Modifier.height(8.dp))
            LayerRow(
                num   = "2",
                label = "Bhashini STT + AI",
                sub   = "Cloud • 5-15s • ${if (callState.transcriptBuffer.length > 10) "Active" else "Listening..."}",
                active = callState.transcriptBuffer.isNotBlank(),
                color  = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            LayerRow(
                num   = "3",
                label = "संचित स्कोर / Cumulative Score",
                sub   = "Continuous • ${callState.confidenceScore}/100",
                active = callState.confidenceScore > 0,
                color  = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun LayerRow(num: String, label: String, sub: String, active: Boolean, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(if (active) color.copy(0.2f) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(num, style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (active) color else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(sub, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            if (active) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            null, tint = if (active) color else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun LiveTranscriptCard(transcript: String) {
    val listState = rememberLazyListState()

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier.size(8.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
                Text("LIVE ट्रांसक्रिप्ट / LIVE Transcript",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp),
                color    = MaterialTheme.colorScheme.surfaceVariant,
                shape    = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text     = transcript,
                    style    = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                    lineHeight = 20.sp
                )
            }
        }
    }
}

@Composable
fun KeywordHitsLive(hits: List<KeywordHit>) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("🚨 पकड़े गए शब्द / Detected Keywords (${hits.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(10.dp))
            hits.forEach { hit ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Warning, null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp))
                    Text(
                        "\"${hit.keyword}\"",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(hit.category, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ActionButtons(riskLevel: RiskLevel, onSafe: () -> Unit, onLockNow: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Lock now (only show for high risk)
        if (riskLevel == RiskLevel.LIKELY_SCAM || riskLevel == RiskLevel.CONFIRMED_SCAM) {
            Button(
                onClick  = onLockNow,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape    = RoundedCornerShape(16.dp),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Lock, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("कॉल काटें और लॉक करें  /  End Call & Lock Now",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
            }
        }

        // Safe override
        OutlinedButton(
            onClick  = onSafe,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape    = RoundedCornerShape(16.dp),
            colors   = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.tertiary
            ),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary)
        ) {
            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("यह सुरक्षित है  /  This Call is Safe — Continue",
                style = MaterialTheme.typography.titleSmall)
        }
    }
}
