package com.scamshield.india.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState

data class NavItem(
    val route   : String,
    val icon    : androidx.compose.ui.graphics.vector.ImageVector,
    val label   : String,
    val labelHi : String
)

val navItems = listOf(
    NavItem("dashboard", Icons.Default.Shield,         "Shield",   "शील्ड"),
    NavItem("dialer",    Icons.Default.Dialpad,        "Dialer",   "डायलर"),
    NavItem("call_log",  Icons.Default.History,        "Recents",  "हाल के"),
    NavItem("contacts",  Icons.Default.Contacts,       "Contacts", "संपर्क"),
    NavItem("settings",  Icons.Default.Settings,       "Settings", "सेटिंग")
)

@Composable
fun ScamShieldBottomBar(navController: NavController, currentRoute: String) {
    val navBackStack by navController.currentBackStackEntryAsState()
    val active = navBackStack?.destination?.route ?: currentRoute

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        navItems.forEach { item ->
            NavigationBarItem(
                selected = active == item.route,
                onClick  = {
                    if (active != item.route) {
                        navController.navigate(item.route) {
                            popUpTo("dashboard") { saveState = true }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    }
                },
                icon  = { Icon(item.icon, contentDescription = item.label) },
                label = { Text("${item.labelHi}\n${item.label}", style = MaterialTheme.typography.labelSmall) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor   = MaterialTheme.colorScheme.primary,
                    selectedTextColor   = MaterialTheme.colorScheme.primary,
                    indicatorColor      = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}
