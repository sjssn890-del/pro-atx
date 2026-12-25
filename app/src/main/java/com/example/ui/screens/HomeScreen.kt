package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConversationStatus
import com.example.data.model.CustomerConversation
import com.example.data.model.KnowledgeItem
import com.example.data.model.ReplyMode
import com.example.data.model.StoreProfile
import com.example.data.model.UserAccount
import com.example.ui.components.GlassCard
import com.example.ui.components.ReplyModeSegmentedPicker
import com.example.ui.theme.FoxAmber
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldDeep
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily

private data class OnboardingStep(
    val title: String,
    val subtitle: String,
    val actionLabel: String,
    val done: Boolean,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    account: UserAccount?,
    store: StoreProfile?,
    knowledge: List<KnowledgeItem>,
    conversations: List<CustomerConversation>,
    isLivePolling: Boolean,
    onTogglePower: (Boolean) -> Unit,
    onSelectReplyMode: (ReplyMode) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMyAccount: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenChannels: () -> Unit,
    onOpenStoreInfo: () -> Unit,
    onOpenTeach: () -> Unit,
    onOpenTestChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val hasActiveSub = account?.hasActiveSubscription() == true
    val replyMode = store?.parsedReplyMode ?: ReplyMode.AUTO
    val botActive = hasActiveSub && store?.telegramConnected == true && replyMode != ReplyMode.PAUSED &&
        (store.telegramBotActive || isLivePolling)

    val dayAgoMs = System.currentTimeMillis() - 86_400_000L
    val messages24h = conversations.count { it.lastMessageAtMs >= dayAgoMs }
    val replies24h = (store?.totalRepliesCount ?: 0L).toInt()
    val learnedCount = knowledge.size + (store?.filledInfoCount() ?: 0)
    val handoffCount = conversations.count { it.parsedStatus == ConversationStatus.HANDOFF }
    val draftCount = conversations.count { it.hasPendingDraft }
    val alertCount = handoffCount + draftCount

    val onboardingSteps = listOf(
        OnboardingStep(
            title = "فعّل باقة الاشتراك",
            subtitle = "افتح ربط تلجرام والردود التلقائية بكود التفعيل.",
            actionLabel = "الاشتراك",
            done = hasActiveSub,
            onClick = onOpenSubscription
        ),
        OnboardingStep(
            title = "أضف معلومات متجرك",
            subtitle = "الاسم، الخدمات، الأسعار، الدفع وأوقات الدوام.",
            actionLabel = "عبّيها",
            done = store?.hasStoreInfo == true,
            onClick = onOpenStoreInfo
        ),
        OnboardingStep(
            title = "علّمه من محادثاتك أو ملفاتك",
            subtitle = "ارفع نصاً أو محادثات قديمة ليستوعب أسلوبك.",
            actionLabel = "علّمه",
            done = knowledge.isNotEmpty(),
            onClick = onOpenTeach
        ),
        OnboardingStep(
            title = "جرّب البوت قبل التشغيل",
            subtitle = "اختبره كأنك زبون حقيقي وتأكد من التزامه بالقواعد.",
            actionLabel = "جرّبه",
            done = (store?.totalRepliesCount ?: 0L) > 0L,
            onClick = onOpenTestChat
        ),
        OnboardingStep(
            title = "اربط قناة تلجرام",
            subtitle = "اربط حسابك عبر @BotFather أو Telegram Business.",
            actionLabel = "اربط",
            done = store?.telegramConnected == true,
            onClick = onOpenChannels
        )
    )
    val completedSteps = onboardingSteps.count { it.done }
    val nextPendingStep = onboardingSteps.firstOrNull { !it.done }

    val statusDotColor = when {
        !hasActiveSub -> FoxAmber
        botActive -> FoxEmerald
        else -> FoxRose
    }
    val statusTitle = when {
        !hasActiveSub -> "بحاجة لاشتراك"
        botActive -> "شغّال (${replyMode.labelAr})"
        else -> "موقّف"
    }
    val statusSubtitle = when {
        !hasActiveSub -> "راجع الاشتراك لتفعيل الردود التلقائية وربط القنوات"
        store?.telegramConnected != true -> "اربط قناة تلجرام لبدء استقبال رسائل الزباين"
        botActive -> "المساعد يستقبل الرسائل الآن وفق وضع «${replyMode.labelAr}»"
        else -> "اضغط زر التشغيل لاستئناف الرد على الزباين"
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
            // Greeting Row (avatar + bell + welcome)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "لوحة المساعد",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "أهلين، ${account?.firstName ?: "صاحب المتجر"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Notification Bell with badge
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .clickable(onClick = onOpenNotifications)
                            .testTag("home_notifications_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (alertCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                            contentDescription = "الإشعارات والتحويلات",
                            tint = if (alertCount > 0) FoxGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(FoxRose),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (alertCount > 9) "9+" else alertCount.toString(),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Avatar Initial
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(FoxGoldDeep, FoxGold)))
                            .clickable(onClick = onOpenMyAccount)
                            .testTag("home_avatar_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account?.initialLetter ?: "ف",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ObsidianVoid
                        )
                    }
                }
            }

            // Hero Bot Status Card with Power Toggle + 3-way Reply Mode Picker
            GlassCard(
                accentGlow = hasActiveSub && botActive,
                borderColor = statusDotColor.copy(alpha = 0.4f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                            Text(
                                text = "حالة المساعد",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Power Toggle Circle
                    Surface(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (!hasActiveSub) {
                                    onOpenSubscription()
                                } else {
                                    onTogglePower(!botActive)
                                }
                            }
                            .testTag("home_power_toggle"),
                        shape = CircleShape,
                        color = when {
                            botActive -> FoxGoldBright
                            isDark -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (botActive) "إيقاف البوت" else "تشغيل البوت",
                                tint = if (botActive || isDark) ObsidianVoid else Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ReplyModeSegmentedPicker(
                    selectedMode = replyMode,
                    onSelectMode = onSelectReplyMode
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = replyMode.descriptionAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (replyMode == ReplyMode.DRAFT) FoxLavender else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3-Column Metrics Card
            GlassCard(contentPadding = PaddingValues(vertical = 16.dp, horizontal = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    HomeStatColumn(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        value = replies24h.toString(),
                        label = "ردود آخر ٢٤ س",
                        accent = FoxGold,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    HomeStatColumn(
                        icon = Icons.Rounded.Forum,
                        value = messages24h.toString(),
                        label = "رسائل آخر ٢٤ س",
                        accent = FoxViolet,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .height(52.dp)
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    HomeStatColumn(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        value = learnedCount.toString(),
                        label = "معلومات متعلّمها",
                        accent = FoxEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Alerts & Notification Shortcut Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenNotifications)
                    .testTag("home_alerts_shortcut"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (alertCount > 0) FoxGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(FoxVioletContainer.copy(alpha = if (isDark) 0.7f else 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (alertCount > 0) FoxGoldBright else FoxViolet,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (alertCount > 0) "لديك $alertCount تنبيه جديد للمتابعة" else "إشعارات التحويلات والمسودات",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (alertCount > 0) {
                                "$handoffCount محادثة محوّلة • $draftCount مسودة بانتظار موافقتك"
                            } else {
                                "تحكّم بتنبيهات الزباين اللي بدهم تدخلك المباشر"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Getting Started Progress Card ("خطوات البداية")
            GlassCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "خطوات البداية",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$completedSteps من ${onboardingSteps.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = FoxGold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { completedSteps.toFloat() / onboardingSteps.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50.dp)),
                    color = FoxGold,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                if (nextPendingStep != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { nextPendingStep.onClick() }
                            .testTag("home_next_step_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color.White else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, FoxGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nextPendingStep.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ObsidianVoid
                                )
                                Text(
                                    text = nextPendingStep.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ObsidianVoid.copy(alpha = 0.72f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = nextPendingStep.actionLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = FoxGoldDeep
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = null,
                                    tint = FoxGoldDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = FoxEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ممتاز! أكملت جميع خطوات الإعداد وبوتك جاهز بالكامل.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = FoxEmerald
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    onboardingSteps.forEach { step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { step.onClick() }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (step.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (step.done) FoxEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (step.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (!step.done) {
                                Text(
                                    text = step.actionLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = FoxGold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HomeStatColumn(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = value,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
