package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.auth.signOut
import com.example.data.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.model.ConversationStatus
import com.example.data.model.UiLoadState
import com.example.data.model.UserRole
import com.example.data.repository.FoxgenRepository
import com.example.firebase.configureAppCheck
import com.example.ui.components.FeedbackToastBanner
import com.example.ui.components.ObsidianAmbientBackground
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BotStudioScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.ConversationsScreen
import com.example.ui.screens.DraftsQueueScreen
import com.example.ui.screens.GettingStartedGuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.StoreInfoEditorScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TestChatScreen
import com.example.ui.theme.FoxGold
import com.example.ui.theme.FoxGoldBright
import com.example.ui.theme.FoxGoldContainer
import com.example.ui.theme.FoxLavender
import com.example.ui.theme.FoxRose
import com.example.ui.theme.FoxViolet
import com.example.ui.theme.FoxVioletContainer
import com.example.ui.theme.FoxgenReplyTheme
import com.example.ui.theme.GlassBorderGold
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.FoxgenViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

enum class FoxgenTab(
    val route: String,
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("home", "الرئيسية", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    CHANNELS("channels", "القنوات", Icons.Rounded.Podcasts, Icons.Outlined.Podcasts, "nav_channels"),
    CHATS("chats", "المحادثات", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_chats"),
    BOT("bot", "البوت", Icons.Rounded.SmartToy, Icons.Outlined.SmartToy, "nav_bot"),
    MENU("menu", "القائمة", Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_menu")
}

private enum class SubScreen {
    NONE,
    TEST_CHAT,
    STORE_INFO,
    DRAFTS,
    MY_ACCOUNT,
    NOTIFICATIONS,
    SUBSCRIPTION,
    ADMIN,
    GUIDE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var pendingDisplayName by rememberSaveable { mutableStateOf("") }
    var pendingStoreName by rememberSaveable { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        FoxgenReplyTheme(darkTheme = true) {
            AuthScreen(
                onAuthSuccess = { name, store ->
                    pendingDisplayName = name
                    pendingStoreName = store
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        key(user.uid) {
            FoxgenWorkspace(
                user = user,
                pendingDisplayName = pendingDisplayName,
                pendingStoreName = pendingStoreName,
                onSignedOut = {
                    pendingDisplayName = ""
                    pendingStoreName = ""
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun FoxgenWorkspace(
    user: FirebaseUser,
    pendingDisplayName: String,
    pendingStoreName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val repository = remember(context) { FoxgenRepository(context.applicationContext) }

    val mainVm: FoxgenViewModel = viewModel(
        key = "foxgen_${user.uid}",
        factory = viewModelFactory {
            initializer {
                FoxgenViewModel(
                    user = user,
                    repository = repository,
                    pendingDisplayName = pendingDisplayName,
                    pendingStoreName = pendingStoreName
                )
            }
        }
    )

    val accountState by mainVm.userAccountState.collectAsStateWithLifecycle()
    val storeState by mainVm.storeState.collectAsStateWithLifecycle()
    val telegramSecret by mainVm.telegramSecretState.collectAsStateWithLifecycle()
    val knowledgeState by mainVm.knowledgeState.collectAsStateWithLifecycle()
    val conversationsState by mainVm.conversationsState.collectAsStateWithLifecycle()
    val testChatsState by mainVm.testChatsState.collectAsStateWithLifecycle()

    val isSavingStore by mainVm.isSavingStore.collectAsStateWithLifecycle()
    val isTrainingBusy by mainVm.isTrainingBusy.collectAsStateWithLifecycle()
    val isSendingOwnerReply by mainVm.isSendingOwnerReply.collectAsStateWithLifecycle()
    val isChatGenerating by mainVm.isChatGenerating.collectAsStateWithLifecycle()
    val streamingReply by mainVm.streamingReply.collectAsStateWithLifecycle()
    val chatError by mainVm.chatError.collectAsStateWithLifecycle()
    val lastTestHandoffHint by mainVm.lastTestHandoffHint.collectAsStateWithLifecycle()
    val isTelegramBusy by mainVm.isTelegramBusy.collectAsStateWithLifecycle()
    val isLivePolling by mainVm.isLivePollingRunning.collectAsStateWithLifecycle()
    val liveLogs by mainVm.liveTelegramLogs.collectAsStateWithLifecycle()
    val isRedeemingCode by mainVm.isRedeemingCode.collectAsStateWithLifecycle()
    val feedbackBanner by mainVm.feedbackBanner.collectAsStateWithLifecycle()

    val account = (accountState as? UiLoadState.Success)?.data
    val store = (storeState as? UiLoadState.Success)?.data
    val knowledge = (knowledgeState as? UiLoadState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? UiLoadState.Success)?.data.orEmpty()
    val testChats = (testChatsState as? UiLoadState.Success)?.data.orEmpty()

    val isDarkTheme = account?.useDarkTheme ?: true
    val isAdmin = (user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
        user.isEmailVerified) || account?.parsedRole == UserRole.ADMIN

    val handoffCount = conversations.count { it.parsedStatus == ConversationStatus.HANDOFF }
    val draftCount = conversations.count { it.hasPendingDraft }
    val menuBadgeCount = handoffCount + draftCount

    var currentTab by rememberSaveable { mutableStateOf(FoxgenTab.HOME.route) }
    var activeSubScreen by rememberSaveable { mutableStateOf(SubScreen.NONE.name) }
    var chatsInitialFilter by rememberSaveable { mutableIntStateOf(0) }
    var openTeachImmediately by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }
    var copyBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val selectedTab = FoxgenTab.entries.firstOrNull { it.route == currentTab } ?: FoxgenTab.HOME
    val subScreen = SubScreen.entries.firstOrNull { it.name == activeSubScreen } ?: SubScreen.NONE

    BackHandler(enabled = subScreen == SubScreen.NONE && selectedTab != FoxgenTab.HOME) {
        currentTab = FoxgenTab.HOME.route
    }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(3_800L)
            mainVm.clearFeedback()
        }
    }
    LaunchedEffect(copyBanner) {
        if (copyBanner != null) {
            delay(2_800L)
            copyBanner = null
        }
    }

    FoxgenReplyTheme(darkTheme = isDarkTheme) {
        if (showSignOutDialog) {
            AlertDialog(
                onDismissRequest = { showSignOutDialog = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("تسجيل الخروج؟", color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Text(
                        "سيتم إيقاف الرد المباشر مؤقتاً وتسجيل الخروج من حسابك.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showSignOutDialog = false
                            mainVm.stopLivePolling()
                            signOut(credentialManager, scope) {
                                onSignedOut()
                            }
                        }
                    ) {
                        Text("خروج", color = FoxRose, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSignOutDialog = false }) {
                        Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )
        }

        val showBottomNav = subScreen == SubScreen.NONE
        val isDark = LocalIsDarkTheme.current
        val navContainerColor = if (isDark) Color(0xFF0E0F17).copy(alpha = 0.96f) else MaterialTheme.colorScheme.surface

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            ObsidianAmbientBackground {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = navContainerColor,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            FoxgenTab.entries.forEach { tab ->
                                val selected = subScreen == SubScreen.NONE && tab == selectedTab
                                val badge = when (tab) {
                                    FoxgenTab.CHATS -> handoffCount
                                    FoxgenTab.MENU -> menuBadgeCount
                                    else -> 0
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        activeSubScreen = SubScreen.NONE.name
                                        currentTab = tab.route
                                    },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badge > 0) {
                                                    Badge(containerColor = FoxRose) {
                                                        Text(if (badge > 9) "9+" else badge.toString())
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.labelAr
                                            )
                                        }
                                    },
                                    label = { Text(tab.labelAr, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = if (isDark) ObsidianVoid else Color.White,
                                        selectedTextColor = FoxGold,
                                        indicatorColor = if (isDark) Color.White else FoxGold,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Scaffold(
                        modifier = Modifier.weight(1f),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            FoxgenCompactTopBar(
                                roleLabel = if (isAdmin) UserRole.ADMIN.labelAr else UserRole.OWNER.labelAr,
                                isAdmin = isAdmin,
                                onOpenAdmin = { activeSubScreen = SubScreen.ADMIN.name }
                            )
                        },
                        bottomBar = {
                            if (!useRail && showBottomNav) {
                                NavigationBar(
                                    containerColor = navContainerColor,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = 0.dp,
                                    modifier = Modifier
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .border(
                                            BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                                        )
                                ) {
                                    FoxgenTab.entries.forEach { tab ->
                                        val selected = tab == selectedTab
                                        val badge = when (tab) {
                                            FoxgenTab.CHATS -> handoffCount
                                            FoxgenTab.MENU -> menuBadgeCount
                                            else -> 0
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (tab == FoxgenTab.CHATS) chatsInitialFilter = 0
                                                currentTab = tab.route
                                            },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (badge > 0) {
                                                            Badge(containerColor = FoxRose) {
                                                                Text(if (badge > 9) "9+" else badge.toString())
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.labelAr
                                                    )
                                                }
                                            },
                                            label = {
                                                Text(
                                                    text = tab.labelAr,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    maxLines = 1
                                                )
                                            },
                                            modifier = Modifier.testTag(tab.testTag),
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ObsidianVoid,
                                                selectedTextColor = if (isDark) FoxGoldBright else FoxGold,
                                                indicatorColor = if (isDark) Color.White else FoxGold,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when {
                                accountState is UiLoadState.Loading && account == null -> {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CircularProgressIndicator(color = FoxGold)
                                        Spacer(modifier = Modifier.padding(top = 12.dp))
                                        Text(
                                            text = "جارٍ تحميل لوحة التحكم...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                subScreen == SubScreen.TEST_CHAT -> {
                                    TestChatScreen(
                                        store = store,
                                        messages = testChats,
                                        isGenerating = isChatGenerating,
                                        streamingReply = streamingReply,
                                        chatError = chatError,
                                        lastHandoffHint = lastTestHandoffHint,
                                        onSendMessage = { mainVm.sendTestMessage(it) },
                                        onClearChat = { mainVm.clearTestChats() },
                                        onDismissError = { mainVm.clearChatError() },
                                        onBack = { activeSubScreen = SubScreen.NONE.name }
                                    )
                                }

                                subScreen == SubScreen.STORE_INFO -> {
                                    StoreInfoEditorScreen(
                                        store = store,
                                        isSaving = isSavingStore,
                                        onSaveStore = { name, services, pay, hours, delivery, notes, dialect ->
                                            mainVm.saveStoreInfo(name, services, pay, hours, delivery, notes, dialect)
                                        },
                                        onBack = { activeSubScreen = SubScreen.NONE.name }
                                    )
                                }

                                subScreen == SubScreen.DRAFTS -> {
                                    DraftsQueueScreen(
                                        conversations = conversations,
                                        isSending = isSendingOwnerReply,
                                        onApproveDraft = { conv, edited ->
                                            mainVm.approveAndSendDraft(conv, edited)
                                        },
                                        onDiscardDraft = { mainVm.discardDraft(it) },
                                        onBack = { activeSubScreen = SubScreen.NONE.name }
                                    )
                                }

                                subScreen == SubScreen.MY_ACCOUNT -> {
                                    MyAccountScreen(
                                        account = account,
                                        onToggleDarkTheme = { mainVm.updateThemeMode(it) },
                                        onOpenNotifications = { activeSubScreen = SubScreen.NOTIFICATIONS.name },
                                        onRequestSignOut = { showSignOutDialog = true },
                                        onBack = { activeSubScreen = SubScreen.NONE.name }
                                    )
                                }

                                subScreen == SubScreen.NOTIFICATIONS -> {
                                    NotificationsSettingsScreen(
                                        account = account,
                                        onSavePrefs = { h, d -> mainVm.updateNotificationPrefs(h, d) },
                                        onBack = { activeSubScreen = SubScreen.NONE.name }
                                    )
                                }

                                subScreen == SubScreen.SUBSCRIPTION -> {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TextButton(onClick = { activeSubScreen = SubScreen.NONE.name }) {
                                                Text("← رجوع", color = FoxGold)
                                            }
                                        }
                                        SubscriptionScreen(
                                            account = account,
                                            isRedeeming = isRedeemingCode,
                                            onRedeemCode = { code, clear ->
                                                mainVm.redeemActivationCode(code) { clear() }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    BackHandler { activeSubScreen = SubScreen.NONE.name }
                                }

                                subScreen == SubScreen.ADMIN && isAdmin -> {
                                    val adminVm: AdminViewModel = viewModel(
                                        key = "admin_${user.uid}",
                                        factory = viewModelFactory {
                                            initializer {
                                                AdminViewModel(adminUid = user.uid, repository = repository)
                                            }
                                        }
                                    )
                                    val usersState by adminVm.usersState.collectAsStateWithLifecycle()
                                    val storesList by adminVm.storesState.collectAsStateWithLifecycle()
                                    val codesState by adminVm.codesState.collectAsStateWithLifecycle()
                                    val isGenerating by adminVm.isGenerating.collectAsStateWithLifecycle()
                                    val latestCodes by adminVm.latestGeneratedCodes.collectAsStateWithLifecycle()
                                    val sharedBotSecret by adminVm.sharedBotSecretState.collectAsStateWithLifecycle()
                                    val isSharedBotBusy by adminVm.isSharedBotBusy.collectAsStateWithLifecycle()
                                    val isSharedBotPolling by adminVm.isSharedBotPolling.collectAsStateWithLifecycle()
                                    val sharedBotLogs by adminVm.sharedBotLogs.collectAsStateWithLifecycle()
                                    val adminBanner by adminVm.adminBanner.collectAsStateWithLifecycle()

                                    LaunchedEffect(adminBanner) {
                                        if (adminBanner != null) {
                                            delay(3_500L)
                                            adminVm.clearBanner()
                                        }
                                    }

                                    BackHandler { activeSubScreen = SubScreen.NONE.name }
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                                                TextButton(onClick = { activeSubScreen = SubScreen.NONE.name }) {
                                                    Text("← رجوع", color = FoxGold)
                                                }
                                            }
                                            AdminScreen(
                                                users = (usersState as? UiLoadState.Success)?.data.orEmpty(),
                                                stores = storesList,
                                                codes = (codesState as? UiLoadState.Success)?.data.orEmpty(),
                                                isGenerating = isGenerating,
                                                latestGeneratedCodes = latestCodes,
                                                onGenerateCodes = { plan, count -> adminVm.generateCodes(plan, count) },
                                                onDeleteUnusedCode = { adminVm.deleteUnusedCode(it) },
                                                onGrantPlanDays = { u, plan -> adminVm.grantPlanDays(u, plan) },
                                                onRevokeSubscription = { adminVm.revokeSubscription(it) },
                                                sharedBotSecret = sharedBotSecret,
                                                isSharedBotBusy = isSharedBotBusy,
                                                isSharedBotPolling = isSharedBotPolling,
                                                sharedBotLogs = sharedBotLogs,
                                                onSaveSharedBotToken = { adminVm.saveSharedBotToken(it) },
                                                onRegisterSharedWebhook = { adminVm.registerSharedBotWebhook(it) },
                                                onRemoveSharedWebhook = { adminVm.removeSharedBotWebhook() },
                                                onStartSharedPolling = { adminVm.startSharedBotPolling() },
                                                onStopSharedPolling = { adminVm.stopSharedBotPolling() },
                                                onCopyToast = { msg -> copyBanner = true to msg },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        FeedbackToastBanner(
                                            banner = adminBanner,
                                            onDismiss = { adminVm.clearBanner() },
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )
                                    }
                                }

                                subScreen == SubScreen.GUIDE -> {
                                    GettingStartedGuideScreen(onBack = { activeSubScreen = SubScreen.NONE.name })
                                }

                                selectedTab == FoxgenTab.HOME -> {
                                    HomeScreen(
                                        account = account,
                                        store = store,
                                        knowledge = knowledge,
                                        conversations = conversations,
                                        isLivePolling = isLivePolling,
                                        onTogglePower = { mainVm.toggleBotActive(it) },
                                        onSelectReplyMode = { mainVm.setReplyMode(it) },
                                        onOpenNotifications = { activeSubScreen = SubScreen.NOTIFICATIONS.name },
                                        onOpenMyAccount = { activeSubScreen = SubScreen.MY_ACCOUNT.name },
                                        onOpenSubscription = { activeSubScreen = SubScreen.SUBSCRIPTION.name },
                                        onOpenChannels = { currentTab = FoxgenTab.CHANNELS.route },
                                        onOpenStoreInfo = { activeSubScreen = SubScreen.STORE_INFO.name },
                                        onOpenTeach = {
                                            openTeachImmediately = true
                                            currentTab = FoxgenTab.BOT.route
                                        },
                                        onOpenTestChat = { activeSubScreen = SubScreen.TEST_CHAT.name }
                                    )
                                }

                                selectedTab == FoxgenTab.CHANNELS -> {
                                    ChannelsScreen(
                                        account = account,
                                        store = store,
                                        secret = telegramSecret,
                                        isBusy = isTelegramBusy,
                                        isLivePolling = isLivePolling,
                                        liveLogs = liveLogs,
                                        onConnectToken = { token, linkType -> mainVm.connectTelegramBot(token, linkType) },
                                        onRegisterWebhook = { mainVm.registerTelegramWebhook(it) },
                                        onRemoveWebhook = { mainVm.removeTelegramWebhook() },
                                        onDisconnect = { mainVm.disconnectTelegramBot() },
                                        onToggleBotActive = { mainVm.toggleBotActive(it) },
                                        onStartLivePolling = { mainVm.startLivePolling() },
                                        onStopLivePolling = { mainVm.stopLivePolling() },
                                        onRequestBusinessLink = { cb -> mainVm.ensureBusinessLinkCode(cb) },
                                        onDisconnectBusiness = { mainVm.disconnectTelegramBusiness() },
                                        onCopyToast = { msg -> copyBanner = true to msg },
                                        onGoToSubscription = { activeSubScreen = SubScreen.SUBSCRIPTION.name }
                                    )
                                }

                                selectedTab == FoxgenTab.CHATS -> {
                                    ConversationsScreen(
                                        conversations = conversations,
                                        initialFilter = chatsInitialFilter,
                                        isSendingReply = isSendingOwnerReply,
                                        observeMessages = { mainVm.observeConversationMessages(it) },
                                        onSendOwnerReply = { conv, text, clear ->
                                            mainVm.sendManualOwnerReply(conv, text, clear)
                                        },
                                        onApproveDraft = { conv, text, clear ->
                                            mainVm.approveAndSendDraft(conv, text, clear)
                                        },
                                        onDiscardDraft = { mainVm.discardDraft(it) },
                                        onUpdateStatus = { conv, status, paused ->
                                            mainVm.setConversationStatus(conv, status, paused)
                                        },
                                        onGoToChannels = { currentTab = FoxgenTab.CHANNELS.route }
                                    )
                                }

                                selectedTab == FoxgenTab.BOT -> {
                                    BotStudioScreen(
                                        store = store,
                                        knowledge = knowledge,
                                        isSaving = isSavingStore,
                                        isTrainingBusy = isTrainingBusy,
                                        openTeachImmediately = openTeachImmediately,
                                        onConsumeOpenTeach = { openTeachImmediately = false },
                                        onSelectReplyMode = { mainVm.setReplyMode(it) },
                                        onSavePersonality = { name, dialect, rules, done ->
                                            mainVm.saveBotPersonality(name, dialect, rules, done)
                                        },
                                        onAddKnowledge = { title, content, src, done ->
                                            mainVm.addKnowledgeItem(title, content, src, done)
                                        },
                                        onSummarizeKnowledge = { title, raw, src, done ->
                                            mainVm.summarizeAndSaveKnowledge(title, raw, src, done)
                                        },
                                        onDeleteKnowledge = { mainVm.deleteKnowledgeItem(it) },
                                        onToggleFeature = { field, value -> mainVm.toggleBotFeature(field, value) },
                                        onOpenTestChat = { activeSubScreen = SubScreen.TEST_CHAT.name },
                                        onOpenStoreInfo = { activeSubScreen = SubScreen.STORE_INFO.name },
                                        onOpenChannels = { currentTab = FoxgenTab.CHANNELS.route }
                                    )
                                }

                                selectedTab == FoxgenTab.MENU -> {
                                    MenuScreen(
                                        isAdmin = isAdmin,
                                        handoffCount = handoffCount,
                                        draftCount = draftCount,
                                        onOpenConversations = {
                                            chatsInitialFilter = 0
                                            currentTab = FoxgenTab.CHATS.route
                                        },
                                        onOpenHandoffs = {
                                            chatsInitialFilter = 1
                                            currentTab = FoxgenTab.CHATS.route
                                        },
                                        onOpenDrafts = { activeSubScreen = SubScreen.DRAFTS.name },
                                        onOpenNotifications = { activeSubScreen = SubScreen.NOTIFICATIONS.name },
                                        onOpenChannels = { currentTab = FoxgenTab.CHANNELS.route },
                                        onOpenBot = { currentTab = FoxgenTab.BOT.route },
                                        onOpenMyAccount = { activeSubScreen = SubScreen.MY_ACCOUNT.name },
                                        onOpenSubscription = { activeSubScreen = SubScreen.SUBSCRIPTION.name },
                                        onOpenAdmin = { activeSubScreen = SubScreen.ADMIN.name },
                                        onOpenGuide = { activeSubScreen = SubScreen.GUIDE.name },
                                        onExportConversations = { cb -> mainVm.exportConversationsJson(cb) },
                                        onImportChatsText = { title, raw, src ->
                                            mainVm.summarizeAndSaveKnowledge(title, raw, src)
                                        }
                                    )
                                }
                            }

                            FeedbackToastBanner(
                                banner = copyBanner ?: feedbackBanner,
                                onDismiss = {
                                    copyBanner = null
                                    mainVm.clearFeedback()
                                },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FoxgenCompactTopBar(
    roleLabel: String,
    isAdmin: Boolean,
    onOpenAdmin: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_foxgen_pro_head)
    } else null

    Surface(
        color = if (isDark) Color(0xFF0E0F17).copy(alpha = 0.88f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_foxgen_pro_head,
                        contentDescription = "شعار FOXGEN Reply",
                        placeholder = previewPainter,
                        error = previewPainter,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.dp, GlassBorderGold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "FOXGEN Reply",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (isDark) FoxGoldBright else FoxGold
                        )
                    }
                }

                if (isAdmin) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50.dp))
                            .clickable(onClick = onOpenAdmin)
                            .testTag("topbar_admin_button"),
                        shape = RoundedCornerShape(50.dp),
                        color = FoxVioletContainer,
                        border = BorderStroke(1.dp, FoxViolet.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "فتح لوحة الأدمن",
                                tint = FoxGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "لوحة الأدمن",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FoxLavender
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = FoxGoldContainer,
                        border = BorderStroke(1.dp, FoxGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = FoxGoldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
