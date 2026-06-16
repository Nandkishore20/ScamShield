package com.scamshield.india.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.data.model.*
import com.scamshield.india.ui.components.*
import com.scamshield.india.ui.theme.*
import com.scamshield.india.ui.viewmodel.DashboardViewModel

// ══════════════════════════════════════════════════════════════════
//  DASHBOARD SCREEN
// ══════════════════════════════════════════════════════════════════
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    navController: NavController,
    viewModel    : DashboardViewModel = hiltViewModel()
) {
    val stats       by viewModel.stats.collectAsState()
    val recentCalls by viewModel.recentCalls.collectAsState()
    val isActive    by viewModel.shieldActive.collectAsState()

    Scaffold(
        bottomBar = { ScamShieldBottomBar(navController, "dashboard") }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // ── Header ───────────────────────────────────────────────
            item {
                DashboardHeader(isActive = isActive, onToggle = viewModel::toggleShield)
            }

            // ── Stats Row ────────────────────────────────────────────
            item {
                StatsRow(stats = stats, modifier = Modifier.padding(horizontal = 20.dp))
            }

            // ── Shield Pulse Visual ──────────────────────────────────
            item {
                ShieldPulseCard(
                    isActive = isActive,
                    modifier = Modifier.padding(20.dp)
                )
            }

            // ── Recent Activity ──────────────────────────────────────
            item {
                Text(
                    text = "हाल की गतिविधि  /  Recent Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            if (recentCalls.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon    = Icons.Default.CheckCircle,
                        title   = "सब कुछ साफ़ है",
                        subtitle= "All Clear — No threats detected",
                        modifier= Modifier.padding(20.dp)
                    )
                }
            } else {
                items(recentCalls) { record ->
                    CallRecordRow(
                        record = record,
                        onClick = { navController.navigate("call_detail/${record.id}") },
                        modifier= Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

// ─── Dashboard Header ─────────────────────────────────────────────
@Composable
fun DashboardHeader(isActive: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isActive) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text  = "🛡️ ScamShield",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text  = if (isActive) "सक्रिय — आप सुरक्षित हैं" else "निष्क्रिय",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isActive)
                            MaterialTheme.colorScheme.tertiary
                        else
                            MaterialTheme.colorScheme.error
                    )
                }

                // Shield toggle switch
                Switch(
                    checked       = isActive,
                    onCheckedChange = { onToggle() },
                    colors        = SwitchDefaults.colors(
                        checkedThumbColor   = MaterialTheme.colorScheme.primary,
                        checkedTrackColor   = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    }
}

// ─── Stats Row ───────────────────────────────────────────────────
@Composable
fun StatsRow(stats: DashboardStats, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            value    = stats.scamsBlocked.toString(),
            label    = "Scams\nBlocked",
            labelHi  = "ठगियाँ\nरोकी गईं",
            color    = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            value    = stats.totalCallsScanned.toString(),
            label    = "Calls\nScanned",
            labelHi  = "कॉल\nस्कैन",
            color    = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            value    = "${stats.protectionDays}d",
            label    = "Days\nProtected",
            labelHi  = "दिन\nसुरक्षित",
            color    = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatCard(
    value   : String,
    label   : String,
    labelHi : String,
    color   : Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text  = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text      = label,
                style     = MaterialTheme.typography.labelSmall,
                color     = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text      = labelHi,
                style     = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color     = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

// ─── Shield Pulse Card ────────────────────────────────────────────
@Composable
fun ShieldPulseCard(isActive: Boolean, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue   = 1f,
        targetValue    = if (isActive) 1.08f else 1f,
        animationSpec  = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer pulse ring
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                        )
                )
            }

            // Inner shield icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Shield",
                    tint   = if (isActive) MaterialTheme.colorScheme.primary
                             else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
            }

            // Status text below
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(top = 100.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text  = if (isActive) "सक्रिय निगरानी" else "निगरानी बंद",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text  = if (isActive) "Active Monitoring" else "Shield Off",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ─── Call Record Row ─────────────────────────────────────────────
@Composable
fun CallRecordRow(
    record  : CallRecord,
    onClick : () -> Unit,
    modifier: Modifier = Modifier
) {
    val riskColor = when (record.riskLevel) {
        RiskLevel.SAFE          -> MaterialTheme.colorScheme.tertiary
        RiskLevel.SUSPICIOUS    -> MaterialTheme.colorScheme.secondary
        RiskLevel.LIKELY_SCAM   -> MaterialTheme.colorScheme.primary
        RiskLevel.CONFIRMED_SCAM-> MaterialTheme.colorScheme.error
    }

    Card(
        onClick  = onClick,
        modifier = modifier.fillMaxWidth(),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Risk indicator dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(riskColor)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = record.callerName.ifBlank { record.phoneNumber },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text  = "${record.pattern.label} • ${record.confidenceScore}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action badge
            Surface(
                color  = riskColor.copy(alpha = 0.15f),
                shape  = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text  = record.action.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = riskColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon    : androidx.compose.ui.graphics.vector.ImageVector,
    title   : String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(32.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text  = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                textAlign = TextAlign.Center
            )
            Text(
                text  = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}
