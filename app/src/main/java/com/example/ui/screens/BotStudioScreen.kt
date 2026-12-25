package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BotDialect
import com.example.data.model.KnowledgeItem
import com.example.data.model.KnowledgeSourceType
import com.example.data.model.ReplyMode
import com.example.data.model.StoreProfile
import com.example.ui.components.FoxgenTextField
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.ReplyModeSegmentedPicker
import com.example.ui.components.SectionHeader
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianVoid

@Composable
fun BotStudioScreen(
    store: StoreProfile?,
    knowledge: List<KnowledgeItem>,
    isSaving: Boolean,
    isTrainingBusy: Boolean,
    openTeachImmediately: Boolean = false,
    onConsumeOpenTeach: () -> Unit = {},
    onSelectReplyMode: (ReplyMode) -> Unit,
    onSavePersonality: (String, BotDialect, String, () -> Unit) -> Unit,
    onAddKnowledge: (String, String, KnowledgeSourceType, () -> Unit) -> Unit,
    onSummarizeKnowledge: (String, String, KnowledgeSourceType, () -> Unit) -> Unit,
    onDeleteKnowledge: (String) -> Unit,
    onToggleFeature: (String, Boolean) -> Unit,
    onOpenTestChat: () -> Unit,
    onOpenStoreInfo: () -> Unit,
    onOpenChannels: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    var showPersonalityDialog by rememberSaveable { mutableStateOf(false) }
    var showTeachDialog by rememberSaveable { mutableStateOf(false) }

    if (openTeachImmediately && !showTeachDialog) {
        showTeachDialog = true
        onConsumeOpenTeach()
    }

    if (showPersonalityDialog) {
        PersonalityDialog(
            store = store,
            isSaving = isSaving,
            onDismiss = { showPersonalityDialog = false },
            onSave = { botName, dialect, rules ->
                onSavePersonality(botName, dialect, rules) { showPersonalityDialog = false }
            }
        )
    }

    if (showTeachDialog) {
        TeachBotDialog(
            knowledge = knowledge,
            isBusy = isTrainingBusy,
            onDismiss = { showTeachDialog = false },
            onSaveDirect = { title, content, source ->
                onAddKnowledge(title, content, source) {}
            },
            onSummarizeAndSave = { title, raw, source ->
                onSummarizeKnowledge(title, raw, source) {}
            },
            onDelete = onDeleteKnowledge
        )
    }

    val replyMode = store?.parsedReplyMode ?: ReplyMode.AUTO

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
                title = "البوت",
                subtitle = store?.botName?.ifBlank { "مساعد FOXGEN" } ?: "مساعد FOXGEN",
                icon = Icons.Rounded.SmartToy
            )

            // 3 Top Square Cards: شخصيته / علّمه / جرّبه
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BotActionSquare(
                    title = "شخصيته",
                    subtitle = "اسمه وتعليماته",
                    icon = Icons.Rounded.PersonOutline,
                    highlighted = false,
                    onClick = { showPersonalityDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bot_card_personality")
                )
                BotActionSquare(
                    title = "علّمه",
                    subtitle = "ملف أو نص",
                    icon = Icons.Rounded.AutoAwesome,
                    highlighted = true,
                    onClick = { showTeachDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bot_card_teach")
                )
                BotActionSquare(
                    title = "جرّبه",
                    subtitle = "احكي معه",
                    icon = Icons.Rounded.Forum,
                    highlighted = false,
                    onClick = onOpenTestChat,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bot_card_test")
                )
            }

            // Reply Mode Card
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "وضع الرد",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = replyMode.labelAr,
                        style = MaterialTheme.typography.labelMedium,
                        color = FoxGold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                ReplyModeSegmentedPicker(
                    selectedMode = replyMode,
                    onSelectMode = onSelectReplyMode
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = replyMode.descriptionAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Grouped Navigation Card
            GlassCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                BotQuickRow(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "معلومات البوت",
                    subtitle = "قواعد المتجر والخدمات والأسعار (${store?.filledInfoCount() ?: 0}/6)",
                    onClick = onOpenStoreInfo,
                    modifier = Modifier.testTag("bot_row_store_info")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                BotQuickRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "قاعدة المعرفة (علّمه)",
                    subtitle = "${knowledge.size} معلومة مضافة لتدريب البوت",
                    onClick = { showTeachDialog = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                BotQuickRow(
                    icon = Icons.Rounded.Link,
                    title = "الربط والقنوات",
                    subtitle = if (store?.telegramConnected == true) "مربوط مع @${store.telegramBotUsername}" else "اربط حساب تلجرام أو راجع واتساب",
                    onClick = onOpenChannels
                )
            }

            // Reply Settings Toggles
            Text(
                text = "إعدادات الرد",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            GlassCard(contentPadding = PaddingValues(vertical = 6.dp, horizontal = 14.dp)) {
                BotToggleRow(
                    icon = Icons.Rounded.Payments,
                    title = "إظهار الأسعار",
                    subtitle = "البوت بيقول أسعار متجرك المحددة للزبون",
                    checked = store?.showPrices ?: true,
                    onCheckedChange = { onToggleFeature("showPrices", it) },
                    isDark = isDark
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                BotToggleRow(
                    icon = Icons.Rounded.Mic,
                    title = "فهم الرسائل الصوتية",
                    subtitle = "تُفعّل في المرحلة القادمة عبر خادم التحويل الصوتي",
                    checked = store?.understandVoice ?: false,
                    onCheckedChange = { onToggleFeature("understandVoice", it) },
                    isDark = isDark
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                BotToggleRow(
                    icon = Icons.Rounded.Image,
                    title = "فهم الصور",
                    subtitle = "تحليل صور المنتجات المرسلة من الزباين (قريباً)",
                    checked = store?.understandImages ?: false,
                    onCheckedChange = { onToggleFeature("understandImages", it) },
                    isDark = isDark
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun BotActionSquare(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val bg = when {
        highlighted && isDark -> Color.White
        highlighted -> FoxGold
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = if (highlighted) ObsidianVoid else MaterialTheme.colorScheme.onSurface
    val subFg = if (highlighted) ObsidianVoid.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = if (highlighted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = fg,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = subFg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BotQuickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = FoxGold,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BotToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    isDark: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) FoxEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) ObsidianVoid else Color.White,
                checkedTrackColor = FoxEmerald
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalityDialog(
    store: StoreProfile?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, BotDialect, String) -> Unit
) {
    var botName by rememberSaveable(store?.botName) { mutableStateOf(store?.botName ?: "مساعد FOXGEN") }
    var dialectKey by rememberSaveable(store?.dialect) { mutableStateOf(store?.dialect ?: BotDialect.LEVANTINE.key) }
    var rules by rememberSaveable(store?.botRulesAndNotes) { mutableStateOf(store?.botRulesAndNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("شخصية البوت وأسلوبه", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FoxgenTextField(
                    value = botName,
                    onValueChange = { if (it.length <= 80) botName = it },
                    label = "اسم المساعد",
                    placeholder = "مثال: مساعد متجر فوكس"
                )
                Text(
                    text = "لهجة الرد",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BotDialect.entries.forEach { d ->
                        val selected = d.key == dialectKey
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { dialectKey = d.key },
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) FoxGoldContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) FoxGold else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = d.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                FoxgenTextField(
                    value = rules,
                    onValueChange = { if (it.length <= 3000) rules = it },
                    label = "تعليمات وقواعد البوت",
                    placeholder = "مثال: رحّب باسم المتجر، لا تعطي خصم بدون موافقة...",
                    singleLine = false,
                    minLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = { onSave(botName, BotDialect.fromKey(dialectKey), rules) }
            ) {
                Text("حفظ", color = FoxGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun TeachBotDialog(
    knowledge: List<KnowledgeItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveDirect: (String, String, KnowledgeSourceType) -> Unit,
    onSummarizeAndSave: (String, String, KnowledgeSourceType) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var sourceKey by rememberSaveable { mutableStateOf(KnowledgeSourceType.TEXT.key) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                if (text.isNotBlank()) {
                    content = text.take(7500)
                    sourceKey = KnowledgeSourceType.FILE.key
                    if (title.isBlank()) title = "ملف تدريب مرفوع"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("علّم البوت معلومات جديدة", color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KnowledgeSourceType.entries.forEach { src ->
                        val selected = src.key == sourceKey
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sourceKey = src.key },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) FoxGoldContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) FoxGold else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = src.labelAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        filePickerLauncher.launch(arrayOf("text/plain", "application/json", "text/csv", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استيراد ملف نصي أو محادثات (TXT / JSON)")
                }

                FoxgenTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = "عنوان المعلومة",
                    placeholder = "مثال: سياسة التبديل والترجيع"
                )
                FoxgenTextField(
                    value = content,
                    onValueChange = { if (it.length <= 8000) content = it },
                    label = "المحتوى أو المحادثات القديمة",
                    placeholder = "اكتب المعلومة مباشرة أو الصق محادثات سابقة ليستخلصها الذكاء الاصطناعي...",
                    singleLine = false,
                    minLines = 3,
                    maxLines = 6
                )

                GoldGradientButton(
                    text = "استخلاص وحفظ بالذكاء الاصطناعي",
                    icon = Icons.Rounded.AutoAwesome,
                    isLoading = isBusy,
                    enabled = content.isNotBlank(),
                    onClick = {
                        val src = KnowledgeSourceType.fromKey(sourceKey)
                        onSummarizeAndSave(title.ifBlank { src.labelAr }, content, src)
                        title = ""
                        content = ""
                    }
                )
                OutlinedButton(
                    onClick = {
                        val src = KnowledgeSourceType.fromKey(sourceKey)
                        onSaveDirect(title.ifBlank { src.labelAr }, content, src)
                        title = ""
                        content = ""
                    },
                    enabled = !isBusy && content.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ مباشر بدون تعديل")
                }

                if (knowledge.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "المعلومات المحفوظة (${knowledge.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = FoxGold
                    )
                    knowledge.forEach { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.parsedSource.labelAr} • ${item.content.take(70)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف المعلومة", tint = FoxRose)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = FoxGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}
