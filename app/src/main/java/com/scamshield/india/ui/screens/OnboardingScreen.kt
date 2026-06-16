package com.scamshield.india.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.ui.theme.*
import com.scamshield.india.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

data class OnboardingPage(
    val icon    : ImageVector,
    val titleHi : String,
    val titleEn : String,
    val bodyHi  : String,
    val bodyEn  : String,
    val accentColor: Color
)

val onboardingPages = listOf(
    OnboardingPage(
        icon      = Icons.Default.Security,
        titleHi   = "आपका डिजिटल रक्षक",
        titleEn   = "Your Digital Guardian",
        bodyHi    = "ScamShield हर अनजान कॉल पर नज़र रखता है और ठगों को आपसे दूर रखता है।",
        bodyEn    = "ScamShield silently monitors every unknown call and keeps fraudsters away from you.",
        accentColor = Crimson500
    ),
    OnboardingPage(
        icon      = Icons.Default.RecordVoiceOver,
        titleHi   = "AI सुनती है, आप सुरक्षित रहते हैं",
        titleEn   = "AI Listens, You Stay Safe",
        bodyHi    = "हमारी AI हिंदी और अंग्रेज़ी दोनों में ठगी के शब्द पहचानती है — 300 मिलीसेकंड में।",
        bodyEn    = "Our AI detects scam words in Hindi & English in under 300 milliseconds.",
        accentColor = Amber500
    ),
    OnboardingPage(
        icon      = Icons.Default.Public,
        titleHi   = "अपनी भाषा चुनें",
        titleEn   = "Choose Your Languages",
        bodyHi    = "ScamShield स्थानीय भाषा के ठगों को पकड़ने के लिए AI का उपयोग करता है।",
        bodyEn    = "ScamShield uses on-device AI for exceptional regional accuracy in Indic languages.",
        accentColor = Forest500
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    navController: NavController,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size + 1 }) // +1 for final check
    val scope      = rememberCoroutineScope()
    val prefs by viewModel.preferences.collectAsState()
    val downloadStatus by viewModel.modelDownloadStatus.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {

            // Pager
            HorizontalPager(
                state    = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                if (page < onboardingPages.size) {
                    OnboardingPageContent(page = onboardingPages[page])
                } else {
                    LanguageSelectionStep(
                        selectedLangs = prefs.selectedIndicLanguages,
                        downloadStatus = downloadStatus,
                        onLangToggle = { lang ->
                            val newLangs = if (lang in prefs.selectedIndicLanguages) {
                                if (prefs.selectedIndicLanguages.size > 1) prefs.selectedIndicLanguages - lang
                                else prefs.selectedIndicLanguages
                            } else {
                                prefs.selectedIndicLanguages + lang
                            }
                            viewModel.update { it.copy(selectedIndicLanguages = newLangs) }
                        }
                    )
                }
            }

            // Dots + button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dot indicators
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(onboardingPages.size + 1) { i ->
                        val width by animateDpAsState(
                            targetValue = if (pagerState.currentPage == i) 24.dp else 8.dp,
                            label = "dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(
                                    if (pagerState.currentPage == i)
                                        MaterialTheme.colorScheme.primary
                                    else
                                        MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))

                // Next / Get Started button
                Button(
                    onClick = {
                        if (pagerState.currentPage < onboardingPages.size) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            viewModel.update { it.copy(onboardingCompleted = true) }
                            navController.navigate("permissions")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape  = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text  = if (pagerState.currentPage < onboardingPages.size)
                            "आगे बढ़ें  /  Next →"
                        else
                            "शुरू करें  /  Get Started →",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionStep(
    selectedLangs: Set<String>,
    downloadStatus: Map<String, Float>,
    onLangToggle: (String) -> Unit
) {
    val languages = listOf(
        "hi" to "हिंदी", "ta" to "Tamil", "te" to "Telugu",
        "bn" to "Bengali", "mr" to "Marathi", "kn" to "Kannada",
        "ml" to "Malayalam", "gu" to "Gujarati", "en" to "English"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "अपनी बोलचाल की भाषाएं चुनें",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Select languages you mostly talk in",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        
        if (downloadStatus.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        progress = { downloadStatus.values.firstOrNull() ?: 0f },
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "NASA-Level Model Downloading... ${(downloadStatus.values.firstOrNull() ?: 0f * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        } else {
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Local AI will use these for Layer 1 detection",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        
        Spacer(Modifier.height(32.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)
        ) {
            items(languages) { (code, label) ->
                val isSelected = code in selectedLangs
                FilterChip(
                    selected = isSelected,
                    onClick = { onLangToggle(code) },
                    label = { 
                        Text(label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) 
                    },
                    modifier = Modifier.height(48.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}

@Composable
fun OnboardingPageContent(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Icon circle
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(page.accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector     = page.icon,
                contentDescription = null,
                tint            = page.accentColor,
                modifier        = Modifier.size(56.dp)
            )
        }

        Spacer(Modifier.height(40.dp))

        Text(
            text      = page.titleHi,
            style     = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color     = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text      = page.titleEn,
            style     = MaterialTheme.typography.titleLarge,
            color     = page.accentColor,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        Text(
            text      = page.bodyHi,
            style     = MaterialTheme.typography.bodyLarge,
            color     = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            lineHeight = 28.sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text      = page.bodyEn,
            style     = MaterialTheme.typography.bodyMedium,
            color     = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}
