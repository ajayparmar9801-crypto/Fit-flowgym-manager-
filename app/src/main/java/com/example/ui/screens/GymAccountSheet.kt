package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.NotificationHelper
import com.example.data.model.GymAccount
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymAccountSheet(
    account: GymAccount?,
    isDarkTheme: Boolean,
    isSupabaseConfigured: Boolean,
    supabaseSchemaSql: String,
    onToggleTheme: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSaveSettings: (
        gymName: String,
        ownerName: String,
        ownerEmail: String,
        currencySymbol: String,
        monthlyTargetCents: Long,
        gymCapacity: Long,
        upiId: String,
        autoBillingReminders: Boolean,
        autoExpiryEmails: Boolean,
        ownerTransactionAlerts: Boolean
    ) -> Unit,
    onSyncGoogleSheets: () -> Unit,
    onSyncSupabase: () -> Unit,
    onTestSupabase: () -> Unit,
    onCopiedSchemaToast: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var gymName by remember(account) { mutableStateOf(account?.gymName ?: "IronPulse Studio") }
    var ownerName by remember(account) { mutableStateOf(account?.ownerName ?: "Coach") }
    var ownerEmail by remember(account) { mutableStateOf(account?.ownerEmail ?: "") }
    var currencySymbol by remember(account) { mutableStateOf(account?.currencySymbol ?: "$") }
    var targetDollars by remember(account) {
        mutableStateOf(((account?.monthlyTargetCents ?: 500000L) / 100L).toString())
    }
    var gymCapacityText by remember(account) {
        mutableStateOf((account?.gymCapacity ?: 50L).toString())
    }
    var upiId by remember(account) { mutableStateOf(account?.upiId ?: "") }
    var autoBilling by remember(account) { mutableStateOf(account?.autoBillingReminders ?: true) }
    var autoExpiry by remember(account) { mutableStateOf(account?.autoExpiryEmails ?: true) }
    var ownerAlerts by remember(account) { mutableStateOf(account?.ownerTransactionAlerts ?: true) }
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Gym Account, Capacity & Integrations", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(
                value = gymName,
                onValueChange = { gymName = it },
                label = { Text("Gym / Studio Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = { ownerName = it },
                label = { Text("Owner / Head Coach Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ownerEmail,
                onValueChange = { ownerEmail = it },
                label = { Text("Owner Notification Email") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it.take(4) },
                    label = { Text("Currency") },
                    singleLine = true,
                    modifier = Modifier.weight(0.32f)
                )
                OutlinedTextField(
                    value = targetDollars,
                    onValueChange = { targetDollars = it.filter { c -> c.isDigit() } },
                    label = { Text("Monthly Goal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.38f)
                )
                OutlinedTextField(
                    value = gymCapacityText,
                    onValueChange = { gymCapacityText = it.filter { c -> c.isDigit() } },
                    label = { Text("Max Cap.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.30f)
                )
            }
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("UPI ID for WhatsApp Reminders (e.g. ironpulse@upi)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Cloud Integrations Status Card
            StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Google Sheets & Supabase", style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            label = if (isSupabaseConfigured) "Supabase Ready" else "Secrets Required",
                            color = if (isSupabaseConfigured) EmeraldSuccess else AmberPulse
                        )
                    }
                    Text(
                        text = if (isSupabaseConfigured) {
                            "Supabase credentials loaded via BuildConfig Secrets. Tap Sync or Test below."
                        } else {
                            "To enable Supabase PostgreSQL sync, add SUPABASE_URL and SUPABASE_ANON_KEY in the AI Studio Secrets panel."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onSyncGoogleSheets,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Sheets")
                        }
                        FilledTonalButton(
                            onClick = onSyncSupabase,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sync Supabase")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onTestSupabase,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Supabase")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(supabaseSchemaSql))
                                onCopiedSchemaToast()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy SQL")
                        }
                    }
                }
            }

            SettingToggleRow(
                title = "Owner Transaction Alerts",
                subtitle = "Get an instant alert for every membership payment",
                checked = ownerAlerts,
                onCheckedChange = { ownerAlerts = it }
            )
            SettingToggleRow(
                title = "Automated Billing Reminders",
                subtitle = "Flag pending dues & prepare payment reminders",
                checked = autoBilling,
                onCheckedChange = { autoBilling = it }
            )
            SettingToggleRow(
                title = "Automated Expiring Emails",
                subtitle = "Send retention email drafts for <7 day expirations",
                checked = autoExpiry,
                onCheckedChange = { autoExpiry = it }
            )
            SettingToggleRow(
                title = "Obsidian Dark Studio Theme",
                subtitle = "Switch between Obsidian Volt and Daylight Studio",
                checked = isDarkTheme,
                onCheckedChange = onToggleTheme
            )

            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(
                    onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Enable Push Alert Notifications")
                }
            }

            Button(
                onClick = {
                    val targetCents = ((targetDollars.toLongOrNull() ?: 5000L).coerceAtLeast(100L)) * 100L
                    val capacity = (gymCapacityText.toLongOrNull() ?: 50L).coerceIn(1L, 5000L)
                    onSaveSettings(
                        gymName,
                        ownerName,
                        ownerEmail,
                        currencySymbol,
                        targetCents,
                        capacity,
                        upiId,
                        autoBilling,
                        autoExpiry,
                        ownerAlerts
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_gym_settings_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Account Settings")
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
