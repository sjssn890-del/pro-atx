package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActivationCode
import com.example.data.model.SHARED_TELEGRAM_BUSINESS_BOT
import com.example.data.model.SharedBotEventLog
import com.example.data.model.SharedBotSecret
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserAccount
import com.example.data.repository.formatExpiryDateAr
import com.example.data.repository.formatTimestampAr
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassBorderViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminScreen(
    users: List<UserAccount>,
    stores: List<StoreProfile>,
    codes: List<ActivationCode>,
    isGenerating: Boolean,
    latestGeneratedCodes: List<String>,
    onGenerateCodes: (SubscriptionPlan, Int) -> Unit,
    onDeleteUnusedCode: (String) -> Unit,
    onGrantPlanDays: (UserAccount, SubscriptionPlan) -> Unit,
    onRevokeSubscription: (UserAccount) -> Unit,
    sharedBotSecret: SharedBotSecret?,
    isSharedBotBusy: Boolean,
    isSharedBotPolling: Boolean,
    sharedBotLogs: List<SharedBotEventLog>,
    onSaveSharedBotToken: (String) -> Unit,
    onRegisterSharedWebhook: (String) -> Unit,
    onRemoveSharedWebhook: () -> Unit,
    onStartSharedPolling: () -> Unit,
    onStopSharedPolling: () -> Unit,
    onCopyToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var selectedPlanId by rememberSaveable { mutableStateOf(SubscriptionPlan.MONTHLY_20.id) }
    var selectedCount by rememberSaveable { mutableIntStateOf(1) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = subscribers, 1 = unused, 2 = used
    var sharedTokenInput by rememberSaveable { mutableStateOf("") }
    var sharedWebhookInput by rememberSaveable { mutableStateOf("") }
    var showToken by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(sharedBotSecret?.botToken) {
        if (sharedTokenInput.isBlank() && !sharedBotSecret?.botToken.isNullOrBlank()) {
            sharedTokenInput = sharedBotSecret.botToken
        }
    }
    LaunchedEffect(sharedBotSecret?.webhookUrl) {
        if (sharedWebhookInput.isBlank() && !sharedBotSecret?.webhookUrl.isNullOrBlank()) {
            sharedWebhookInput = sharedBotSecret.webhookUrl
        }
    }

    val unusedCodes = codes.filter { !it.used }
    val usedCodes = codes.filter { it.used }
    val activeSubscribersCount = users.count { it.hasActiveSubscription() }
    val linkedBusinessStoresCount = stores.count { it.businessLinked }
    val hasSharedToken = !sharedBotSecret?.botToken.isNullOrBlank()
    val hasSharedWebhook = !sharedBotSecret?.webhookUrl.isNullOrBlank()
    val storesByUid = stores.associateBy { it.userId.ifBlank { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // KPI Summary Row
        item(key = "admin_kpis") {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(
                    title = "لوحة الأدمن",
                    subtitle = "توليد أكواد التفعيل ومتابعة جميع المشتركين وحالاتهم.",
                    icon = Icons.Rounded.AdminPanelSettings
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiCard("المشتركين", users.size.toString(), FoxLavender, Modifier.weight(1f))
                    AdminKpiCard("نشط الآن", activeSubscribersCount.toString(), FoxEmerald, Modifier.weight(1f))
                    AdminKpiCard("أكواد متاحة", unusedCodes.size.toString(), FoxGold, Modifier.weight(1f))
                    AdminKpiCard("مستخدمة", usedCodes.size.toString(), FoxViolet, Modifier.weight(1f))
                }
            }
        }

        // Shared @foxgen_pro_2027_bot Management Card
        item(key = "admin_shared_telegram_bot") {
            GlassCard(
                modifier = Modifier.widthIn(max = 680.dp),
                accentGlow = isSharedBotPolling || hasSharedWebhook,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Business,
                            contentDescription = null,
                            tint = Color(0xFF29B6F6),
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "البوت المشترك Telegram Business",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "@$SHARED_TELEGRAM_BUSINESS_BOT • $linkedBusinessStoresCount متجر مربوط",
                                    fontFamily = SpaceGroteskFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FoxGold
                                )
                            }
                        }
                    }
                    StatusPill(
                        label = when {
                            isSharedBotPolling -> "يستمع"
                            hasSharedWebhook -> "Webhook"
                            hasSharedToken -> "جاهز"
                            else -> "بلا توكن"
                        },
                        active = isSharedBotPolling || hasSharedWebhook
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ألصق توكن @$SHARED_TELEGRAM_BUSINESS_BOT هنا فقط (محفوظ بصلاحية الأدمن فقط ولا يدخل في كود التطبيق). يستقبل روابط ?start=CODE وbusiness_message ويرد من معلومات كل متجر على حدة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = sharedTokenInput,
                        onValueChange = { sharedTokenInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_shared_bot_token_input"),
                        label = { Text("Shared Bot Token") },
                        placeholder = { Text("123456789:AAH...") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showToken) "إخفاء التوكن" else "إظهار التوكن"
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                GoldGradientButton(
                    text = if (hasSharedToken) "تحديث وحفظ توكن البوت المشترك" else "تحقق وحفظ توكن البوت المشترك",
                    icon = Icons.Rounded.Key,
                    enabled = sharedTokenInput.isNotBlank(),
                    isLoading = isSharedBotBusy,
                    testTag = "admin_save_shared_bot_token_button",
                    onClick = { onSaveSharedBotToken(sharedTokenInput) }
                )

                if (hasSharedToken) {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!hasSharedWebhook) {
                        if (isSharedBotPolling) {
                            OutlinedButton(
                                onClick = onStopSharedPolling,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FoxRose),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إيقاف استماع البوت المشترك")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onStartSharedPolling,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_start_shared_polling_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FoxEmerald),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxEmerald)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تشغيل الاستماع المباشر (business_message)")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = sharedWebhookInput,
                            onValueChange = { sharedWebhookInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("24/7 Webhook URL (اختياري)") },
                            placeholder = { Text("https://your-server.com/telegram/webhook") },
                            leadingIcon = { Icon(Icons.Rounded.Webhook, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onRegisterSharedWebhook(sharedWebhookInput) },
                            enabled = !isSharedBotBusy && sharedWebhookInput.startsWith("https://"),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("تفعيل Webhook")
                        }
                        if (hasSharedWebhook) {
                            OutlinedButton(
                                onClick = onRemoveSharedWebhook,
                                enabled = !isSharedBotBusy,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إلغاء")
                            }
                        }
                    }
                }

                if (sharedBotLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "آخر أحداث البوت المشترك:",
                        style = MaterialTheme.typography.labelMedium,
                        color = FoxLavender
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    sharedBotLogs.take(6).forEach { log ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(log.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                Text(log.outcome, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = FoxGoldBright)
                            }
                        }
                    }
                }
            }
        }

        // Code Generator Card
        item(key = "admin_generator") {
            GlassCard(
                modifier = Modifier.widthIn(max = 680.dp),
                accentGlow = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                SectionHeader(
                    title = "توليد أكواد تفعيل جديدة",
                    subtitle = "اختر الباقة والعدد ثم انسخ الكود وأرسله لصاحب المتجر.",
                    icon = Icons.Rounded.Key
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SubscriptionPlan.paidPlans.forEach { plan ->
                        val selected = selectedPlanId == plan.id
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedPlanId = plan.id }
                                .testTag("admin_plan_${plan.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) FoxGoldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.2.dp,
                                if (selected) FoxGold else GlassBorderLight
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = plan.titleAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurface
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "\$${plan.priceUsd} • ${plan.durationDays}d",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) FoxGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "العدد:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(1, 3, 5).forEach { count ->
                        val selected = selectedCount == count
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCount = count },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) FoxVioletContainer else ObsidianVoid.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, if (selected) FoxViolet else GlassBorderLight)
                        ) {
                            Text(
                                text = "$count",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) FoxLavender else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                GoldGradientButton(
                    text = "توليد $selectedCount كود تفعيل",
                    icon = Icons.Rounded.AddCircle,
                    isLoading = isGenerating,
                    testTag = "generate_codes_button",
                    onClick = {
                        onGenerateCodes(SubscriptionPlan.fromId(selectedPlanId), selectedCount)
                    }
                )

                if (latestGeneratedCodes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "آخر أكواد تم توليدها (اضغط للنسخ):",
                        style = MaterialTheme.typography.labelMedium,
                        color = FoxEmerald
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    latestGeneratedCodes.forEach { code ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    clipboard.setText(AnnotatedString(code))
                                    onCopyToast("تم نسخ الكود: $code")
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianVoid.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, FoxEmerald.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = code,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = FoxGoldBright
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "نسخ الكود",
                                    tint = FoxGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Tabs
        item(key = "admin_tabs") {
            Row(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminTabPill(
                    label = "المشتركون (${users.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                AdminTabPill(
                    label = "غير مستخدمة (${unusedCodes.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                AdminTabPill(
                    label = "مستخدمة (${usedCodes.size})",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Content List
        when (selectedTab) {
            0 -> {
                if (users.isEmpty()) {
                    item(key = "empty_users") {
                        AdminEmptyCard(Icons.Rounded.Group, "لا يوجد مشتركون مسجلون بعد.")
                    }
                } else {
                    items(users, key = { "user_${it.userId.ifBlank { it.id }}" }) { user ->
                        val uid = user.userId.ifBlank { user.id }
                        val store = storesByUid[uid]
                        val active = user.hasActiveSubscription()
                        GlassCard(
                            modifier = Modifier.widthIn(max = 680.dp),
                            borderColor = if (active) FoxEmerald.copy(alpha = 0.45f) else GlassBorderLight,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { "صاحب متجر" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = user.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!store?.storeName.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Storefront,
                                                contentDescription = null,
                                                tint = FoxGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = store.storeName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = FoxGoldBright
                                            )
                                        }
                                    }
                                }
                                StatusPill(
                                    label = if (active) "فعّال (${user.remainingDays()}ي)" else "منتهي",
                                    active = active
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ينتهي: ${formatExpiryDateAr(user.subscriptionExpiresAtMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = user.parsedPlan.shortTitleAr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FoxLavender
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onGrantPlanDays(user, SubscriptionPlan.MONTHLY_20) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GlassBorderGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxGoldBright)
                                ) {
                                    Text("+ شهر", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onGrantPlanDays(user, SubscriptionPlan.QUARTERLY_50) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GlassBorderViolet),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxLavender)
                                ) {
                                    Text("+ 3 أشهر", style = MaterialTheme.typography.labelMedium)
                                }
                                if (active) {
                                    IconButton(onClick = { onRevokeSubscription(user) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PauseCircle,
                                            contentDescription = "إيقاف اشتراك المستخدم",
                                            tint = FoxRose
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (unusedCodes.isEmpty()) {
                    item(key = "empty_unused") {
                        AdminEmptyCard(Icons.Rounded.Key, "لا توجد أكواد غير مستخدمة حالياً.")
                    }
                } else {
                    items(unusedCodes, key = { "unused_${it.code.ifBlank { it.id }}" }) { item ->
                        CodeListRow(
                            code = item,
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.code))
                                onCopyToast("تم نسخ الكود: ${item.code}")
                            },
                            onDelete = { onDeleteUnusedCode(item.code.ifBlank { item.id }) }
                        )
                    }
                }
            }

            else -> {
                if (usedCodes.isEmpty()) {
                    item(key = "empty_used") {
                        AdminEmptyCard(Icons.Rounded.Key, "لم يُستخدم أي كود تفعيل بعد.")
                    }
                } else {
                    items(usedCodes, key = { "used_${it.code.ifBlank { it.id }}" }) { item ->
                        CodeListRow(
                            code = item,
                            onCopy = {
                                clipboard.setText(AnnotatedString(item.code))
                                onCopyToast("تم نسخ الكود: ${item.code}")
                            },
                            onDelete = null
                        )
                    }
                }
            }
        }

        item(key = "admin_bottom_spacer") {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CodeListRow(
    code: ActivationCode,
    onCopy: () -> Unit,
    onDelete: (() -> Unit)?
) {
    GlassCard(
        modifier = Modifier.widthIn(max = 680.dp),
        borderColor = if (code.used) GlassBorderLight else GlassBorderGold.copy(alpha = 0.5f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = code.code,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = if (code.used) MaterialTheme.colorScheme.onSurfaceVariant else FoxGoldBright
                    )
                }
                Text(
                    text = "${code.parsedPlan.titleAr} • \$${code.priceUsd} (${code.durationDays} يوم)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (code.used) {
                    Text(
                        text = "استخدمه: ${code.redeemedByEmail ?: "—"} • ${formatTimestampAr(code.redeemedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FoxLavender
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ كود التفعيل",
                        tint = FoxGold
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف الكود غير المستخدم",
                            tint = FoxRose
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) FoxGoldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) FoxGold else GlassBorderLight)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    GlassCard(
        modifier = Modifier.widthIn(max = 680.dp),
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = FoxViolet, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
