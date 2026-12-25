package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KnowledgeSourceType
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.ObsidianVoid

private data class MenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val badgeColor: Color = FoxRose,
    val testTag: String? = null,
    val onClick: () -> Unit
)

@Composable
fun MenuScreen(
    isAdmin: Boolean,
    handoffCount: Int,
    draftCount: Int,
    onOpenConversations: () -> Unit,
    onOpenHandoffs: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenBot: () -> Unit,
    onOpenMyAccount: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenGuide: () -> Unit,
    onExportConversations: ((String) -> Unit) -> Unit,
    onImportChatsText: (String, String, KnowledgeSourceType) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.onSuccess { raw ->
                if (raw.isNotBlank()) {
                    onImportChatsText("محادثات مستوردة", raw.take(7500), KnowledgeSourceType.CHAT_EXPORT)
                }
            }
        }
    }

    val followUpItems = listOf(
        MenuEntry("المحادثات", "محادثات كل القنوات", Icons.Rounded.Forum, testTag = "menu_chats", onClick = onOpenConversations),
        MenuEntry("التحويلات", "زباين بحاجة لتدخّلك", Icons.Rounded.SupportAgent, badgeCount = handoffCount, badgeColor = FoxRose, testTag = "menu_handoffs", onClick = onOpenHandoffs),
        MenuEntry("المسودات", "ردود بانتظار موافقتك", Icons.Rounded.Drafts, badgeCount = draftCount, badgeColor = FoxViolet, testTag = "menu_drafts", onClick = onOpenDrafts)
    )

    val assistantItems = listOf(
        MenuEntry("الإشعارات", "تنبيهات التحويلات والمسودات الجديدة", Icons.Rounded.Notifications, testTag = "menu_notifications", onClick = onOpenNotifications),
        MenuEntry("القنوات", "ربط تلجرام وواتساب", Icons.Rounded.Podcasts, onClick = onOpenChannels),
        MenuEntry("البوت", "الشخصية والتدريب وإعدادات الرد", Icons.Rounded.SmartToy, onClick = onOpenBot)
    )

    val accountItems = buildList {
        add(MenuEntry("حسابي", "المظهر وكلمة السر وتسجيل الخروج", Icons.Rounded.PersonOutline, testTag = "menu_my_account", onClick = onOpenMyAccount))
        add(MenuEntry("الاشتراك", "الباقات (\$20 / \$50) وأكواد التفعيل", Icons.Rounded.WorkspacePremium, testTag = "menu_subscription", onClick = onOpenSubscription))
        if (isAdmin) {
            add(MenuEntry("لوحة الأدمن", "توليد أكواد التفعيل وإدارة المشتركين", Icons.Rounded.AdminPanelSettings, testTag = "menu_admin", onClick = onOpenAdmin))
        }
    }

    val helpItems = listOf(
        MenuEntry("دليل البداية", "شرح سريع لربط البوت وتشغيل الأوضاع", Icons.AutoMirrored.Rounded.HelpOutline, testTag = "menu_guide", onClick = onOpenGuide),
        MenuEntry(
            title = "تصدير المحادثات (JSON)",
            subtitle = "مشاركة أو حفظ نسخة من محادثاتك",
            icon = Icons.Rounded.ImportExport,
            onClick = {
                onExportConversations { json ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "FOXGEN Reply - Conversations Export")
                        putExtra(Intent.EXTRA_TEXT, json)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "تصدير المحادثات"))
                }
            }
        ),
        MenuEntry(
            title = "رفع محادثات قديمة للتدريب",
            subtitle = "استيراد ملف TXT/JSON ليستخلص البوت أسلوبك",
            icon = Icons.Rounded.UploadFile,
            onClick = {
                importLauncher.launch(arrayOf("text/plain", "application/json", "*/*"))
            }
        )
    )

    val q = query.trim().lowercase()
    fun filter(list: List<MenuEntry>) = if (q.isEmpty()) list else list.filter {
        it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                title = "القائمة",
                subtitle = "كل أدوات المتابعة، الإعدادات، الحساب والمساعدة.",
                icon = Icons.Rounded.GridView
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("ابحث عن قسم أو إعداد") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FoxGold,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )

            MenuGroupCard("المحادثات والمتابعة", filter(followUpItems))
            MenuGroupCard("إعدادات المساعد", filter(assistantItems))
            MenuGroupCard("الحساب والإدارة", filter(accountItems))
            MenuGroupCard("المساعدة", filter(helpItems))

            Box(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MenuGroupCard(title: String, items: List<MenuEntry>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        GlassCard(contentPadding = PaddingValues(vertical = 4.dp)) {
            items.forEachIndexed { index, entry ->
                val tagMod = if (entry.testTag != null) Modifier.testTag(entry.testTag) else Modifier
                Row(
                    modifier = tagMod
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = entry.onClick)
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = FoxGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = entry.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (entry.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(entry.badgeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = entry.badgeCount.coerceAtMost(99).toString(),
                                color = if (entry.badgeColor == FoxGold) ObsidianVoid else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}
