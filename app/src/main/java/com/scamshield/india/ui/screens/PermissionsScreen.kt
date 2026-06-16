package com.scamshield.india.ui.screens

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.google.accompanist.permissions.*
import com.scamshield.india.service.ScamShieldAdminReceiver
import com.scamshield.india.ui.theme.*

// ══════════════════════════════════════════════════════════════════
//  PERMISSIONS SCREEN
// ══════════════════════════════════════════════════════════════════

data class PermissionStep(
    val id          : String,
    val icon        : ImageVector,
    val titleHi     : String,
    val titleEn     : String,
    val whyHi       : String,
    val whyEn       : String,
    val isManual    : Boolean = false,
    val isCritical  : Boolean = true
)

val permissionSteps = listOf(
    PermissionStep(
        id       = "phone",
        icon     = Icons.Default.Phone,
        titleHi  = "कॉल की जानकारी",
        titleEn  = "Phone & Call Access",
        whyHi    = "अनजान कॉलर की पहचान करने के लिए जरूरी है।",
        whyEn    = "Needed to identify unknown callers and intercept suspicious calls."
    ),
    PermissionStep(
        id       = "mic",
        icon     = Icons.Default.Mic,
        titleHi  = "माइक्रोफ़ोन",
        titleEn  = "Microphone",
        whyHi    = "कॉल के दौरान ठगी के शब्द सुनने के लिए।",
        whyEn    = "To listen for scam keywords during active calls."
    ),
    PermissionStep(
        id       = "sms",
        icon     = Icons.Default.Sms,
        titleHi  = "SMS भेजना",
        titleEn  = "Send SMS",
        whyHi    = "ठगी पकड़ने पर परिवार को तुरंत सूचना देने के लिए।",
        whyEn    = "To instantly alert your family when a scam is detected."
    ),
    PermissionStep(
        id       = "contacts",
        icon     = Icons.Default.Contacts,
        titleHi  = "संपर्क सूची",
        titleEn  = "Contacts Access",
        whyHi    = "परिवार के नंबर पहचानने और उन्हें निगरानी से बाहर रखने के लिए।",
        whyEn    = "To recognize family contacts and exclude them from monitoring."
    ),
    PermissionStep(
        id       = "overlay",
        icon     = Icons.Default.Warning,
        titleHi  = "स्क्रीन पर चेतावनी",
        titleEn  = "Display Over Other Apps",
        whyHi    = "कॉल के दौरान चेतावनी दिखाने के लिए — यह सबसे जरूरी अनुमति है।",
        whyEn    = "To show the scam warning overlay during an active call — critical feature.",
        isManual = true
    ),
    PermissionStep(
        id       = "device_admin",
        icon     = Icons.Default.AdminPanelSettings,
        titleHi  = "डिवाइस एडमिन",
        titleEn  = "Device Administrator",
        whyHi    = "ठगी पुष्टि होने पर फ़ोन को तुरंत लॉक करने के लिए।",
        whyEn    = "To instantly lock the phone when a scam is confirmed.",
        isManual = true
    ),
    PermissionStep(
        id       = "call_screening",
        icon     = Icons.Default.Call,
        titleHi  = "डिफ़ॉल्ट फ़ोन ऐप",
        titleEn  = "Default Phone App",
        whyHi    = "ScamShield को अपना मुख्य फ़ोन ऐप बनाएं ताकि यह हर कॉल को सुरक्षित कर सके।",
        whyEn    = "Set ScamShield as your default phone app to secure and manage every call with AI.",
        isManual = true
    ),
    PermissionStep(
        id       = "notification",
        icon     = Icons.Default.Notifications,
        titleHi  = "सूचनाएं",
        titleEn  = "Notifications",
        whyHi    = "जब ScamShield काम कर रहा हो तो आपको सूचित करने के लिए।",
        whyEn    = "To keep you informed when ScamShield is active.",
        isCritical = false
    )
)

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionsScreen(navController: NavController) {
    val context = LocalContext.current
    var grantedSet by remember { mutableStateOf(setOf<String>()) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    // Sync state on Resume (essential for manual settings like Overlay/Admin)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTrigger++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Runtime permissions (Accompanist)
    val phonePermissions = rememberMultiplePermissionsState(
        permissions = listOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.PROCESS_OUTGOING_CALLS
        )
    )
    val micPermission   = rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    val smsPermission   = rememberPermissionState(Manifest.permission.SEND_SMS)
    val contactsPermission = rememberPermissionState(Manifest.permission.READ_CONTACTS)
    val notifPermission = if (Build.VERSION.SDK_INT >= 33)
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) else null

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshTrigger++
    }

    // Update granted list
    LaunchedEffect(
        refreshTrigger,
        phonePermissions.allPermissionsGranted,
        micPermission.status.isGranted,
        smsPermission.status.isGranted,
        contactsPermission.status.isGranted,
        notifPermission?.status?.isGranted
    ) {
        val granted = mutableSetOf<String>()
        if (phonePermissions.allPermissionsGranted) granted += "phone"
        if (micPermission.status.isGranted)         granted += "mic"
        if (smsPermission.status.isGranted)         granted += "sms"
        if (contactsPermission.status.isGranted)    granted += "contacts"

        if (Settings.canDrawOverlays(context))      granted += "overlay"
        
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, ScamShieldAdminReceiver::class.java)
        if (dpm.isAdminActive(adminComponent))
            granted += "device_admin"
        
        val hasCallScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
            roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
        } else {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            telecom.defaultDialerPackage == context.packageName
        }
        if (hasCallScreen) granted += "call_screening"

        if (notifPermission == null || notifPermission.status.isGranted)
            granted += "notification"

        grantedSet = granted
    }

    val allCriticalGranted = permissionSteps
        .filter { it.isCritical }
        .all { it.id in grantedSet }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text  = "अनुमतियाँ दें\nGrant Permissions",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Icon(Icons.Default.Security, null, tint = Color(0xFF34C759), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "NASA-GRADE SECURITY GATEWAY ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF34C759),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        Text(
            text  = "ScamShield को काम करने के लिए इन अनुमतियों की जरूरत है।\nScamShield needs these permissions to protect you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
        )

        // Progress
        val criticalSteps = permissionSteps.filter { it.isCritical }
        val criticalCount = criticalSteps.size
        val grantedCritical = criticalSteps.count { it.id in grantedSet }
        
        LinearProgressIndicator(
            progress = { if (criticalCount > 0) grantedCritical.toFloat() / criticalCount.toFloat() else 1f },
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
            color    = if (allCriticalGranted) Color(0xFF34C759) else MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Text(
            text   = if (allCriticalGranted) "✓ सभी जरूरी अनुमतियाँ प्राप्त हैं / All Critical Permissions Granted" 
                    else "$grantedCritical / $criticalCount जरूरी अनुमतियाँ / critical permissions",
            style  = MaterialTheme.typography.labelSmall,
            color  = if (allCriticalGranted) Color(0xFF34C759) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            fontWeight = FontWeight.Bold
        )

        permissionSteps.forEach { step ->
            val isGranted = step.id in grantedSet
            PermissionCard(
                step      = step,
                isGranted = isGranted,
                onGrant   = {
                    when (step.id) {
                        "phone"         -> phonePermissions.launchMultiplePermissionRequest()
                        "mic"           -> micPermission.launchPermissionRequest()
                        "sms"           -> smsPermission.launchPermissionRequest()
                        "contacts"      -> contactsPermission.launchPermissionRequest()
                        "notification"  -> {
                            if (notifPermission != null) {
                                if (notifPermission.status.shouldShowRationale ||
                                    notifPermission.status is PermissionStatus.Denied) {
                                    notifPermission.launchPermissionRequest()
                                } else {
                                    openAppSettings(context)
                                }
                            }
                        }
                        "overlay"       -> {
                            try {
                                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                context.startActivity(intent)
                            }
                        }
                        "device_admin"  -> requestDeviceAdmin(context)
                        "call_screening" -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as RoleManager
                                if (roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
                                    roleLauncher.launch(intent)
                                } else {
                                    Toast.makeText(context, "Dialer Role not available", Toast.LENGTH_LONG).show()
                                }
                            } else {
                                val intent = Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                                    .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
                                context.startActivity(intent)
                            }
                        }
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick  = { navController.navigate("dashboard") },
            enabled  = allCriticalGranted,
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape    = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allCriticalGranted) Color(0xFF34C759) else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text  = if (allCriticalGranted) "✓ सुरक्षा शुरू करें  /  Start Protection"
                        else "सभी जरूरी अनुमतियाँ दें  /  Grant All Critical Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PermissionCard(
    step      : PermissionStep,
    isGranted : Boolean,
    onGrant   : () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors   = CardDefaults.cardColors(
            containerColor = if (isGranted)
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
            else
                MaterialTheme.colorScheme.surface
        ),
        border = if (!isGranted && step.isCritical)
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else null
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isGranted) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.CheckCircle else step.icon,
                    contentDescription = null,
                    tint = if (isGranted) MaterialTheme.colorScheme.tertiary
                           else MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = step.titleHi, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    if (step.isCritical && !isGranted) {
                        Spacer(Modifier.width(6.dp))
                        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(4.dp)) {
                            Text("जरूरी", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }
                Text(text = step.titleEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                Text(text = step.whyEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }

            if (!isGranted) {
                FilledTonalButton(onClick = onGrant) {
                    Text(
                        if (step.id == "call_screening") "सेट करें\nSet App"
                        else if (step.isManual) "सेटिंग्स\nSettings"
                        else "दें\nGrant",
                        style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun requestDeviceAdmin(context: Context) {
    val adminComponent = ComponentName(context, ScamShieldAdminReceiver::class.java)
    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
            "ScamShield uses this ONLY to lock your phone when a scam is confirmed.")
    }
    // If context is not an activity, we need FLAG_ACTIVITY_NEW_TASK.
    // Usually LocalContext.current is an Activity, but let's be safe.
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open Device Admin settings", Toast.LENGTH_SHORT).show()
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
