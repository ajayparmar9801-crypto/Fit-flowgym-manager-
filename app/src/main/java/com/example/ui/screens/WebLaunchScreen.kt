package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.GymAccount
import com.example.data.website.GeneratedSiteConfig
import com.example.data.website.LaunchChecklistItem
import com.example.data.website.WebsiteCodeGenerator
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebLaunchScreen(
    account: GymAccount?,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var checklist by remember { mutableStateOf(WebsiteCodeGenerator.defaultChecklist()) }
    var activeItemNumber by remember { mutableIntStateOf(14) }
    var checklistFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Pending, 2=Fixed

    var siteName by remember(account) { mutableStateOf(account?.gymName ?: "IronPulse Studio") }
    var domainUrl by remember { mutableStateOf("https://ironpulse.fit") }
    var contactEmail by remember(account) {
        mutableStateOf(account?.ownerEmail?.takeIf { it.isNotBlank() } ?: "hello@ironpulse.fit")
    }
    var tagline by remember { mutableStateOf("AI-Powered Training & Performance Gym") }
    var sheetsWebhookUrl by remember { mutableStateOf("") }

    val generatedFiles = remember(siteName, domainUrl, contactEmail, tagline, sheetsWebhookUrl) {
        WebsiteCodeGenerator.generateSiteBundle(
            GeneratedSiteConfig(
                siteName = siteName,
                domainUrl = domainUrl,
                contactEmail = contactEmail,
                tagline = tagline,
                sheetsWebhookUrl = sheetsWebhookUrl
            )
        )
    }
    var selectedFileKey by remember { mutableStateOf("index") }
    var previewFileKey by remember { mutableStateOf("index") }

    val activeFile = generatedFiles.firstOrNull { it.key == selectedFileKey } ?: generatedFiles.first()
    val completedCount = checklist.count { it.completed }
    val activeItem = checklist.firstOrNull { it.number == activeItemNumber } ?: checklist.first()

    val filteredChecklist = remember(checklist, checklistFilter) {
        when (checklistFilter) {
            1 -> checklist.filter { !it.completed }
            2 -> checklist.filter { it.completed }
            else -> checklist
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("web_launch_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to dashboard")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Website & Launch Studio", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "19 pre-launch fixes + production website code",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(label = "$completedCount/19", color = EmeraldSuccess)
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            listOf("Checklist", "Site Code", "Live Preview").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                    modifier = Modifier.testTag("web_launch_tab_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Launch Checklist 19-segment progress header (modeled on user screenshots)
                    item {
                        StudioCard(accentBorderColor = EmeraldSuccess.copy(alpha = 0.5f)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Launch checklist",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = "$completedCount",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = EmeraldSuccess
                                        )
                                        Text(
                                            text = "/19",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    checklist.forEach { item ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    if (item.completed) EmeraldSuccess
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Featured Active Fix Card with Dark Squircle Icon Badge
                    item {
                        FeaturedFixCard(
                            item = activeItem,
                            onToggleCompleted = {
                                checklist = checklist.map {
                                    if (it.number == activeItem.number) it.copy(completed = !it.completed) else it
                                }
                            },
                            onInspectCode = {
                                selectedFileKey = activeItem.targetFileKey
                                selectedTab = 1
                            }
                        )
                    }

                    // Filter Chips
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = checklistFilter == 0,
                                onClick = { checklistFilter = 0 },
                                label = { Text("All (19)") }
                            )
                            FilterChip(
                                selected = checklistFilter == 1,
                                onClick = { checklistFilter = 1 },
                                label = { Text("Pending (${19 - completedCount})") }
                            )
                            FilterChip(
                                selected = checklistFilter == 2,
                                onClick = { checklistFilter = 2 },
                                label = { Text("Fixed ($completedCount)") }
                            )
                        }
                    }

                    // Checklist Rows (01..19)
                    items(filteredChecklist, key = { it.number }) { item ->
                        val isSelected = item.number == activeItem.number
                        StudioCard(
                            onClick = { activeItemNumber = item.number },
                            accentBorderColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            checklist = checklist.map {
                                                if (it.number == item.number) it.copy(completed = !it.completed) else it
                                            }
                                            activeItemNumber = item.number
                                        },
                                        modifier = Modifier.testTag("checklist_toggle_${item.number}")
                                    ) {
                                        Icon(
                                            imageVector = if (item.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = "Toggle ${item.title}",
                                            tint = if (item.completed) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = item.summary,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = String.format(Locale.US, "%02d", item.number),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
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
                        StudioCard {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Customize Generated Website", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = siteName,
                                    onValueChange = { siteName = it },
                                    label = { Text("Website / Brand Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = domainUrl,
                                        onValueChange = { domainUrl = it },
                                        label = { Text("HTTPS Domain") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = contactEmail,
                                        onValueChange = { contactEmail = it },
                                        label = { Text("Support Email") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = tagline,
                                    onValueChange = { tagline = it },
                                    label = { Text("Hero Headline / Tagline") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = sheetsWebhookUrl,
                                    onValueChange = { sheetsWebhookUrl = it },
                                    label = { Text("Google Sheets Apps Script Webhook (Optional)") },
                                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            generatedFiles.forEach { file ->
                                FilterChip(
                                    selected = selectedFileKey == file.key,
                                    onClick = { selectedFileKey = file.key },
                                    label = { Text(file.fileName) }
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeFile.content))
                                    onShowMessage("Copied ${activeFile.fileName} to clipboard")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("copy_web_code_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy ${activeFile.fileName}")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "${activeFile.fileName} — $siteName")
                                        putExtra(Intent.EXTRA_TEXT, activeFile.content)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share ${activeFile.fileName}"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export")
                            }
                        }
                    }

                    item {
                        StudioCard(accentBorderColor = ElectricCyan.copy(alpha = 0.45f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(activeFile.fileName, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                                    StatusPill(label = activeFile.language, color = EmeraldSuccess)
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = activeFile.content,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val previewFile = generatedFiles.firstOrNull { it.key == previewFileKey } ?: generatedFiles.first()
                Column(modifier = Modifier.fillMaxSize()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        generatedFiles.filter { it.language.contains("HTML") }.forEach { f ->
                            FilterChip(
                                selected = previewFileKey == f.key,
                                onClick = { previewFileKey = f.key },
                                label = { Text(f.fileName) }
                            )
                        }
                    }
                    val normalizedBase = domainUrl.trim()
                        .ifEmpty { "https://ironpulse.fit" }
                        .let { if (it.startsWith("http://")) it.replaceFirst("http://", "https://") else if (!it.startsWith("https://")) "https://$it" else it }
                        .trimEnd('/') + "/"
                    LocalHtmlPreviewWebView(
                        htmlContent = previewFile.content,
                        baseUrl = normalizedBase,
                        onNavigatePage = { key -> previewFileKey = key },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedFixCard(
    item: LaunchChecklistItem,
    onToggleCompleted: () -> Unit,
    onInspectCode: () -> Unit
) {
    StudioCard(
        accentBorderColor = if (item.completed) EmeraldSuccess.copy(alpha = 0.6f) else AmberPulse.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Dark squircle badge modeled on the uploaded screenshots
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF12161E))
                        .border(1.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = if (item.completed) "Verified Fix" else "Action Needed",
                            color = if (item.completed) EmeraldSuccess else AmberPulse
                        )
                        Text(
                            text = String.format(Locale.US, "%02d", item.number),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.codeFixNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onToggleCompleted,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (item.completed) "Mark Pending" else "Mark Fixed")
                }
                OutlinedButton(
                    onClick = onInspectCode,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("View Code")
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LocalHtmlPreviewWebView(
    htmlContent: String,
    baseUrl: String,
    onNavigatePage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentNavigate by rememberUpdatedState(onNavigatePage)
    val currentBaseUrl by rememberUpdatedState(baseUrl)

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url?.toString().orEmpty()
                        val cleanUrl = url.substringBefore("?")
                        val normalizedRoot = currentBaseUrl.trimEnd('/')
                        return when {
                            url.startsWith("mailto:") -> {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(url)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                } catch (_: Exception) {
                                }
                                true
                            }
                            url.contains("#") && (url.startsWith(currentBaseUrl) || url.startsWith("about:")) -> false
                            cleanUrl.endsWith("/privacy.html") || cleanUrl.endsWith("privacy.html") -> {
                                currentNavigate("privacy"); true
                            }
                            cleanUrl.endsWith("/terms.html") || cleanUrl.endsWith("terms.html") -> {
                                currentNavigate("terms"); true
                            }
                            cleanUrl.endsWith("/404.html") || cleanUrl.endsWith("404.html") -> {
                                currentNavigate("404"); true
                            }
                            cleanUrl.endsWith("/index.html") || cleanUrl.endsWith("index.html") ||
                                cleanUrl == currentBaseUrl || cleanUrl == normalizedRoot -> {
                                currentNavigate("index"); true
                            }
                            url.startsWith(currentBaseUrl) -> {
                                currentNavigate("404"); true
                            }
                            else -> true
                        }
                    }

                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        errorResponse: WebResourceResponse?
                    ) {
                        if (request?.isForMainFrame == true && errorResponse?.statusCode == 404) {
                            currentNavigate("404")
                        }
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            currentNavigate("404")
                        }
                    }
                }
            }
        },
        update = { webView ->
            val signature = "$baseUrl::${htmlContent.hashCode()}"
            if (webView.tag != signature) {
                webView.tag = signature
                webView.loadDataWithBaseURL(baseUrl, htmlContent, "text/html", "UTF-8", null)
            }
        }
    )
}
