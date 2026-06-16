package com.scamshield.india.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.scamshield.india.data.model.FamilyContact
import com.scamshield.india.ui.components.ScamShieldBottomBar
import com.scamshield.india.ui.viewmodel.FamilyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(
    navController: NavController,
    viewModel    : FamilyViewModel = hiltViewModel()
) {
    val contacts by viewModel.contacts.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("परिवार", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Family Contacts", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.PersonAdd, "Add contact",
                            tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        },
        bottomBar = { ScamShieldBottomBar(navController, "family") },
        floatingActionButton = {
            FloatingActionButton(
                onClick          = { showAddDialog = true },
                containerColor   = MaterialTheme.colorScheme.primary,
                contentColor     = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, "Add contact")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {

            // Info banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color    = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp))
                    Text(
                        text  = "ठगी पकड़ने पर इन नंबरों को SMS मिलेगा।\nThese contacts receive SMS alerts when a scam is detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (contacts.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.GroupAdd, null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("कोई संपर्क नहीं", style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No family contacts yet", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { showAddDialog = true }) {
                            Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("परिवार जोड़ें  /  Add Family Member")
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(contacts, key = { it.id }) { contact ->
                        FamilyContactCard(
                            contact  = contact,
                            onDelete = { viewModel.deleteContact(contact) },
                            onTogglePrimary = { viewModel.togglePrimary(contact) },
                            onToggleWarnNotify = { viewModel.toggleWarnNotify(contact) },
                            onToggleLockNotify = { viewModel.toggleLockNotify(contact) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, phone, relation ->
                viewModel.addContact(FamilyContact(
                    name     = name,
                    phone    = phone,
                    relation = relation,
                    isPrimary = contacts.isEmpty()
                ))
                showAddDialog = false
            }
        )
    }
}

@Composable
fun FamilyContactCard(
    contact            : FamilyContact,
    onDelete           : () -> Unit,
    onTogglePrimary    : () -> Unit,
    onToggleWarnNotify : () -> Unit,
    onToggleLockNotify : () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (contact.isPrimary)
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Avatar circle
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text  = contact.name.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(contact.name, style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold)
                        if (contact.isPrimary) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("प्राथमिक / Primary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(contact.phone, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (contact.relation.isNotBlank()) {
                        Text(contact.relation, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, "Delete",
                        tint = MaterialTheme.colorScheme.error)
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))

            // Notification toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column {
                    Text("चेतावनी पर SMS", style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium)
                    Text("Notify on Warning", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked       = contact.notifyOnWarn,
                    onCheckedChange = { onToggleWarnNotify() },
                    colors        = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column {
                    Text("लॉक पर SMS", style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium)
                    Text("Notify on Lock", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked       = contact.notifyOnLock,
                    onCheckedChange = { onToggleLockNotify() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContactDialog(
    onDismiss : () -> Unit,
    onConfirm : (String, String, String) -> Unit
) {
    var name     by remember { mutableStateOf("") }
    var phone    by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("परिवार जोड़ें  /  Add Family Contact",
                style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value        = name,
                    onValueChange= { name = it },
                    label        = { Text("नाम / Name") },
                    leadingIcon  = { Icon(Icons.Default.Person, null) },
                    singleLine   = true,
                    modifier     = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value        = phone,
                    onValueChange= { phone = it },
                    label        = { Text("मोबाइल / Phone Number") },
                    leadingIcon  = { Icon(Icons.Default.Phone, null) },
                    prefix       = { Text("+91 ") },
                    singleLine   = true,
                    modifier     = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value        = relation,
                    onValueChange= { relation = it },
                    label        = { Text("रिश्ता / Relation (optional)") },
                    leadingIcon  = { Icon(Icons.Default.FamilyRestroom, null) },
                    placeholder  = { Text("बेटा, बेटी, पत्नी…") },
                    singleLine   = true,
                    modifier     = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick  = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onConfirm(name.trim(), phone.trim(), relation.trim())
                    }
                },
                enabled  = name.isNotBlank() && phone.length >= 10
            ) {
                Text("जोड़ें  /  Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करें  /  Cancel") }
        }
    )
}
