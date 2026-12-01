package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertType
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.GymNotification
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentTransaction
import com.example.data.model.TxStatus
import com.example.data.model.UiState
import com.example.data.model.formatCurrency
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FinancesScreen(
    gymAccountState: UiState<GymAccount?>,
    membersState: UiState<List<GymMember>>,
    transactionsState: UiState<List<PaymentTransaction>>,
    notificationsState: UiState<List<GymNotification>>,
    isBusy: Boolean,
    initialCheckoutMember: GymMember?,
    onClearInitialCheckout: () -> Unit,
    onProcessPayment: (GymMember, Long, PaymentMethod, String?) -> Unit,
    onCreatePendingInvoice: (GymMember, Long, String) -> Unit,
    onSendBillingReminder: (GymMember, PaymentTransaction?) -> Unit,
    onSendWhatsAppReminder: (GymMember, Long) -> Unit,
    onRunAllBillingReminders: () -> Unit,
    onDispatchExpiryEmails: (List<GymMember>, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit
) {
    val account = (gymAccountState as? UiState.Success)?.data
    val currency = account?.currencySymbol ?: "$"
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    val paidRevenueCents = transactions.filter { it.statusEnum == TxStatus.PAID }.sumOf { it.amountCents }
    val pendingTxs = transactions.filter { it.statusEnum == TxStatus.PENDING }
    val pendingCents = pendingTxs.sumOf { it.amountCents }
    val targetCents = (account?.monthlyTargetCents ?: 500000L).coerceAtLeast(100L)
    val expiringMembers = members.filter { it.isExpiringWithinDays(7L) }
    val pendingMembers = members.filter { it.paymentStatus != "PAID" }

    var checkoutTarget by remember(initialCheckoutMember) { mutableStateOf(initialCheckoutMember) }
    var checkoutPendingTx by remember { mutableStateOf<PaymentTransaction?>(null) }
    var showCreateInvoiceSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Revenue & Secure Checkout Summary
        item {
            StudioCard(accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Gym Finances & Billing",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Owner gets an instant alert on every transaction",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (account?.ownerTransactionAlerts != false) "Alerts ON" else "Alerts OFF",
                            color = EmeraldSuccess
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatCurrency(paidRevenueCents, currency),
                                style = MaterialTheme.typography.headlineMedium,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pending Dues", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatCurrency(pendingCents, currency),
                                style = MaterialTheme.typography.headlineMedium,
                                color = AmberPulse,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (paidRevenueCents.toFloat() / targetCents.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (members.isNotEmpty()) {
                                    checkoutPendingTx = null
                                    checkoutTarget = members.first()
                                }
                            },
                            enabled = members.isNotEmpty() && !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_secure_checkout_btn")
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Collect Payment", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { showCreateInvoiceSheet = true },
                            enabled = members.isNotEmpty() && !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Invoice", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Pending Payment Alerts & Automated Billing Reminders
        item {
            StudioCard(accentBorderColor = AmberPulse.copy(alpha = 0.6f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AmberPulse)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pending Payment Alerts (${pendingMembers.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (pendingMembers.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = onRunAllBillingReminders,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("remind_all_pending_btn")
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Remind All")
                            }
                        }
                    }

                    if (pendingMembers.isEmpty() && pendingTxs.isEmpty()) {
                        Text(
                            text = "Zero overdue or pending member balances.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldSuccess
                        )
                    } else {
                        pendingMembers.forEach { member ->
                            val tx = pendingTxs.firstOrNull { it.memberId == member.id }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${formatCurrency(tx?.amountCents ?: member.monthlyFeeCents, currency)} • ${member.paymentEnum.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberPulse
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = {
                                        onSendWhatsAppReminder(member, tx?.amountCents ?: member.monthlyFeeCents)
                                    }) {
                                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp reminder", modifier = Modifier.size(16.dp))
                                    }
                                    OutlinedButton(onClick = { onSendBillingReminder(member, tx) }) {
                                        Text("Remind")
                                    }
                                    Button(onClick = {
                                        checkoutPendingTx = tx
                                        checkoutTarget = member
                                    }) {
                                        Text("Pay")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Automated Email Notifications for Expiring Memberships
        item {
            StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.6f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.MarkEmailRead, contentDescription = null, tint = ElectricCyan)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Expiring Memberships (${expiringMembers.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (expiringMembers.isNotEmpty()) {
                            Button(
                                onClick = { onDispatchExpiryEmails(expiringMembers, false) },
                                enabled = !isBusy,
                                modifier = Modifier.testTag("auto_send_expiry_emails_btn")
                            ) {
                                Text("Auto-Email All")
                            }
                        }
                    }

                    if (expiringMembers.isEmpty()) {
                        Text(
                            text = "No memberships expiring in the next 7 days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        expiringMembers.forEach { member ->
                            val daysLeft = member.daysUntilExpiry()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (daysLeft < 0) "Expired ${-daysLeft}d ago • ${member.email}"
                                        else "Expires in ${daysLeft}d • ${member.email}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (daysLeft < 0) CoralAlert else AmberPulse
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onDispatchExpiryEmails(listOf(member), true) },
                                    enabled = !isBusy
                                ) {
                                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Send Email")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Owner Transaction Messages Log
        item {
            Text(
                text = "Owner Transaction Messages (${notifications.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (notifications.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "Whenever a payment is collected or an automated reminder/expiry email runs, the owner receives an instant tracked message here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(notifications.take(8), key = { it.id }) { notif ->
                val color = when (notif.typeEnum) {
                    AlertType.OWNER_TX_ALERT -> EmeraldSuccess
                    AlertType.BILLING_REMINDER -> AmberPulse
                    AlertType.EXPIRY_EMAIL -> ElectricCyan
                    AlertType.STATUS_FOLLOWUP -> MaterialTheme.colorScheme.primary
                }
                StudioCard(onClick = { if (!notif.read) onMarkNotificationRead(notif.id) }) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatusPill(notif.typeEnum.label, color)
                            if (notif.amountCents > 0L) {
                                Text(
                                    text = formatCurrency(notif.amountCents, currency),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(notif.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = notif.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Full Payment Ledger
        item {
            Text(
                text = "Transaction Ledger (${transactions.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (transactions.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No Transactions Recorded",
                    description = "Use Collect Payment above to process a membership payment securely and notify the gym owner."
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                val txColor = when (tx.statusEnum) {
                    TxStatus.PAID -> EmeraldSuccess
                    TxStatus.PENDING -> AmberPulse
                    TxStatus.FAILED -> CoralAlert
                }
                StudioCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.memberName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${tx.description} • ${tx.methodEnum.label} • ${tx.referenceCode}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatCurrency(tx.amountCents, currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = txColor,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(tx.statusEnum.label, txColor)
                        }
                    }
                }
            }
        }
    }

    // Secure Payment Processing Bottom Sheet
    if (checkoutTarget != null) {
        val activeMember = checkoutTarget!!
        var selectedMember by remember(activeMember) { mutableStateOf(activeMember) }
        var amountDollars by remember(activeMember, checkoutPendingTx) {
            val initialCents = checkoutPendingTx?.amountCents ?: activeMember.monthlyFeeCents
            mutableStateOf((initialCents / 100L).toString())
        }
        var selectedMethod by remember { mutableStateOf(PaymentMethod.CARD) }
        var cardLast4 by remember { mutableStateOf("4242") }

        ModalBottomSheet(onDismissRequest = {
            checkoutTarget = null
            onClearInitialCheckout()
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(Modifier.width(8.dp))
                    Text("Secure Membership Checkout", style = MaterialTheme.typography.headlineMedium)
                }
                Text(
                    text = "Extends membership by 30 days and dispatches an instant transaction message to the owner.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (checkoutPendingTx == null && members.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        members.take(6).forEach { m ->
                            FilterChip(
                                selected = selectedMember.id == m.id,
                                onClick = {
                                    selectedMember = m
                                    amountDollars = (m.monthlyFeeCents / 100L).toString()
                                },
                                label = { Text(m.fullName.substringBefore(" ")) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountDollars,
                    onValueChange = { amountDollars = it.filter { c -> c.isDigit() } },
                    label = { Text("Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.label) }
                        )
                    }
                }

                if (selectedMethod == PaymentMethod.CARD) {
                    OutlinedTextField(
                        value = cardLast4,
                        onValueChange = { cardLast4 = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Tokenized Card Last 4 Digits") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        val cents = ((amountDollars.toLongOrNull() ?: 99L).coerceAtLeast(1L)) * 100L
                        onProcessPayment(selectedMember, cents, selectedMethod, checkoutPendingTx?.id)
                        checkoutTarget = null
                        checkoutPendingTx = null
                        onClearInitialCheckout()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_secure_payment_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Authorize & Notify Owner")
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showCreateInvoiceSheet && members.isNotEmpty()) {
        var selectedMember by remember { mutableStateOf(members.first()) }
        var amountDollars by remember { mutableStateOf((members.first().monthlyFeeCents / 100L).toString()) }
        var description by remember { mutableStateOf("Monthly membership renewal") }

        ModalBottomSheet(onDismissRequest = { showCreateInvoiceSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Create Pending Payment Alert", style = MaterialTheme.typography.headlineMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    members.take(6).forEach { m ->
                        FilterChip(
                            selected = selectedMember.id == m.id,
                            onClick = {
                                selectedMember = m
                                amountDollars = (m.monthlyFeeCents / 100L).toString()
                            },
                            label = { Text(m.fullName.substringBefore(" ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountDollars,
                    onValueChange = { amountDollars = it.filter { c -> c.isDigit() } },
                    label = { Text("Due Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Invoice Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val cents = ((amountDollars.toLongOrNull() ?: 99L).coerceAtLeast(1L)) * 100L
                        onCreatePendingInvoice(selectedMember, cents, description)
                        showCreateInvoiceSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.Payments, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Issue Pending Invoice")
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}
