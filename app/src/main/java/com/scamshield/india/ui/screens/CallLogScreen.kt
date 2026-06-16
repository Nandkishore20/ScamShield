package com.scamshield.india.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.data.model.*
import com.scamshield.india.ui.components.ScamShieldBottomBar
import com.scamshield.india.ui.theme.*
import com.scamshield.india.ui.util.placeCall
import com.scamshield.india.ui.viewmodel.CallLogViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallLogScreen(
    navController: NavController,
    viewModel    : CallLogViewModel = hiltViewModel()
) {
    val records   by viewModel.allRecords.collectAsState()
    val filter    by viewModel.activeFilter.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("कॉल इतिहास", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Call History", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = { ScamShieldBottomBar(navController, "call_log") }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // Filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CallLogFilter.values().toList()) { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick  = { viewModel.setFilter(f) },
                        label    = { Text(f.labelBilingual, style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = if (filter == f) {{
                            Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp))
                        }} else null
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val filtered = when (filter) {
                CallLogFilter.ALL       -> records
                CallLogFilter.THREATS   -> records.filter { it.riskLevel != RiskLevel.SAFE }
                CallLogFilter.BLOCKED   -> records.filter { it.action == CallAction.LOCKED }
                CallLogFilter.SAFE      -> records.filter { it.riskLevel == RiskLevel.SAFE }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(12.dp))
                        Text("कोई रिकॉर्ड नहीं / No records", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { record ->
                        CallLogCard(
                            record  = record,
                            onClick = { navController.navigate("call_detail/${record.id}") }
                        )
                    }
                }
            }
        }
    }
}

enum class CallLogFilter(val labelBilingual: String) {
    ALL("सभी / All"),
    THREATS("खतरे / Threats"),
    BLOCKED("ब्लॉक / Blocked"),
    SAFE("सुरक्षित / Safe")
}

@Composable
fun CallLogCard(record: CallRecord, onClick: () -> Unit) {
    val context = LocalContext.current
    val (bgColor, textColor, iconColor) = riskColors(record.riskLevel)
    val fmt = SimpleDateFormat("d MMM, h:mm a", Locale("hi", "IN"))

    Card(
        onClick  = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border   = if (record.riskLevel != RiskLevel.SAFE)
            BorderStroke(1.dp, iconColor.copy(alpha = 0.3f)) else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Risk badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (record.riskLevel) {
                        RiskLevel.CONFIRMED_SCAM -> Icons.Default.GppBad
                        RiskLevel.LIKELY_SCAM    -> Icons.Default.Warning
                        RiskLevel.SUSPICIOUS     -> Icons.Default.Help
                        RiskLevel.SAFE           -> Icons.Default.CheckCircle
                    },
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = record.callerName.ifBlank { record.phoneNumber },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.callerName.isNotBlank()) {
                    Text(
                        text  = record.phoneNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Text(
                        text  = fmt.format(Date(record.startTime)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("•", color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text  = formatDuration(record.duration),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                // Risk score pill
                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text  = "${record.confidenceScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(4.dp))
                // Pattern label
                if (record.pattern != ScamPattern.UNKNOWN) {
                    Text(
                        text  = record.pattern.emoji,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                
                IconButton(
                    onClick = { placeCall(context, record.phoneNumber) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }

                // Family notified indicator
                if (record.familyNotified) {
                    Icon(Icons.Default.NotificationsActive, "Family notified",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp))
                }
            }
        }

        // Transcript preview (only for threat calls)
        if (record.riskLevel != RiskLevel.SAFE && record.transcript.isNotBlank()) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                text     = "\"${record.transcript.take(80)}…\"",
                style    = MaterialTheme.typography.bodySmall,
                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun riskColors(level: RiskLevel): Triple<Color, Color, Color> {
    return when (level) {
        RiskLevel.CONFIRMED_SCAM -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error
        )
        RiskLevel.LIKELY_SCAM -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary
        )
        RiskLevel.SUSPICIOUS -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondary
        )
        RiskLevel.SAFE -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            MaterialTheme.colorScheme.tertiary
        )
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0) return "0s"
    val m = seconds / 60
    val s = seconds % 60
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}
