package com.scamshield.india.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.ui.components.ScamShieldBottomBar
import com.scamshield.india.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    viewModel    : SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsState()
    val downloadStatus by viewModel.modelDownloadStatus.collectAsState()
    val activeLocalModel by viewModel.activeLocalModel.collectAsState()
    val testTranscript by viewModel.testTranscript.collectAsState()
    val testKeywordHits by viewModel.testKeywordHits.collectAsState()
    val isTesting by viewModel.isTesting.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("सेटिंग्स", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Settings", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        },
        bottomBar = { ScamShieldBottomBar(navController, "settings") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {

            // ── Shield Settings ──────────────────────────────────────
            SettingsSectionHeader("🛡️ सुरक्षा  /  Protection")

            SwitchSettingItem(
                icon    = Icons.Default.Security,
                titleHi = "ScamShield सक्रिय",
                titleEn = "ScamShield Active",
                descEn  = "Enable real-time call monitoring",
                checked = prefs.shieldEnabled,
                onToggle = { viewModel.update { it.copy(shieldEnabled = !it.shieldEnabled) } }
            )

            SwitchSettingItem(
                icon    = Icons.Default.CallEnd,
                titleHi = "ठगी कॉल खुद काटें",
                titleEn = "Auto-end Scam Calls",
                descEn  = "Automatically disconnect confirmed scam calls",
                checked = prefs.autoEndScamCall,
                onToggle = { viewModel.update { it.copy(autoEndScamCall = !it.autoEndScamCall) } }
            )

            // ── Sensitivity ──────────────────────────────────────────
            SettingsSectionHeader("📊 संवेदनशीलता  /  Sensitivity")

            SliderSettingItem(
                icon    = Icons.Default.Warning,
                titleHi = "चेतावनी सीमा",
                titleEn = "Warning Threshold",
                descEn  = "Show warning overlay when score reaches this level",
                value   = prefs.warnThreshold.toFloat(),
                range   = 40f..90f,
                steps   = 9,
                format  = { "${it.toInt()}/100" },
                onValueChange = { viewModel.update { p -> p.copy(warnThreshold = it.toInt()) } }
            )

            SliderSettingItem(
                icon    = Icons.Default.Lock,
                titleHi = "लॉक सीमा",
                titleEn = "Lock Threshold",
                descEn  = "Lock device when score reaches this level",
                value   = prefs.lockThreshold.toFloat(),
                range   = 60f..100f,
                steps   = 9,
                format  = { "${it.toInt()}/100" },
                onValueChange = { viewModel.update { p -> p.copy(lockThreshold = it.toInt()) } }
            )

            SliderSettingItem(
                icon    = Icons.Default.Timer,
                titleHi = "चेतावनी समय",
                titleEn = "Warning Countdown",
                descEn  = "Seconds before automatic lock (after warning shown)",
                value   = prefs.countdownSeconds.toFloat(),
                range   = 10f..60f,
                steps   = 9,
                format  = { "${it.toInt()}s" },
                onValueChange = { viewModel.update { p -> p.copy(countdownSeconds = it.toInt()) } }
            )

            // ── Language ─────────────────────────────────────────────
            SettingsSectionHeader("🌐 भाषा  /  Language")

            val languages = listOf(
                "hi" to "हिंदी", "ta" to "Tamil", "te" to "Telugu",
                "bn" to "Bengali", "mr" to "Marathi", "kn" to "Kannada",
                "ml" to "Malayalam", "gu" to "Gujarati", "en" to "English"
            )

            var langExpanded by remember { mutableStateOf(false) }
            ClickSettingItem(
                icon    = Icons.Default.Translate,
                titleHi = "बोलचाल की भाषाएं",
                titleEn = "Speaking Languages",
                value   = prefs.selectedIndicLanguages.joinToString(", ") { code ->
                    languages.find { it.first == code }?.second ?: code
                },
                onClick = { langExpanded = true }
            )

            if (downloadStatus.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { downloadStatus.values.firstOrNull() ?: 0f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Text(
                    "Downloading regional AI models... ${(downloadStatus.values.firstOrNull() ?: 0f * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp)
                )
            }

            if (langExpanded) {
                AlertDialog(
                    onDismissRequest = { langExpanded = false },
                    title = { Text("भाषाएं चुनें  /  Select Languages") },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                "ScamShield इन भाषाओं में ठगी को और भी सटीक तरीके से पकड़ेगा।",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            languages.forEach { (code, label) ->
                                val isSelected = code in prefs.selectedIndicLanguages
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val newLangs = if (isSelected) {
                                                if (prefs.selectedIndicLanguages.size > 1) prefs.selectedIndicLanguages - code
                                                else prefs.selectedIndicLanguages
                                            } else {
                                                prefs.selectedIndicLanguages + code
                                            }
                                            viewModel.update { it.copy(selectedIndicLanguages = newLangs) }
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { 
                                            // Handle same as row click
                                            val newLangs = if (isSelected) {
                                                if (prefs.selectedIndicLanguages.size > 1) prefs.selectedIndicLanguages - code
                                                else prefs.selectedIndicLanguages
                                            } else {
                                                prefs.selectedIndicLanguages + code
                                            }
                                            viewModel.update { it.copy(selectedIndicLanguages = newLangs) }
                                        }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(label)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { langExpanded = false }) { Text("ठीक है  /  Done") }
                    }
                )
            }

            // ── AI Testing Dashboard ────────────────────────────────
            SettingsSectionHeader("🧪 AI टेस्टिंग टूल / AI Test Tool")

            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BugReport, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Diagnostic Test", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Verify if the local Layer 1 AI is catching scam words correctly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    
                    if (testTranscript.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp).fillMaxWidth()) {
                                Text(
                                    text = "AI Heard: \"$testTranscript\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                
                                if (testKeywordHits.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        testKeywordHits.forEach { hit ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "🚨 ${hit.keyword}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    Button(
                        onClick = { viewModel.runLocalAiTest() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTesting) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(if (isTesting) "Stop Test" else "Run Detection Test")
                    }
                }
            }

            // ── Elder Mode ───────────────────────────────────────────
            SettingsSectionHeader("👴 बुज़ुर्ग मोड  /  Elder Mode")

            SwitchSettingItem(
                icon    = Icons.Default.Accessibility,
                titleHi = "बड़ा फ़ॉन्ट और सरल UI",
                titleEn = "Elder Mode — Large text & simple UI",
                descEn  = "Increases text size and simplifies all screens",
                checked = prefs.elderModeEnabled,
                onToggle = { viewModel.update { it.copy(elderModeEnabled = !it.elderModeEnabled) } }
            )

            // ── Privacy ──────────────────────────────────────────────
            SettingsSectionHeader("🔒 गोपनीयता  /  Privacy")

            SwitchSettingItem(
                icon    = Icons.Default.Fingerprint,
                titleHi = "बायोमेट्रिक लॉक",
                titleEn = "Biometric App Lock",
                descEn  = "Require fingerprint to open ScamShield",
                checked = prefs.biometricEnabled,
                onToggle = { viewModel.update { it.copy(biometricEnabled = !it.biometricEnabled) } }
            )

            SliderSettingItem(
                icon    = Icons.Default.DeleteForever,
                titleHi = "ट्रांसक्रिप्ट रखने के दिन",
                titleEn = "Transcript Retention",
                descEn  = "Auto-delete transcripts after this many days",
                value   = prefs.transcriptRetentionDays.toFloat(),
                range   = 7f..90f,
                steps   = 11,
                format  = { "${it.toInt()} दिन" },
                onValueChange = { viewModel.update { p -> p.copy(transcriptRetentionDays = it.toInt()) } }
            )

            // ── About ────────────────────────────────────────────────
            SettingsSectionHeader("ℹ️ जानकारी  /  About")

            InfoItem(
                icon  = Icons.Default.Info,
                label = "Version",
                value = "1.0.0 — Nonprofit Build"
            )
            InfoItem(
                icon  = Icons.Default.Gavel,
                label = "DPDP Act 2023",
                value = "Compliant — data stays on device"
            )
            InfoItem(
                icon  = Icons.Default.Public,
                label = "STT Provider",
                value = "Bhashini (MeitY, Govt. of India)"
            )
            InfoItem(
                icon  = Icons.Default.Memory,
                label = "Local ASR (Layer 1)",
                value = if (activeLocalModel.isNotEmpty()) activeLocalModel.replace(".onnx", "").uppercase() else "Not Loaded"
            )
            InfoItem(
                icon  = Icons.Default.Psychology,
                label = "AI Model",
                value = "Gemini 2.5 Flash-Lite"
            )
            InfoItem(
                icon  = Icons.Default.Code,
                label = "Open Source",
                value = "github.com/ScamShield-India"
            )

            // ── Emergency ────────────────────────────────────────────
            SettingsSectionHeader("🆘 आपातकाल  /  Emergency")

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("साइबर अपराध हेल्पलाइन  /  Cyber Crime Helpline",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    Text("📞  1930", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                    Text("cybercrime.gov.in", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Available 24×7 in Hindi & English",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text  = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun SwitchSettingItem(
    icon    : ImageVector,
    titleHi : String,
    titleEn : String,
    descEn  : String,
    checked : Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onToggle() },
        color    = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titleHi, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(titleEn, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
                Text(descEn, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun SliderSettingItem(
    icon         : ImageVector,
    titleHi      : String,
    titleEn      : String,
    descEn       : String,
    value        : Float,
    range        : ClosedFloatingPointRange<Float>,
    steps        : Int,
    format       : (Float) -> String,
    onValueChange: (Float) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color    = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(titleHi, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(titleEn, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary)
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text  = format(value),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(descEn, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 38.dp))
            Slider(
                value         = value,
                onValueChange = onValueChange,
                valueRange    = range,
                steps         = steps,
                modifier      = Modifier.padding(start = 30.dp),
                colors        = SliderDefaults.colors(
                    thumbColor       = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun ClickSettingItem(
    icon    : ImageVector,
    titleHi : String,
    titleEn : String,
    value   : String,
    onClick : () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color    = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(titleHi, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(titleEn, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary)
            }
            Text(value, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.Default.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun InfoItem(icon: ImageVector, label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color    = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(16.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
