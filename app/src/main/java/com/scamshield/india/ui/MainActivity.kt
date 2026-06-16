package com.scamshield.india.ui

import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.scamshield.india.service.ScamShieldAdminReceiver
import com.scamshield.india.ui.screens.*
import com.scamshield.india.ui.theme.ScamShieldTheme
import com.scamshield.india.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ScamShieldTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ScamShieldNavigation()
                }
            }
        }
    }
}

fun isAllCriticalPermissionsGranted(context: Context): Boolean {
    val critical = listOf(
        android.Manifest.permission.READ_PHONE_STATE,
        android.Manifest.permission.READ_CALL_LOG,
        android.Manifest.permission.PROCESS_OUTGOING_CALLS,
        android.Manifest.permission.RECORD_AUDIO,
        android.Manifest.permission.READ_CONTACTS
    )
    
    val runtimeGranted = critical.all { 
        context.checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED 
    }
    if (!runtimeGranted) return false

    // Overlay
    if (!Settings.canDrawOverlays(context)) return false

    // Dialer Role
    val hasDialerRole = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
        roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
    } else {
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        telecom.defaultDialerPackage == context.packageName
    }
    if (!hasDialerRole) return false

    // Device Admin
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    val adminComponent = ComponentName(context, ScamShieldAdminReceiver::class.java)
    if (!dpm.isAdminActive(adminComponent)) return false

    return true
}

@Composable
fun ScamShieldNavigation() {
    val navController = rememberNavController()
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val prefs by settingsViewModel.preferences.collectAsState()

    val startDestination = when {
        !prefs.onboardingCompleted -> "onboarding"
        !isAllCriticalPermissionsGranted(LocalContext.current) -> "permissions"
        else -> "dashboard"
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable("onboarding")  { OnboardingScreen(navController, settingsViewModel) }
        composable("dashboard")   { DashboardScreen(navController) }
        composable("dialer")      { DialerScreen(navController) }
        composable("call_log")    { CallLogScreen(navController) }
        composable("contacts")    { ContactsScreen(navController) }
        composable("family")      { FamilyScreen(navController) }
        composable("settings")    { SettingsScreen(navController) }
        composable("permissions") { PermissionsScreen(navController) }
        composable("call_detail/{callId}") { backstack ->
            CallDetailScreen(
                callId = backstack.arguments?.getString("callId")?.toLongOrNull() ?: 0,
                navController = navController
            )
        }
    }
}
