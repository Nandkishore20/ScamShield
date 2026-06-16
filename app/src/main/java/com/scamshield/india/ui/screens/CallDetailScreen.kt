package com.scamshield.india.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.data.model.*
import com.scamshield.india.ui.theme.*
import com.scamshield.india.ui.viewmodel.CallDetailViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallDetailScreen(
    callId      : Long,
    navController: NavController,
    viewModel   : CallDetailViewModel = hiltViewModel()
) {
    val record by viewModel.getRecord(callId).collectAsState(initial = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("कॉल विवरण / Call Detail",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        record?.let { r ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header card
                CallDetailHeader(record = r)

                // Score breakdown
                ScoreBreakdownCard(record = r)

                // Keyword hits
                if (r.keywordHits.isNotBlank() && r.keywordHits != "[]") {
                    KeywordHitsCard(keywordsJson = r.keywordHits)
                }

                // Transcript
                if (r.transcript.isNotBlank()) {
                    TranscriptCard(transcript = r.transcript)
                }

                // Actions taken
                ActionsTakenCard(record = r)

                // Report button
                OutlinedButton(
                    onClick  = { /* TODO: report to TRAI/Cybercrime */ },
                    modifier = Modifier.fillMaxWidth(),
                    colors   = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Report, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("साइबर क्राइम को रिपोर्ट करें  /  Report to Cybercrime (1930)")
                }
            }
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Composable
fun CallDetailHeader(record: CallRecord) {
    val fmt = SimpleDateFormat("EEEE, d MMMM yyyy  •  h:mm a", Locale("hi", "IN"))
    val (bgColor, textColor, iconColor) = riskColors(record.riskLevel)

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape  = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape)
                        .background(iconColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(record.pattern.emoji, style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(
                        text  = record.riskLevel.label,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = iconColor
                    )
                    Text(
                        text  = record.riskLevel.labelHindi,
                        style = MaterialTheme.typography.titleSmall,
                        color = textColor
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = iconColor.copy(alpha = 0.2f))
            Spacer(Modifier.height(16.dp))

            DetailRow("📞 नंबर / Number", record.phoneNumber, textColor)
            if (record.callerName.isNotBlank())
                DetailRow("👤 नाम / Name", record.callerName, textColor)
            DetailRow("🕐 समय / Time", fmt.format(Date(record.startTime)), textColor)
            DetailRow("⏱️ अवधि / Duration", formatDuration(record.duration), textColor)
            DetailRow("🎯 पैटर्न / Pattern", record.pattern.label, textColor)
            DetailRow("📊 जोखिम / Risk Score", "${record.confidenceScore}/100", textColor)
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun ScoreBreakdownCard(record: CallRecord) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("जोखिम स्कोर विश्लेषण  /  Risk Score Breakdown",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            val score = record.confidenceScore.coerceIn(0, 100)
            LinearProgressIndicator(
                progress = { score / 100f },
                modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
                color = when {
                    score >= 80 -> MaterialTheme.colorScheme.error
                    score >= 60 -> MaterialTheme.colorScheme.primary
                    score >= 30 -> MaterialTheme.colorScheme.secondary
                    else        -> MaterialTheme.colorScheme.tertiary
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$score / 100", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(12.dp))
            // Score legend
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple("0-30", "सुरक्षित", MaterialTheme.colorScheme.tertiary),
                    Triple("30-60", "संदिग्ध", MaterialTheme.colorScheme.secondary),
                    Triple("60-80", "चेतावनी", MaterialTheme.colorScheme.primary),
                    Triple("80+", "लॉक", MaterialTheme.colorScheme.error)
                ).forEach { (range, label, color) ->
                    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(4.dp)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(range, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeywordHitsCard(keywordsJson: String) {
    // Simple display — in production parse JSON
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("पकड़े गए शब्द  /  Detected Keywords",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text  = keywordsJson,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }
}

@Composable
fun TranscriptCard(transcript: String) {
    var expanded by remember { mutableStateOf(false) }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Transcribe, null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ट्रांसक्रिप्ट  /  Transcript",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "कम दिखाएं" else "पूरा देखें",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            Text(
                text   = if (expanded) transcript else transcript.take(200) + if (transcript.length > 200) "…" else "",
                style  = MaterialTheme.typography.bodySmall,
                color  = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
fun ActionsTakenCard(record: CallRecord) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("की गई कार्रवाई  /  Actions Taken",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            ActionItem(
                icon    = Icons.Default.Shield,
                text    = "कॉल स्कैन किया गया  /  Call was scanned",
                done    = true
            )
            ActionItem(
                icon    = Icons.Default.Warning,
                text    = "चेतावनी दिखाई गई  /  Warning overlay shown",
                done    = record.action == CallAction.WARNED || record.action == CallAction.LOCKED
            )
            ActionItem(
                icon    = Icons.Default.Lock,
                text    = "डिवाइस लॉक किया  /  Device locked",
                done    = record.action == CallAction.LOCKED
            )
            ActionItem(
                icon    = Icons.Default.Sms,
                text    = "परिवार को सूचित किया  /  Family notified via SMS",
                done    = record.familyNotified
            )
        }
    }
}

@Composable
fun ActionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, done: Boolean) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text  = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (done) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
