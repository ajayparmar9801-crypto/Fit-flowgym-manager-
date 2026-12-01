package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AiTaskState
import com.example.data.model.CoachChatMessage
import com.example.data.model.CustomerRiskLevel
import com.example.data.model.GymAccount
import com.example.data.model.GymMember
import com.example.data.model.PortfolioAiReport
import com.example.data.repository.GoogleSheetsRepository
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerSheetsAiScreen(
    account: GymAccount?,
    members: List<GymMember>,
    portfolioAiState: AiTaskState<PortfolioAiReport>,
    copilotMessages: List<CoachChatMessage>,
    isCopilotStreaming: Boolean,
    isSyncingSheets: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onRunPortfolioAiAudit: () -> Unit,
    onSendCopilotMessage: (String) -> Unit,
    onConnectGoogleSheet: (String) -> Unit,
    onPushToGoogleSheets: () -> Unit,
    onPullFromGoogleSheet: (String) -> Unit,
    onOpenGoogleSheet: (String) -> Unit,
    onImportCsvCustomers: (String) -> Unit,
    onSendWhatsAppCustom: (String, String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    var sheetInput by remember(account?.googleSheetUrl) {
        mutableStateOf(account?.googleSheetUrl.orEmpty())
    }
    var csvInput by remember { mutableStateOf("") }
    var copilotInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("sheets_ai_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to dashboard"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AI & Google Sheets Customer Hub",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${members.size} customers • ${if (account?.googleSheetId.isNullOrBlank()) "Sheet not linked yet" else "Connected to Google Sheets"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
        }

        val tabs = listOf("AI Insights", "Google Sheets", "AI Copilot")
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            tabs.forEachIndexed { index, title ->
                SegmentedButton(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                    modifier = Modifier.testTag("sheets_ai_tab_$index")
                ) {
                    Text(title, maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudioCard(accentBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("AI Customer Churn & Revenue Audit", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "Analyze all customer renewals, workout consistency, and unpaid dues with Gemini AI to uncover retention risks and personalized outreach.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onRunPortfolioAiAudit,
                                    enabled = portfolioAiState !is AiTaskState.Loading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("run_ai_audit_btn")
                                ) {
                                    if (portfolioAiState is AiTaskState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Auditing ${members.size} Customers...")
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Run AI Customer Audit")
                                    }
                                }
                            }
                        }
                    }

                    when (portfolioAiState) {
                        is AiTaskState.Error -> {
                            item {
                                StudioCard(accentBorderColor = CoralAlert) {
                                    Text(
                                        text = portfolioAiState.message,
                                        color = CoralAlert,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                        is AiTaskState.Success -> {
                            val report = portfolioAiState.data
                            val healthColor = when {
                                report.healthScore >= 80 -> EmeraldSuccess
                                report.healthScore >= 55 -> AmberPulse
                                else -> CoralAlert
                            }
                            item {
                                StudioCard(accentBorderColor = healthColor.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressGauge(
                                            progress = (report.healthScore / 100f).coerceIn(0f, 1f),
                                            color = healthColor,
                                            size = 76.dp,
                                            strokeWidth = 8.dp,
                                            centerLabel = "${report.healthScore}"
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            StatusPill(label = "Projected: ${report.predictedMonthlyRevenue}", color = healthColor)
                                            Text(report.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = "Top Lever: ${report.topGrowthOpportunity}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricCyan
                                            )
                                        }
                                    }
                                }
                            }
                            items(report.customerInsights) { insight ->
                                val riskColor = when (insight.riskLevel) {
                                    CustomerRiskLevel.HIGH -> CoralAlert
                                    CustomerRiskLevel.MEDIUM -> AmberPulse
                                    CustomerRiskLevel.LOW -> EmeraldSuccess
                                }
                                val matchedMember = members.firstOrNull {
                                    it.email.equals(insight.email, ignoreCase = true) ||
                                        it.fullName.equals(insight.memberName, ignoreCase = true)
                                }
                                StudioCard(accentBorderColor = riskColor.copy(alpha = 0.5f)) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(insight.memberName, style = MaterialTheme.typography.titleMedium)
                                                if (insight.email.isNotBlank()) {
                                                    Text(
                                                        text = insight.email,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            StatusPill(label = insight.riskLevel.label, color = riskColor)
                                        }
                                        Text(insight.reason, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Action: ${insight.recommendedAction}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = "\"${insight.outreachMessage}\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = {
                                                    onSendWhatsAppCustom(
                                                        matchedMember?.phone.orEmpty(),
                                                        insight.memberName,
                                                        insight.outreachMessage
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("WhatsApp")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(insight.outreachMessage))
                                                    onShowMessage("Copied outreach message for ${insight.memberName}")
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Copy")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.55f)) {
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
                                        Icon(Icons.Filled.TableChart, contentDescription = null, tint = ElectricCyan)
                                        Spacer(Modifier.width(8.dp))
                                        Text("2-Way Google Sheets Customer Sync", style = MaterialTheme.typography.titleMedium)
                                    }
                                    StatusPill(
                                        label = if (account?.googleSheetId.isNullOrBlank()) "Not Linked" else "Connected",
                                        color = if (account?.googleSheetId.isNullOrBlank()) AmberPulse else EmeraldSuccess
                                    )
                                }
                                OutlinedTextField(
                                    value = sheetInput,
                                    onValueChange = { sheetInput = it },
                                    label = { Text("Google Sheet URL or Spreadsheet ID") },
                                    placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sheet_url_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onConnectGoogleSheet(sheetInput) },
                                        enabled = !isBusy && sheetInput.isNotBlank(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("connect_sheet_btn")
                                    ) {
                                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Link Sheet")
                                    }
                                    val savedUrl = account?.googleSheetUrl.orEmpty()
                                    if (savedUrl.isNotBlank()) {
                                        FilledTonalButton(
                                            onClick = { onOpenGoogleSheet(savedUrl) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Sheet")
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onPushToGoogleSheets,
                                        enabled = !isSyncingSheets,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("push_sheets_btn")
                                    ) {
                                        if (isSyncingSheets) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text("Push 6 Tabs", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = { onPullFromGoogleSheet(sheetInput) },
                                        enabled = !isSyncingSheets,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pull_sheets_btn")
                                    ) {
                                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pull Customers", maxLines = 1)
                                    }
                                }
                                Text(
                                    text = "Tabs synced: Members, Customer Insights (AI Churn Tiers), Attendance, Transactions, Progress & Trainers.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        StudioCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Bulk Customer CSV / Spreadsheet Paste Import", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Paste rows directly from Google Sheets or Excel (Name, Email, Phone, Plan, Fee, Goal) to onboard customers in one tap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = csvInput,
                                    onValueChange = { csvInput = it },
                                    label = { Text("Customer CSV Rows") },
                                    placeholder = { Text("Name, Email, Phone, Plan, Fee, Goal\nRohan Patel, rohan@fit.io, +919825012345, Elite AI Pro, 99, Fat Loss") },
                                    minLines = 4,
                                    maxLines = 7,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("csv_import_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            csvInput = "Full Name,Email,Phone,Plan,Fee,Goal\nAarav Shah,aarav.shah@example.com,+919876501122,Elite AI Pro,119,Lean Muscle\nNeha Kapoor,neha.kapoor@example.com,+919876503344,Performance Plus,89,Fat Loss"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Sample Rows")
                                    }
                                    Button(
                                        onClick = { onImportCsvCustomers(csvInput) },
                                        enabled = !isBusy && csvInput.isNotBlank(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("import_csv_btn")
                                    ) {
                                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Import Rows")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val csv = GoogleSheetsRepository.buildCustomerCsvExport(
                                            members,
                                            account?.currencySymbol ?: "$"
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Customers Export CSV")
                                            putExtra(Intent.EXTRA_TEXT, csv)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Customers CSV"))
                                    },
                                    enabled = members.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Export ${members.size} Customers as CSV")
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "High churn risk members?",
                            "Google Sheets QUERY formula",
                            "Draft win-back WhatsApp offer",
                            "Best upsell candidates"
                        ).forEach { chip ->
                            AssistChip(
                                onClick = { onSendCopilotMessage(chip) },
                                label = { Text(chip, maxLines = 1) }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(copilotMessages, key = { it.id }) { msg ->
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Surface(
                                    color = if (msg.isUser) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = copilotInput,
                            onValueChange = { copilotInput = it },
                            placeholder = { Text("Ask AI about customers or Google Sheets...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copilot_input")
                        )
                        IconButton(
                            onClick = {
                                val q = copilotInput.trim()
                                if (q.isNotEmpty()) {
                                    onSendCopilotMessage(q)
                                    copilotInput = ""
                                }
                            },
                            enabled = !isCopilotStreaming && copilotInput.isNotBlank(),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copilot_send_btn")
                        ) {
                            if (isCopilotStreaming) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send prompt to AI Copilot"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
