package com.scamshield.india.ui.screens

import android.content.Context
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.NavController
import com.scamshield.india.ui.components.ScamShieldBottomBar
import com.scamshield.india.ui.util.placeCall

@Composable
fun DialerScreen(navController: NavController) {
    var phoneNumber by remember { mutableStateOf("") }
    val context = LocalContext.current

    Scaffold(
        bottomBar = { ScamShieldBottomBar(navController, "dialer") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surface),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(60.dp))
            
            // Display Area
            Text(
                text = phoneNumber,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp),
                maxLines = 1
            )
            
            Spacer(Modifier.weight(1f))

            // Keypad
            val keys = listOf(
                "1" to "", "2" to "ABC", "3" to "DEF",
                "4" to "GHI", "5" to "JKL", "6" to "MNO",
                "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
                "*" to "", "0" to "+", "#" to ""
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.padding(horizontal = 40.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(keys) { (digit, letters) ->
                    DialerKey(digit, letters) {
                        phoneNumber += digit
                    }
                }
            }

            Spacer(Modifier.height(40.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(60.dp)) // Offset for backspace

                FloatingActionButton(
                    onClick = {
                        if (phoneNumber.isNotBlank()) {
                            placeCall(context, phoneNumber)
                        }
                    },
                    containerColor = Color(0xFF34C759),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.size(76.dp)
                ) {
                    Icon(Icons.Default.Call, null, modifier = Modifier.size(36.dp))
                }
                IconButton(
                    onClick = { if (phoneNumber.isNotEmpty()) phoneNumber = phoneNumber.dropLast(1) },
                    modifier = Modifier.padding(start = 24.dp)
                ) {
                    Icon(Icons.Default.Backspace, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun DialerKey(digit: String, letters: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f),
        modifier = Modifier.aspectRatio(1f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(digit, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            if (letters.isNotBlank()) {
                Text(letters, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
