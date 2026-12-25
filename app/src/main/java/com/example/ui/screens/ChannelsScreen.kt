package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.LiveTelegramLog
import com.example.data.model.SHARED_TELEGRAM_BUSINESS_BOT
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.TelegramLinkType
import com.example.data.model.TelegramSecret
import com.example.data.model.UserAccount
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ChannelsScreen(
    account: UserAccount?,
    store: StoreProfile?,
    secret: TelegramSecret?,
    isBusy: Boolean,
    isLivePolling: Boolean,
    liveLogs: List<LiveTelegramLog>,
    onConnectToken: (String, TelegramLinkType) -> Unit,
    onRegisterWebhook: (String) -> Unit,
    onRemoveWebhook: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleBotActive: (Boolean) -> Unit,
    onStartLivePolling: () -> Unit,
    onStopLivePolling: () -> Unit,
    onRequestBusinessLink: ((String) -> Unit) -> Unit,
    onDisconnectBusiness: () -> Unit,
    onCopyToast: (String) -> Unit,
    onGoToSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val hasActiveSub = account?.hasActiveSubscription() == true
    val plan = if (hasActiveSub) account.parsedPlan else SubscriptionPlan.NONE
    val isBotFatherConnected = store?.telegramConnected == true && !store.telegramBotUsername.isNullOrBlank()
    val isBusinessLinked = store?.businessLinked == true
    val isBusinessReady = store?.isBusinessReady == true
    val isAnyConnected = isBotFatherConnected || isBusinessLinked
    val hasWebhook = !store?.telegramWebhookUrl.isNullOrBlank()
    val botActive = store?.telegramBotActive == true && hasActiveSub

    var showTelegramSetup by rememberSaveable { mutableStateOf(true) }
    var selectedLinkType by rememberSaveable {
        mutableStateOf(
            when {
                isBusinessLinked -> TelegramLinkType.BUSINESS.key
                isBotFatherConnected -> TelegramLinkType.BOTFATHER.key
                else -> store?.parsedTelegramLinkType?.key ?: TelegramLinkType.BUSINESS.key
            }
        )
    }
    var tokenInput by rememberSaveable { mutableStateOf("") }
    var webhookInput by rememberSaveable { mutableStateOf("") }
    var showWhatsappDialog by rememberSaveable { mutableStateOf(false) }
    var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }
    var showDisconnectBusinessDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(secret?.botToken) {
        if (tokenInput.isBlank() && !secret?.botToken.isNullOrBlank()) {
            tokenInput = secret.botToken
        }
    }
    LaunchedEffect(store?.telegramWebhookUrl) {
        if (webhookInput.isBlank() && !store?.telegramWebhookUrl.isNullOrBlank()) {
            webhookInput = store.telegramWebhookUrl
        }
    }
    LaunchedEffect(isAnyConnected) {
        if (isAnyConnected) showTelegramSetup = true
    }

    if (showWhatsappDialog) {
        AlertDialog(
            onDismissRequest = { showWhatsappDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("ربط واتساب (قريباً)", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "ميزة ربط واتساب عبر مسح QR غير متاحة حالياً لأنها تتطلب سيرفراً منفصلاً ووسيط ربط غير رسمي. سنضيفها في المرحلة القادمة، ويمكنك الآن ربط تلجرام والرد على الزباين بالكامل.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showWhatsappDialog = false }) {
                    Text("فهمت", color = FoxGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("فصل حساب تلجرام؟", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "سيتم إيقاف البوت وحذف التوكن المخزن بشكل آمن. يمكنك إعادة ربطه لاحقاً بأي وقت.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        tokenInput = ""
                        webhookInput = ""
                        onDisconnect()
                    }
                ) {
                    Text("فصل الآن", color = FoxRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showDisconnectBusinessDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectBusinessDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("فصل Telegram Business؟", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "سيتم فك ربط حسابك عن @$SHARED_TELEGRAM_BUSINESS_BOT في لوحة التحكم. يمكنك أيضاً إزالته من إعدادات Chatbots في تلجرام.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectBusinessDialog = false
                        onDisconnectBusiness()
                    }
                ) {
                    Text("فصل الآن", color = FoxRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectBusinessDialog = false }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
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
                title = "القنوات",
                subtitle = "اربط حساب تلجرام ليرد البوت من رقمك أو متجرك مباشرة.",
                icon = Icons.Rounded.Podcasts
            )

            // 2 Channel Tiles (Telegram & WhatsApp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChannelTileCard(
                    title = "ربط تلجرام",
                    subtitle = "${if (isAnyConnected) 1 else 0} / ${plan.maxTelegramAccounts} • Business",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    accent = Color(0xFF29B6F6),
                    enabled = hasActiveSub,
                    active = isAnyConnected,
                    onClick = {
                        if (!hasActiveSub) onGoToSubscription() else showTelegramSetup = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("channel_telegram_tile")
                )
                ChannelTileCard(
                    title = "ربط واتساب",
                    subtitle = "0 / ${plan.maxWhatsappAccounts} • قريباً QR",
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    accent = Color(0xFF25D366),
                    enabled = true,
                    active = false,
                    onClick = { showWhatsappDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("channel_whatsapp_tile")
                )
            }

            // Unsubscribed Lock Banner
            if (!hasActiveSub) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onGoToSubscription)
                        .testTag("channels_subscription_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = FoxAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, FoxAmber.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = FoxAmber, modifier = Modifier.size(20.dp))
                        Text(
                            text = "فعّل اشتراكك لتربط حساباتك وتبدأ الردود التلقائية.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = FoxAmber,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "تفعيل",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = FoxGoldBright
                        )
                    }
                }
            }

            // Empty State when no accounts connected and panel collapsed
            if (!isAnyConnected && !showTelegramSetup) {
                GlassCard(contentPadding = PaddingValues(28.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Podcasts,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = "ما في حسابات مربوطة",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "اختار تلجرام من فوق لربط @BotFather أو Telegram Business، والبوت بيرد على زباينك بنفس اللحظة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Telegram Setup & Status Panel
            AnimatedVisibility(visible = showTelegramSetup) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    GlassCard(accentGlow = isAnyConnected, contentPadding = PaddingValues(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    tint = Color(0xFF29B6F6),
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = "إعداد تلجرام",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val subtitleText = when {
                                        selectedLinkType == TelegramLinkType.BUSINESS.key && isBusinessLinked ->
                                            if (!store.businessTelegramUsername.isNullOrBlank()) "@${store.businessTelegramUsername}" else "@$SHARED_TELEGRAM_BUSINESS_BOT"
                                        selectedLinkType == TelegramLinkType.BOTFATHER.key && isBotFatherConnected ->
                                            "@${store.telegramBotUsername}"
                                        else -> "@$SHARED_TELEGRAM_BUSINESS_BOT"
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = subtitleText,
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = FoxGold
                                        )
                                    }
                                }
                            }
                            val statusText = when {
                                selectedLinkType == TelegramLinkType.BUSINESS.key && isBusinessReady -> "مربوط وجاهز"
                                selectedLinkType == TelegramLinkType.BUSINESS.key && isBusinessLinked -> "أكمل Chatbots"
                                selectedLinkType == TelegramLinkType.BUSINESS.key && !store?.businessLinkCode.isNullOrBlank() -> "بانتظار Start"
                                isBotFatherConnected && (botActive || isLivePolling) -> "شغّال"
                                isBotFatherConnected -> "موقّف"
                                else -> "غير مربوط"
                            }
                            StatusPill(
                                label = statusText,
                                active = isBusinessReady || (isBotFatherConnected && (botActive || isLivePolling))
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Link Type Picker: Shared Telegram Business (default) vs @BotFather alternative
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TelegramModeChip(
                                title = "Business",
                                subtitle = "بوت مشترك جاهز",
                                icon = Icons.Rounded.Business,
                                selected = selectedLinkType == TelegramLinkType.BUSINESS.key,
                                onClick = { selectedLinkType = TelegramLinkType.BUSINESS.key },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_business_chip")
                            )
                            TelegramModeChip(
                                title = "@BotFather",
                                subtitle = "خيار بديل خاص",
                                icon = Icons.Rounded.AutoAwesome,
                                selected = selectedLinkType == TelegramLinkType.BOTFATHER.key,
                                onClick = { selectedLinkType = TelegramLinkType.BOTFATHER.key },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_botfather_chip")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (selectedLinkType == TelegramLinkType.BUSINESS.key) {
                            // Telegram Premium notice
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = FoxAmber.copy(alpha = if (LocalIsDarkTheme.current) 0.14f else 0.16f),
                                border = BorderStroke(1.dp, FoxAmber.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkspacePremium,
                                        contentDescription = null,
                                        tint = FoxAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "تنبيه: يتطلب Telegram Premium",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = FoxAmber
                                        )
                                        Text(
                                            text = "الربط عبر Telegram Business يحتاج اشتراك Telegram Premium في حسابك. إذا ما عندك Premium، اختَر الخيار البديل «@BotFather» بالأعلى مجاناً.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Connection Status banner when linked or pending
                            if (isBusinessLinked) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = FoxEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, FoxEmerald.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = FoxEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (isBusinessReady) {
                                                "✅ حسابك مربوط بلوحة التحكم والرد التلقائي جاهز لمتجرك عبر @$SHARED_TELEGRAM_BUSINESS_BOT."
                                            } else {
                                                "✅ انربط حسابك بلوحة التحكم! بقي عليك تنفيذ خطوات Chatbots بالأسفل لتفعيل الردود."
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Primary CTA: "اربط حسابي بتلجرام"
                            GoldGradientButton(
                                text = if (isBusinessLinked) "إعادة فتح البوت @foxgen_pro_2027_bot" else "اربط حسابي بتلجرام",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                enabled = hasActiveSub,
                                isLoading = isBusy,
                                testTag = "link_telegram_business_button",
                                onClick = {
                                    onRequestBusinessLink { code ->
                                        val deepLink = "https://t.me/$SHARED_TELEGRAM_BUSINESS_BOT?start=$code"
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink))
                                            context.startActivity(intent)
                                            onCopyToast("اضغط Start داخل البوت لإتمام الربط.")
                                        } catch (_: ActivityNotFoundException) {
                                            clipboard.setText(AnnotatedString(deepLink))
                                            onCopyToast("تم نسخ رابط الربط: افتحه في تلجرام واضغط Start.")
                                        }
                                    }
                                }
                            )

                            val linkCode = store?.businessLinkCode.orEmpty()
                            if (linkCode.isNotBlank()) {
                                val deepLink = "https://t.me/$SHARED_TELEGRAM_BUSINESS_BOT?start=$linkCode"
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            clipboard.setText(AnnotatedString(deepLink))
                                            onCopyToast("تم نسخ رابط الربط الخاص بحسابك.")
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "كود الربط الخاص بك (عند ضغط Start يرد البوت بالتأكيد):",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = linkCode,
                                                    fontFamily = SpaceGroteskFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = FoxGoldBright
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "نسخ رابط الربط",
                                            tint = FoxGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 5-Step Instructions
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, FoxViolet.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "خطوات الربط في تلجرام (5 خطوات فقط):",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    BusinessStepRow(1, "افتح الإعدادات داخل تطبيق تلجرام.")
                                    BusinessStepRow(2, "ادخل على قسم Telegram Business.")
                                    BusinessStepRow(3, "اضغط على خيار Chatbots.")
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            BusinessStepRow(4, "اكتب اسم البوت المشترك:")
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    clipboard.setText(AnnotatedString("@$SHARED_TELEGRAM_BUSINESS_BOT"))
                                                    onCopyToast("تم نسخ @$SHARED_TELEGRAM_BUSINESS_BOT")
                                                }
                                                .testTag("copy_shared_bot_username"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = FoxGoldContainer,
                                            border = BorderStroke(1.dp, FoxGold.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        text = "@$SHARED_TELEGRAM_BUSINESS_BOT",
                                                        fontFamily = SpaceGroteskFontFamily,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = FoxGoldBright
                                                    )
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "نسخ اسم البوت",
                                                    tint = FoxGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    BusinessStepRow(5, "فعّل خيار «الرد على الرسائل» واختر المحادثات المطلوبة.")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = FoxVioletContainer.copy(alpha = if (LocalIsDarkTheme.current) 0.4f else 0.65f),
                                border = BorderStroke(1.dp, FoxViolet.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = FoxLavender, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "السيرفر يستقبل رسائل business_message من تلجرام، ويعرف متجرك عبر business_connection_id، ويرد من معلومات متجرك فقط وبخصوصية كاملة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (isBusinessLinked) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "تفعيل الردود على Business",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = botActive,
                                        onCheckedChange = onToggleBotActive,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianVoid,
                                            checkedTrackColor = FoxEmerald
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showDisconnectBusinessDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.6f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فصل ربط Telegram Business")
                                }
                            }
                        } else {
                            // Alternative @BotFather personal bot flow
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = FoxVioletContainer.copy(alpha = if (LocalIsDarkTheme.current) 0.5f else 0.7f),
                                border = BorderStroke(1.dp, FoxViolet.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Info, contentDescription = null, tint = FoxLavender, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "خيار بديل بدون Telegram Premium: افتح @BotFather في تلجرام ← اكتب /newbot ← انسخ التوكن والصقه هون. رح يتحقق التطبيق من البوت ويخزّن التوكن بشكل مشفّر ومعزول.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("telegram_token_input"),
                                    label = { Text("Bot Token (@BotFather)") },
                                    placeholder = { Text("123456789:AAH...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FoxGold,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                        cursorColor = FoxGold
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            GoldGradientButton(
                                text = if (isBotFatherConnected) "تحديث التحقق والتوكن" else "تحقق واربط الحساب الآن",
                                icon = Icons.Rounded.Link,
                                enabled = hasActiveSub && tokenInput.isNotBlank(),
                                isLoading = isBusy,
                                testTag = "connect_telegram_button",
                                onClick = {
                                    onConnectToken(tokenInput, TelegramLinkType.BOTFATHER)
                                }
                            )

                            if (isBotFatherConnected) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "تفعيل استقبال الرسائل",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = botActive,
                                        onCheckedChange = onToggleBotActive,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianVoid,
                                            checkedTrackColor = FoxEmerald
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (!hasWebhook) {
                                    if (isLivePolling) {
                                        OutlinedButton(
                                            onClick = onStopLivePolling,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, FoxRose),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                                        ) {
                                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("إيقاف الاستماع المباشر الآن")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onStartLivePolling,
                                            enabled = hasActiveSub,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("start_live_polling_button"),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, FoxEmerald),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxEmerald)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("تشغيل الرد المباشر داخل التطبيق")
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showDisconnectDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("فصل الحساب")
                                    }
                                }
                            }
                        }
                    }

                    // Optional Webhook card (shown for @BotFather personal bot mode)
                    if (selectedLinkType == TelegramLinkType.BOTFATHER.key && isBotFatherConnected) {
                        GlassCard(contentPadding = PaddingValues(16.dp)) {
                            SectionHeader(
                                title = "ربط Webhook خاص (اختياري)",
                                subtitle = "إذا كان لديك سيرفر خارجي يستقبل رسائل تلجرام.",
                                icon = Icons.Rounded.Webhook
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                OutlinedTextField(
                                    value = webhookInput,
                                    onValueChange = { webhookInput = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("HTTPS Webhook URL") },
                                    placeholder = { Text("https://example.com/webhook") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRegisterWebhook(webhookInput) },
                                    enabled = !isBusy && webhookInput.startsWith("https://"),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("تسجيل Webhook")
                                }
                                if (hasWebhook) {
                                    OutlinedButton(
                                        onClick = onRemoveWebhook,
                                        enabled = !isBusy,
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                                    ) {
                                        Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إلغاء")
                                    }
                                }
                            }
                        }
                    }

                    // Live Telegram Activity Log
                    if (liveLogs.isNotEmpty()) {
                        GlassCard(contentPadding = PaddingValues(16.dp)) {
                            Text(
                                text = "سجل التفاعل المباشر (${liveLogs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            liveLogs.take(10).forEach { log ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = log.customerName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = FoxGold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50.dp),
                                                color = if ("تحويل" in log.outcome) FoxRose.copy(alpha = 0.16f) else FoxVioletContainer
                                            ) {
                                                Text(
                                                    text = log.outcome,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if ("تحويل" in log.outcome) FoxRose else FoxLavender,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text("الزبون: ${log.question}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("الرد: ${log.reply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ChannelTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) accent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Icon(
                    imageVector = when {
                        active -> Icons.Rounded.CheckCircle
                        !enabled -> Icons.Rounded.Lock
                        else -> Icons.Rounded.Add
                    },
                    contentDescription = null,
                    tint = if (active) FoxEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TelegramModeChip(
    title: String,
    subtitle: String,
    icon: ImageVector,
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
        border = BorderStroke(1.2.dp, if (selected) FoxGold else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun BusinessStepRow(number: Int, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(FoxGoldContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$number",
                fontFamily = SpaceGroteskFontFamily,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = FoxGoldBright
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
