package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.BotDialect
import com.example.data.model.CustomerConversation
import com.example.data.model.StoreProfile
import com.example.data.model.UserAccount
import com.example.data.repository.formatTimestampAr
import com.example.ui.components.FoxgenTextField
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.theme.FoxEmerald
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxGoldDeep
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianVoid

@Composable
private fun SubScreenTopRow(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("subscreen_back_button")) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "رجوع",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun DraftsQueueScreen(
    conversations: List<CustomerConversation>,
    isSending: Boolean,
    onApproveDraft: (CustomerConversation, String) -> Unit,
    onDiscardDraft: (CustomerConversation) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val drafts = conversations.filter { it.hasPendingDraft }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubScreenTopRow("المسودات بانتظار الموافقة", onBack)

            if (drafts.isEmpty()) {
                GlassCard(contentPadding = PaddingValues(28.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Drafts, contentDescription = null, tint = FoxViolet, modifier = Modifier.size(38.dp))
                        Text("ما في مسودات معلّقة حالياً", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "عند اختيار وضع «مسودة» سيجهز البوت الرد هون لتراجعه وترسله بضغطة واحدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                drafts.forEach { conv ->
                    var edited by rememberSaveable(conv.id, conv.pendingDraftText) { mutableStateOf(conv.pendingDraftText) }
                    GlassCard(accentGlow = true, contentPadding = PaddingValues(16.dp)) {
                        Text(
                            text = "الزبون: ${conv.customerName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = FoxGold
                        )
                        Text(
                            text = "آخر رسالة: ${conv.lastMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = edited,
                            onValueChange = { edited = it },
                            label = { Text("نص الرد المقترح (قابل للتعديل)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onDiscardDraft(conv) },
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, FoxRose.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FoxRose)
                            ) {
                                Text("تجاهل")
                            }
                            OutlinedButton(
                                onClick = { onApproveDraft(conv, edited) },
                                enabled = !isSending && edited.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = FoxGold,
                                    contentColor = ObsidianVoid
                                ),
                                border = null
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("موافقة وإرسال", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyAccountScreen(
    account: UserAccount?,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onRequestSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isDark = account?.useDarkTheme ?: LocalIsDarkTheme.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SubScreenTopRow("حسابي", onBack)

            // User Profile Header Card
            GlassCard(accentGlow = true, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(FoxGoldDeep, FoxGold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = account?.initialLetter ?: "ف",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ObsidianVoid
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account?.displayName?.ifBlank { "صاحب المتجر" } ?: "صاحب المتجر",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = account?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "عضو منذ ${formatTimestampAr(account?.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FoxGold
                        )
                    }
                }
            }

            // Appearance Toggle: غامق / فاتح
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        contentDescription = null,
                        tint = FoxGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "المظهر",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeOptionPill(
                            label = "غامق",
                            selected = isDark,
                            onClick = { onToggleDarkTheme(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_dark_button")
                        )
                        ThemeOptionPill(
                            label = "فاتح",
                            selected = !isDark,
                            onClick = { onToggleDarkTheme(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_light_button")
                        )
                    }
                }
            }

            // Account Actions Card
            GlassCard(contentPadding = PaddingValues(vertical = 4.dp, horizontal = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenNotifications)
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = FoxGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("إعدادات الإشعارات", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("تنبيهات التحويلات والمسودات الجديدة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = FoxLavender)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الأمان وكلمة السر", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("حسابك محمي عبر تسجيل دخول Google الآمن ولا يتطلب كلمة سر محلية داخل التطبيق.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onRequestSignOut)
                        .padding(vertical = 14.dp)
                        .testTag("account_sign_out_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = FoxRose)
                    Text(
                        text = "تسجيل خروج",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = FoxRose
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(FoxGoldDeep, FoxGold)))
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (selected) ObsidianVoid else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun NotificationsSettingsScreen(
    account: UserAccount?,
    onSavePrefs: (handoffs: Boolean, drafts: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var handoffs by rememberSaveable(account?.notifyHandoffs) { mutableStateOf(account?.notifyHandoffs ?: true) }
    var drafts by rememberSaveable(account?.notifyDrafts) { mutableStateOf(account?.notifyDrafts ?: true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SubScreenTopRow("إعدادات الإشعارات", onBack)
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تنبيهات التحويلات", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("إشعار فوري عند تحويل محادثة زبون إليك", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = handoffs,
                        onCheckedChange = {
                            handoffs = it
                            onSavePrefs(it, drafts)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = FoxEmerald)
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("تنبيهات المسودات", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("إشعار عند تجهيز رد بانتظار موافقتك", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = drafts,
                        onCheckedChange = {
                            drafts = it
                            onSavePrefs(handoffs, it)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = FoxEmerald)
                    )
                }
            }
        }
    }
}

@Composable
fun GettingStartedGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val steps = listOf(
        "1. فعّل باقتك" to "انتقل إلى القائمة ← الاشتراك، وأدخل كود التفعيل الذي حصلت عليه (شهر بـ 20\$ أو 3 أشهر بـ 50\$).",
        "2. عبّي معلومات متجرك" to "من تبويب البوت ← معلومات البوت، أضف الاسم، الخدمات والأسعار، الدفع، الدوام وطريقة التسليم.",
        "3. علّم البوت أسلوبك" to "من تبويب البوت ← علّمه، ارفع ملف نصي أو الصق محادثات قديمة ليستخلصها الذكاء الاصطناعي.",
        "4. جرّبه قبل التشغيل" to "افتح شات «جرّبه» واسأله أسئلة حقيقية وأسئلة خارج المعلومات لتتأكد من التزامه وتحويله الصحيح.",
        "5. اربط تلجرام واختر الوضع" to "من تبويب القنوات، الصق توكن @BotFather أو فعّل Telegram Business، ثم اختر تلقائي أو مسودة من الرئيسية."
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubScreenTopRow("دليل البداية السريع", onBack)
            steps.forEach { (title, body) ->
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = FoxGold, modifier = Modifier.size(20.dp))
                        Column {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreInfoEditorScreen(
    store: StoreProfile?,
    isSaving: Boolean,
    onSaveStore: (String, String, String, String, String, String, BotDialect) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var storeName by rememberSaveable { mutableStateOf("") }
    var services by rememberSaveable { mutableStateOf("") }
    var payments by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf("") }
    var delivery by rememberSaveable { mutableStateOf("") }
    var rules by rememberSaveable { mutableStateOf("") }
    var dialectKey by rememberSaveable { mutableStateOf(BotDialect.LEVANTINE.key) }
    var hydrated by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(store) {
        if (store != null && !hydrated) {
            storeName = store.storeName
            services = store.servicesAndPrices
            payments = store.paymentMethods
            hours = store.workingHours
            delivery = store.deliveryMethod
            rules = store.botRulesAndNotes
            dialectKey = store.dialect
            hydrated = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SubScreenTopRow("معلومات المتجر والأسعار", onBack)

            GlassCard(accentGlow = true, contentPadding = PaddingValues(18.dp)) {
                FoxgenTextField(storeName, { if (it.length <= 120) storeName = it }, "اسم المتجر *", "مثال: متجر فوكس للإلكترونيات", leadingIcon = Icons.Rounded.Storefront)
                Spacer(modifier = Modifier.height(10.dp))
                FoxgenTextField(services, { if (it.length <= 4000) services = it }, "الخدمات والأسعار *", "اكتب كل خدمة وسعرها بسطر...", leadingIcon = Icons.AutoMirrored.Rounded.ReceiptLong, singleLine = false, minLines = 4, maxLines = 8)
                Spacer(modifier = Modifier.height(10.dp))
                FoxgenTextField(payments, { if (it.length <= 1500) payments = it }, "طرق الدفع", "كاش عند الاستلام، تحويل، شام كاش...", leadingIcon = Icons.Rounded.Payments, singleLine = false, minLines = 2)
                Spacer(modifier = Modifier.height(10.dp))
                FoxgenTextField(hours, { if (it.length <= 800) hours = it }, "أوقات الدوام", "يومياً من 10 صباحاً حتى 10 مساءً", leadingIcon = Icons.Rounded.AccessTime)
                Spacer(modifier = Modifier.height(10.dp))
                FoxgenTextField(delivery, { if (it.length <= 1500) delivery = it }, "طريقة التسليم والتوصيل", "شحن لجميع المحافظات خلال 24-48 ساعة", leadingIcon = Icons.Rounded.LocalShipping, singleLine = false, minLines = 2)
                Spacer(modifier = Modifier.height(10.dp))
                FoxgenTextField(rules, { if (it.length <= 3000) rules = it }, "ملاحظات وقواعد البوت", "ممنوع اختراع أسعار أو خصومات غير مذكورة...", leadingIcon = Icons.Rounded.Psychology, singleLine = false, minLines = 3)
                Spacer(modifier = Modifier.height(12.dp))
                Text("لهجة الرد", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotDialect.entries.forEach { d ->
                        val selected = d.key == dialectKey
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { dialectKey = d.key },
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) FoxGoldContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) FoxGold else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = d.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) FoxGoldBright else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                GoldGradientButton(
                    text = "حفظ وتحديث عقل البوت",
                    icon = Icons.Rounded.Save,
                    isLoading = isSaving,
                    testTag = "save_store_info_button",
                    onClick = {
                        onSaveStore(storeName, services, payments, hours, delivery, rules, BotDialect.fromKey(dialectKey))
                    }
                )
            }
        }
    }
}
