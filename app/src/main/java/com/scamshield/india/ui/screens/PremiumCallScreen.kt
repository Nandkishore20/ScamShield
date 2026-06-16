package com.scamshield.india.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.scamshield.india.data.model.*
import com.scamshield.india.ui.theme.*
import kotlinx.coroutines.launch

/**
 * NASA-Grade NASA Premium Call Interface
 * Integrated Real-time Reasoning & Contact Awareness
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumCallScreen(
    callState: CallState,
    onAnswer: () -> Unit,
    onHangup: () -> Unit,
    onSafe: () -> Unit,
    onMute: (Boolean) -> Unit = {},
    onSpeaker: (Boolean) -> Unit = {}
) {
    val score = callState.confidenceScore
    val isDanger = score >= 60

    val animatedScore by animateIntAsState(targetValue = score, animationSpec = tween(600), label = "score")

    val bgGradient = if (isDanger) {
        Brush.verticalGradient(listOf(Color(0xFF450000), Color(0xFF1A0000)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF001A33), Color(0xFF000810)))
    }

    Box(modifier = Modifier.fillMaxSize().background(bgGradient)) {

        // ── Header ───────────────────────────────────────────────────
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(100.dp),
                shape = CircleShape,
                color = Color.White.copy(0.1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, modifier = Modifier.size(50.dp), tint = Color.White)
                }
            }
            Spacer(Modifier.height(20.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDanger) {
                    Icon(Icons.Default.Warning, null, tint = Color(0xFFFF4D4D), modifier = Modifier.size(16.dp).padding(end = 4.dp))
                } else {
                    Icon(Icons.Default.VerifiedUser, null, tint = Color(0xFF007AFF), modifier = Modifier.size(16.dp).padding(end = 4.dp))
                }
                Text(
                    text = if (isDanger) "POTENTIAL FRAUD DETECTED" else "SCAMSHIELD SECURE LINE",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isDanger) Color(0xFFFF4D4D) else Color(0xFF007AFF),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            
            Text(
                text = callState.callerName.ifBlank { callState.phoneNumber },
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            if (callState.callerName.isNotBlank()) {
                Text(
                    text = callState.phoneNumber,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(0.7f)
                )
            }
            
            Text(
                text = if (callState.isActive) "ONGOING ANALYSIS..." else "INCOMING CALL",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(0.5f)
            )
        }

        // ── AI Intelligence Core ─────────────────────────────────────
        Column(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { animatedScore / 100f },
                    modifier = Modifier.size(180.dp),
                    color = if (isDanger) Color.Red else Color(0xFF34C759),
                    strokeWidth = 8.dp,
                    trackColor = Color.White.copy(0.05f),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$animatedScore", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black, color = Color.White)
                    Text("RISK LEVEL", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.6f))
                }
            }

            Spacer(Modifier.height(40.dp))

            // ── Real-time Reasoning & Transcription ──────────────────
            Surface(
                color = Color.Black.copy(0.5f),
                shape = RoundedCornerShape(28.dp),
                border = BorderStroke(1.dp, Color.White.copy(0.1f))
            ) {
                Column(modifier = Modifier.padding(20.dp).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "LIVE ANALYSIS LOG",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFEBC351),
                            fontWeight = FontWeight.Bold
                        )
                        if (callState.isActive) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(6.dp).background(Color.Red, CircleShape))
                                Spacer(Modifier.width(6.dp))
                                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = Color.Red)
                            }
                        }
                    }
                    
                    Spacer(Modifier.height(12.dp))

                    // Keyword Hits
                    if (callState.keywordHits.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            callState.keywordHits.takeLast(4).forEach { hit ->
                                Surface(
                                    color = Color(0xFFFF3B30).copy(0.15f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFF3B30).copy(0.3f))
                                ) {
                                    Text(
                                        text = hit.keyword,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFF3B30),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Transcription Feed
                    Box(modifier = Modifier.heightIn(max = 120.dp)) {
                        Column {
                            if (callState.localTranscript.isNotEmpty()) {
                                Text(
                                    text = "LOCAL AI: ${callState.localTranscript}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF34C759),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                            }

                            if (callState.transcriptBuffer.isEmpty() && callState.localTranscript.isEmpty()) {
                                Text(
                                    text = "Listening for suspicious patterns...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(0.4f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = callState.transcriptBuffer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(0.8f),
                                    lineHeight = 18.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            
            // Local Model Indicator
            if (callState.activeLocalModel.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = Color.White.copy(0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(Color(0xFF34C759), CircleShape))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "LAYER 1: ${callState.activeLocalModel.replace(".onnx", "").uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(0.6f)
                        )
                    }
                }
            }
        }

        // ── Control Hub ──────────────────────────────────────────────
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
                .fillMaxWidth()
        ) {
            if (!callState.isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 50.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ControlButton(Icons.Default.CallEnd, "Decline", Color(0xFFFF3B30), onHangup)
                    ControlButton(Icons.Default.Call, "Accept", Color(0xFF34C759), onAnswer)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SmallControl(
                            icon = if (callState.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                            label = if (callState.isMuted) "Unmute" else "Mute",
                            active = callState.isMuted,
                            onClick = { onMute(!callState.isMuted) }
                        )
                        SmallControl(
                            icon = Icons.Default.VerifiedUser,
                            label = "Mark Safe",
                            active = callState.isSafe,
                            onClick = onSafe
                        )
                        SmallControl(
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            label = "Speaker",
                            active = callState.isSpeakerOn,
                            onClick = { onSpeaker(!callState.isSpeakerOn) }
                        )
                    }
                    Spacer(Modifier.height(50.dp))
                    FloatingActionButton(
                        onClick = onHangup,
                        containerColor = Color(0xFFFF3B30),
                        contentColor = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Icon(Icons.Default.CallEnd, null, modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ControlButton(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FloatingActionButton(
            onClick = onClick,
            containerColor = color,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.size(76.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(0.7f))
    }
}

@Composable
fun SmallControl(icon: ImageVector, label: String, active: Boolean = false, onClick: () -> Unit = {}) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(60.dp)
                .background(
                    if (active) Color.White.copy(0.3f) else Color.White.copy(0.12f),
                    CircleShape
                )
        ) {
            Icon(
                icon,
                null,
                tint = if (active) Color(0xFF007AFF) else Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(0.5f))
    }
}
