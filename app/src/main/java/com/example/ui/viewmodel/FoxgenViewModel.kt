package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FoxgenBotBrain
import com.example.data.model.BotDialect
import com.example.data.model.ConversationMessage
import com.example.data.model.ConversationStatus
import com.example.data.model.CustomerConversation
import com.example.data.model.KnowledgeItem
import com.example.data.model.KnowledgeSourceType
import com.example.data.model.LiveTelegramLog
import com.example.data.model.ReplyMode
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.TelegramLinkType
import com.example.data.model.TelegramSecret
import com.example.data.model.TestChatMessage
import com.example.data.model.UiLoadState
import com.example.data.model.UserAccount
import com.example.data.remote.TelegramBotClient
import com.example.data.repository.FoxgenRepository
import com.example.firebase.formatArabicFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "FoxgenViewModel"

class FoxgenViewModel(
    private val user: FirebaseUser,
    private val repository: FoxgenRepository,
    pendingDisplayName: String = "",
    pendingStoreName: String = "",
    private val botBrain: FoxgenBotBrain = FoxgenBotBrain(),
    private val telegramClient: TelegramBotClient = TelegramBotClient()
) : ViewModel() {

    private val uid = user.uid

    val userAccountState: StateFlow<UiLoadState<UserAccount?>> = repository.observeUserAccount(uid)
        .map<UserAccount?, UiLoadState<UserAccount?>> { UiLoadState.Success(it) }
        .catch { error -> emit(UiLoadState.Error(mapFsError(error))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val storeState: StateFlow<UiLoadState<StoreProfile?>> = repository.observeStore(uid)
        .map<StoreProfile?, UiLoadState<StoreProfile?>> { UiLoadState.Success(it) }
        .catch { error -> emit(UiLoadState.Error(mapFsError(error))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val telegramSecretState: StateFlow<TelegramSecret?> = repository.observeTelegramSecret(uid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(TAG, "Failed to observe telegram secret", fsErr ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val knowledgeState: StateFlow<UiLoadState<List<KnowledgeItem>>> = repository.observeKnowledge(uid)
        .map<List<KnowledgeItem>, UiLoadState<List<KnowledgeItem>>> { UiLoadState.Success(it) }
        .catch { error -> emit(UiLoadState.Error(mapFsError(error))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val conversationsState: StateFlow<UiLoadState<List<CustomerConversation>>> = repository.observeConversations(uid)
        .map<List<CustomerConversation>, UiLoadState<List<CustomerConversation>>> { UiLoadState.Success(it) }
        .catch { error -> emit(UiLoadState.Error(mapFsError(error))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val testChatsState: StateFlow<UiLoadState<List<TestChatMessage>>> = repository.observeTestChats(uid)
        .map<List<TestChatMessage>, UiLoadState<List<TestChatMessage>>> { UiLoadState.Success(it) }
        .catch { error -> emit(UiLoadState.Error(mapFsError(error))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    private val _isSavingStore = MutableStateFlow(false)
    val isSavingStore: StateFlow<Boolean> = _isSavingStore.asStateFlow()

    private val _isTrainingBusy = MutableStateFlow(false)
    val isTrainingBusy: StateFlow<Boolean> = _isTrainingBusy.asStateFlow()

    private val _isSendingOwnerReply = MutableStateFlow(false)
    val isSendingOwnerReply: StateFlow<Boolean> = _isSendingOwnerReply.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating: StateFlow<Boolean> = _isChatGenerating.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _lastTestHandoffHint = MutableStateFlow(false)
    val lastTestHandoffHint: StateFlow<Boolean> = _lastTestHandoffHint.asStateFlow()

    private val _isTelegramBusy = MutableStateFlow(false)
    val isTelegramBusy: StateFlow<Boolean> = _isTelegramBusy.asStateFlow()

    private val _isLivePollingRunning = MutableStateFlow(false)
    val isLivePollingRunning: StateFlow<Boolean> = _isLivePollingRunning.asStateFlow()

    private val _liveTelegramLogs = MutableStateFlow<List<LiveTelegramLog>>(emptyList())
    val liveTelegramLogs: StateFlow<List<LiveTelegramLog>> = _liveTelegramLogs.asStateFlow()

    private val _isRedeemingCode = MutableStateFlow(false)
    val isRedeemingCode: StateFlow<Boolean> = _isRedeemingCode.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<Pair<Boolean, String>?>(null)
    val feedbackBanner: StateFlow<Pair<Boolean, String>?> = _feedbackBanner.asStateFlow()

    private var pollingJob: Job? = null

    init {
        viewModelScope.launch {
            val res = repository.ensureUserAccount(
                user = user,
                pendingDisplayName = pendingDisplayName,
                pendingStoreName = pendingStoreName
            )
            if (res.isFailure) {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
        viewModelScope.launch {
            userAccountState.collect { state ->
                val account = (state as? UiLoadState.Success)?.data
                if (account != null && !account.hasActiveSubscription() && pollingJob?.isActive == true) {
                    stopLivePolling()
                    repository.setTelegramBotActive(false)
                    showError("انتهت صلاحية الاشتراك، تم إيقاف البوت عن الرد تلقائياً.")
                }
            }
        }
    }

    private fun mapFsError(error: Throwable): String {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return formatArabicFirestoreError(fsErr ?: error)
    }

    fun observeConversationMessages(convId: String): Flow<List<ConversationMessage>> =
        repository.observeConversationMessages(uid, convId)

    fun clearFeedback() {
        _feedbackBanner.value = null
    }

    fun clearChatError() {
        _chatError.value = null
    }

    private fun showSuccess(msg: String) {
        _feedbackBanner.value = true to msg
    }

    private fun showError(msg: String) {
        _feedbackBanner.value = false to msg
    }

    // --- User Preferences ---
    fun updateThemeMode(darkTheme: Boolean) {
        viewModelScope.launch {
            val res = repository.updateUserTheme(darkTheme)
            if (res.isFailure) {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            } else {
                showSuccess(if (darkTheme) "تم تفعيل المظهر الغامق الفاخر." else "تم تفعيل المظهر الفاتح.")
            }
        }
    }

    fun updateNotificationPrefs(handoffs: Boolean, drafts: Boolean) {
        viewModelScope.launch {
            val res = repository.updateNotificationPrefs(handoffs, drafts)
            if (res.isSuccess) {
                showSuccess("تم حفظ إعدادات الإشعارات بنجاح.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    // --- Store Info & Bot Studio ---
    fun saveStoreInfo(
        storeName: String,
        servicesAndPrices: String,
        paymentMethods: String,
        workingHours: String,
        deliveryMethod: String,
        botRulesAndNotes: String,
        dialect: BotDialect
    ) {
        if (storeName.isBlank()) {
            showError("يرجى كتابة اسم المتجر أولاً.")
            return
        }
        if (servicesAndPrices.isBlank()) {
            showError("يرجى إضافة خدمة واحدة وسعرها على الأقل حتى يتمكن البوت من الإجابة.")
            return
        }
        viewModelScope.launch {
            _isSavingStore.value = true
            val res = repository.saveStoreInfo(
                storeName = storeName,
                servicesAndPrices = servicesAndPrices,
                paymentMethods = paymentMethods,
                workingHours = workingHours,
                deliveryMethod = deliveryMethod,
                botRulesAndNotes = botRulesAndNotes,
                dialect = dialect
            )
            _isSavingStore.value = false
            if (res.isSuccess) {
                showSuccess("تم حفظ معلومات المتجر وتحديث عقل البوت بنجاح.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun saveBotPersonality(
        botName: String,
        dialect: BotDialect,
        botRulesAndNotes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSavingStore.value = true
            val res = repository.saveBotPersonality(botName, dialect, botRulesAndNotes)
            _isSavingStore.value = false
            if (res.isSuccess) {
                showSuccess("تم حفظ شخصية البوت وأسلوب كلامه.")
                onDone()
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun setReplyMode(mode: ReplyMode) {
        val account = (userAccountState.value as? UiLoadState.Success)?.data
        if (mode != ReplyMode.PAUSED && account?.hasActiveSubscription() != true) {
            showError("فعّل اشتراكك أولاً لتشغيل وضع «${mode.labelAr}».")
            return
        }
        viewModelScope.launch {
            val res = repository.updateReplyMode(mode)
            if (res.isSuccess) {
                if (mode == ReplyMode.PAUSED) {
                    stopLivePolling()
                }
                showSuccess("تم تغيير وضع الرد إلى: ${mode.labelAr}")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun toggleBotFeature(field: String, value: Boolean) {
        viewModelScope.launch {
            val res = repository.updateBotFeatureToggle(field, value)
            if (res.isFailure) {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    // --- Knowledge Base ("علّمه") ---
    fun addKnowledgeItem(
        title: String,
        content: String,
        sourceType: KnowledgeSourceType,
        onDone: () -> Unit = {}
    ) {
        if (title.isBlank() || content.isBlank()) {
            showError("اكتب عنوان المعلومة والمحتوى قبل الحفظ.")
            return
        }
        viewModelScope.launch {
            _isTrainingBusy.value = true
            val res = repository.addKnowledgeItem(title, content, sourceType)
            _isTrainingBusy.value = false
            if (res.isSuccess) {
                showSuccess("تم تعليم البوت المعلومة الجديدة بنجاح.")
                onDone()
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun summarizeAndSaveKnowledge(
        title: String,
        rawText: String,
        sourceType: KnowledgeSourceType,
        onDone: () -> Unit = {}
    ) {
        if (rawText.isBlank()) {
            showError("أضف نصاً أو محادثات قديمة ليتم تلخيصها.")
            return
        }
        viewModelScope.launch {
            _isTrainingBusy.value = true
            val finalTitle = title.trim().ifBlank { sourceType.labelAr }
            try {
                val summary = botBrain.summarizeTrainingText(rawText)
                val res = repository.addKnowledgeItem(finalTitle, summary, sourceType)
                if (res.isSuccess) {
                    showSuccess("تم استخلاص الأسئلة والسياسات وحفظها في ذاكرة البوت!")
                    onDone()
                } else {
                    showError(formatArabicFirestoreError(res.exceptionOrNull()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI summarize failed", e)
                showError(e.localizedMessage?.takeIf { it.isNotBlank() } ?: "تعذّر تلخيص المحتوى بالذكاء الاصطناعي، جرّب الحفظ المباشر.")
            } finally {
                _isTrainingBusy.value = false
            }
        }
    }

    fun deleteKnowledgeItem(itemId: String) {
        viewModelScope.launch {
            val res = repository.deleteKnowledgeItem(itemId)
            if (res.isSuccess) {
                showSuccess("تم حذف المعلومة من ذاكرة البوت.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    // --- Conversations, Drafts & Handoffs ---
    fun sendManualOwnerReply(conv: CustomerConversation, rawText: String, onSent: () -> Unit = {}) {
        val text = rawText.trim()
        if (text.isBlank() || _isSendingOwnerReply.value) return
        val convId = conv.id.ifBlank { return }
        val token = telegramSecretState.value?.botToken.orEmpty()

        viewModelScope.launch {
            _isSendingOwnerReply.value = true
            if (conv.channel == "telegram" && conv.telegramChatId != 0L && token.isNotBlank()) {
                val tgRes = telegramClient.sendMessage(token, conv.telegramChatId, text)
                if (tgRes.isFailure) {
                    _isSendingOwnerReply.value = false
                    showError("تعذّر إرسال الرد على تلجرام: ${tgRes.exceptionOrNull()?.message.orEmpty()}")
                    return@launch
                }
            }
            val saveRes = repository.appendConversationMessageAndUpdate(
                convId = convId,
                sender = "owner",
                text = text,
                pauseBot = true,
                status = ConversationStatus.OPEN,
                handoffReason = "",
                clearDraft = conv.hasPendingDraft
            )
            _isSendingOwnerReply.value = false
            if (saveRes.isSuccess) {
                showSuccess("تم إرسال ردّك وإيقاف البوت تلقائياً بهذه المحادثة.")
                onSent()
            } else {
                showError(formatArabicFirestoreError(saveRes.exceptionOrNull()))
            }
        }
    }

    fun approveAndSendDraft(conv: CustomerConversation, editedText: String, onDone: () -> Unit = {}) {
        val text = editedText.trim()
        if (text.isBlank() || _isSendingOwnerReply.value) return
        val convId = conv.id.ifBlank { return }
        val token = telegramSecretState.value?.botToken.orEmpty()

        viewModelScope.launch {
            _isSendingOwnerReply.value = true
            if (conv.channel == "telegram" && conv.telegramChatId != 0L) {
                if (token.isBlank()) {
                    _isSendingOwnerReply.value = false
                    showError("اربط توكن تلجرام أولاً لإرسال المسودة للزبون.")
                    return@launch
                }
                val tgRes = telegramClient.sendMessage(token, conv.telegramChatId, text)
                if (tgRes.isFailure) {
                    _isSendingOwnerReply.value = false
                    showError("فشل إرسال المسودة على تلجرام: ${tgRes.exceptionOrNull()?.message.orEmpty()}")
                    return@launch
                }
            }
            val res = repository.appendConversationMessageAndUpdate(
                convId = convId,
                sender = "bot",
                text = text,
                status = if (conv.parsedStatus == ConversationStatus.HANDOFF) ConversationStatus.OPEN else conv.parsedStatus,
                handoffReason = if (conv.parsedStatus == ConversationStatus.HANDOFF) "" else null,
                clearDraft = true
            )
            if (res.isSuccess) {
                repository.incrementRepliesCount()
                showSuccess("تمت الموافقة وإرسال الرد للزبون بنجاح.")
                onDone()
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
            _isSendingOwnerReply.value = false
        }
    }

    fun discardDraft(conv: CustomerConversation) {
        val convId = conv.id.ifBlank { return }
        viewModelScope.launch {
            val res = repository.discardDraftReply(convId)
            if (res.isSuccess) {
                showSuccess("تم تجاهل المسودة.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun setConversationStatus(
        conv: CustomerConversation,
        status: ConversationStatus,
        botPausedForChat: Boolean,
        handoffReason: String = conv.handoffReason
    ) {
        val convId = conv.id.ifBlank { return }
        viewModelScope.launch {
            val res = repository.updateConversationStatus(convId, status, botPausedForChat, handoffReason)
            if (res.isFailure) {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            } else {
                val note = when {
                    status == ConversationStatus.HANDOFF -> "تم تحويل المحادثة إلى التحويلات."
                    status == ConversationStatus.MUTED -> "تم كتم المحادثة."
                    botPausedForChat -> "تم إيقاف البوت بهذه المحادثة."
                    else -> "تم تفعيل البوت بهذه المحادثة."
                }
                showSuccess(note)
            }
        }
    }

    fun exportConversationsJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.exportConversationsJson()
            if (res.isSuccess) {
                onResult(res.getOrThrow())
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    // --- Test Chat Simulator ---
    fun sendTestMessage(rawMessage: String) {
        val text = rawMessage.trim()
        if (text.isBlank() || _isChatGenerating.value) return
        val store = (storeState.value as? UiLoadState.Success)?.data ?: StoreProfile(userId = uid)
        val knowledge = (knowledgeState.value as? UiLoadState.Success)?.data.orEmpty()
        val history = (testChatsState.value as? UiLoadState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _chatError.value = null
            _lastTestHandoffHint.value = false
            _isChatGenerating.value = true
            _streamingReply.value = ""

            val saveUserRes = repository.addTestChatMessage("customer", text)
            if (saveUserRes.isFailure) {
                _chatError.value = formatArabicFirestoreError(saveUserRes.exceptionOrNull())
                _isChatGenerating.value = false
                return@launch
            }

            try {
                val accumulated = StringBuilder()
                botBrain.streamReply(store, knowledge, history, text).collect { partial ->
                    accumulated.clear()
                    accumulated.append(partial)
                    _streamingReply.value = partial
                }
                val finalReply = accumulated.toString().trim()
                if (finalReply.isNotBlank()) {
                    repository.addTestChatMessage("bot", finalReply)
                    repository.incrementRepliesCount()
                    _lastTestHandoffHint.value = listOf("صاحب المتجر", "حوّل", "تحويل", "رح يرد عليك", "يرد عليك")
                        .any { it in finalReply }
                } else {
                    _chatError.value = "لم يصل رد من النموذج، حاول مجدداً."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatError.value = "انتهت مهلة الاستجابة من الذكاء الاصطناعي، جرّب إرسال الرسالة مجدداً."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI test chat failed", e)
                _chatError.value = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "تعذّر الحصول على رد من الذكاء الاصطناعي."
            } finally {
                _streamingReply.value = ""
                _isChatGenerating.value = false
            }
        }
    }

    fun clearTestChats() {
        viewModelScope.launch {
            val res = repository.clearTestChats()
            if (res.isSuccess) {
                _lastTestHandoffHint.value = false
                showSuccess("تم مسح محادثة التجربة.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    // --- Telegram Connection ---
    fun connectTelegramBot(rawToken: String, linkType: TelegramLinkType = TelegramLinkType.BOTFATHER) {
        val account = (userAccountState.value as? UiLoadState.Success)?.data
        if (account?.hasActiveSubscription() != true) {
            showError("فعّل اشتراكك أولاً لربط حساب تلجرام.")
            return
        }
        val token = rawToken.trim()
        if (token.isBlank()) {
            showError("يرجى لصق توكن البوت من @BotFather.")
            return
        }
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val verifyRes = telegramClient.verifyBot(token)
            if (verifyRes.isFailure) {
                _isTelegramBusy.value = false
                showError(verifyRes.exceptionOrNull()?.message ?: "فشل التحقق من التوكن.")
                return@launch
            }
            val info = verifyRes.getOrThrow()
            val saveRes = repository.saveTelegramConnection(
                botToken = token,
                botUsername = info.username,
                webhookUrl = info.webhookUrl,
                botActive = info.webhookUrl.isNotBlank(),
                linkType = linkType
            )
            _isTelegramBusy.value = false
            if (saveRes.isSuccess) {
                showSuccess("تم ربط @${info.username} (${linkType.labelAr}) بنجاح!")
            } else {
                showError(formatArabicFirestoreError(saveRes.exceptionOrNull()))
            }
        }
    }

    fun registerTelegramWebhook(rawUrl: String) {
        val token = telegramSecretState.value?.botToken.orEmpty()
        if (token.isBlank()) {
            showError("اربط توكن البوت أولاً قبل تسجيل رابط Webhook.")
            return
        }
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            showError("رابط Webhook يجب أن يبدأ بـ https://")
            return
        }
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val whRes = telegramClient.setWebhook(token, cleanUrl)
            if (whRes.isFailure) {
                _isTelegramBusy.value = false
                showError(whRes.exceptionOrNull()?.message ?: "تعذّر تسجيل الـ Webhook.")
                return@launch
            }
            stopLivePolling()
            val saveRes = repository.updateTelegramWebhook(cleanUrl)
            _isTelegramBusy.value = false
            if (saveRes.isSuccess) {
                showSuccess("تم تسجيل رابط الـ Webhook بنجاح في تلجرام.")
            } else {
                showError(formatArabicFirestoreError(saveRes.exceptionOrNull()))
            }
        }
    }

    fun removeTelegramWebhook() {
        val token = telegramSecretState.value?.botToken.orEmpty()
        if (token.isBlank()) return
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val res = telegramClient.deleteWebhook(token)
            if (res.isSuccess) {
                repository.updateTelegramWebhook("")
                showSuccess("تم إلغاء الـ Webhook. يمكنك الآن تشغيل الرد المباشر داخل التطبيق.")
            } else {
                showError(res.exceptionOrNull()?.message ?: "فشل إلغاء الـ Webhook.")
            }
            _isTelegramBusy.value = false
        }
    }

    fun disconnectTelegramBot() {
        viewModelScope.launch {
            _isTelegramBusy.value = true
            stopLivePolling()
            val token = telegramSecretState.value?.botToken.orEmpty()
            if (token.isNotBlank()) {
                telegramClient.deleteWebhook(token)
            }
            val res = repository.disconnectTelegram()
            _isTelegramBusy.value = false
            if (res.isSuccess) {
                showSuccess("تم فصل حساب تلجرام وإزالة التوكن بأمان.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun ensureBusinessLinkCode(onReady: (String) -> Unit) {
        val account = (userAccountState.value as? UiLoadState.Success)?.data
        if (account?.hasActiveSubscription() != true) {
            showError("فعّل اشتراكك أولاً لربط حساب Telegram Business.")
            return
        }
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val res = repository.getOrCreateBusinessLinkCode()
            _isTelegramBusy.value = false
            if (res.isSuccess) {
                onReady(res.getOrThrow())
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun disconnectTelegramBusiness() {
        viewModelScope.launch {
            _isTelegramBusy.value = true
            val res = repository.disconnectTelegramBusiness()
            _isTelegramBusy.value = false
            if (res.isSuccess) {
                showSuccess("تم فصل ربط Telegram Business من لوحة التحكم.")
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun toggleBotActive(desiredActive: Boolean) {
        val account = (userAccountState.value as? UiLoadState.Success)?.data
        val store = (storeState.value as? UiLoadState.Success)?.data
        if (desiredActive) {
            if (account == null || !account.hasActiveSubscription()) {
                showError("اشتراكك غير فعّال أو منتهي. فعّل كود اشتراك أولاً لتشغيل البوت.")
                return
            }
            if (store?.telegramConnected != true) {
                showError("اربط حساب تلجرام أولاً من تبويب «القنوات».")
                return
            }
            if (!store.hasStoreInfo) {
                showError("أكمل اسم المتجر والخدمات والأسعار من «البوت ← معلومات البوت» أولاً.")
                return
            }
        }
        viewModelScope.launch {
            val res = repository.setTelegramBotActive(desiredActive)
            if (res.isSuccess) {
                if (desiredActive) {
                    showSuccess("البوت الآن في حالة تشغيل وجاهز للرد على الزباين.")
                } else {
                    stopLivePolling()
                    showSuccess("تم إيقاف البوت مؤقتاً.")
                }
            } else {
                showError(formatArabicFirestoreError(res.exceptionOrNull()))
            }
        }
    }

    fun startLivePolling() {
        val account = (userAccountState.value as? UiLoadState.Success)?.data
        val store = (storeState.value as? UiLoadState.Success)?.data
        val token = telegramSecretState.value?.botToken.orEmpty()

        if (account == null || !account.hasActiveSubscription()) {
            showError("لا يمكن تشغيل الرد المباشر لأن الاشتراك منتهي أو غير مفعّل.")
            return
        }
        if (token.isBlank() || store?.telegramConnected != true) {
            showError("اربط حساب تلجرام أولاً.")
            return
        }
        if (store.telegramWebhookUrl.isNotBlank()) {
            showError("الحساب مربوط بـ Webhook حالياً. ألغِ Webhook لتشغيل الاستماع المباشر.")
            return
        }
        if (pollingJob?.isActive == true) return

        _isLivePollingRunning.value = true
        viewModelScope.launch {
            if (store.parsedReplyMode == ReplyMode.PAUSED) {
                repository.updateReplyMode(ReplyMode.AUTO)
            } else {
                repository.setTelegramBotActive(true)
            }
        }

        pollingJob = viewModelScope.launch {
            var nextOffset = store.telegramLastUpdateId.let { if (it > 0L) it + 1L else 0L }
            try {
                while (isActive) {
                    val latestAccount = (userAccountState.value as? UiLoadState.Success)?.data
                    val latestStore = (storeState.value as? UiLoadState.Success)?.data
                    val latestKnowledge = (knowledgeState.value as? UiLoadState.Success)?.data.orEmpty()
                    val latestConvs = (conversationsState.value as? UiLoadState.Success)?.data.orEmpty()

                    if (latestAccount == null || !latestAccount.hasActiveSubscription()) {
                        repository.setTelegramBotActive(false)
                        showError("انتهى اشتراكك — توقف البوت عن الرد التلقائي.")
                        break
                    }
                    if (latestStore == null) {
                        delay(2_000L)
                        continue
                    }

                    val updatesRes = telegramClient.getUpdates(token, nextOffset)
                    if (updatesRes.isFailure) {
                        val msg = updatesRes.exceptionOrNull()?.message.orEmpty()
                        if ("Webhook" in msg || "Unauthorized" in msg) {
                            showError(msg)
                            break
                        }
                        delay(4_000L)
                        continue
                    }

                    val updates = updatesRes.getOrDefault(emptyList())
                    for (update in updates) {
                        nextOffset = maxOf(nextOffset, update.updateId + 1L)
                        val convIdRes = repository.recordIncomingTelegramMessage(
                            chatId = update.chatId,
                            customerName = update.senderName,
                            customerHandle = update.senderHandle,
                            text = update.text
                        )
                        val convId = convIdRes.getOrNull() ?: continue
                        val existingConv = latestConvs.firstOrNull { it.id == convId }

                        if (latestStore.parsedReplyMode == ReplyMode.PAUSED ||
                            existingConv?.botPausedForChat == true ||
                            existingConv?.parsedStatus == ConversationStatus.MUTED
                        ) {
                            repository.recordTelegramUpdateProcessed(update.updateId, incrementReplies = false)
                            continue
                        }

                        val decision = try {
                            botBrain.evaluateCustomerMessage(latestStore, latestKnowledge, update.text)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "AI evaluate failed", e)
                            null
                        }

                        if (decision == null) {
                            repository.recordTelegramUpdateProcessed(update.updateId, incrementReplies = false)
                            continue
                        }

                        if (latestStore.parsedReplyMode == ReplyMode.DRAFT) {
                            repository.saveDraftReply(
                                convId = convId,
                                draftText = decision.reply,
                                markHandoff = decision.needsHandoff,
                                handoffReason = decision.handoffReason
                            )
                            repository.recordTelegramUpdateProcessed(update.updateId, incrementReplies = false)
                            appendLiveLog(update.senderName, update.text, decision.reply, if (decision.needsHandoff) "مسودة + تحويل" else "مسودة")
                            if (decision.needsHandoff && latestAccount.notifyHandoffs) {
                                showSuccess("تحويل ومسودة جديدة من ${update.senderName}")
                            } else if (latestAccount.notifyDrafts) {
                                showSuccess("مسودة جديدة بانتظار موافقتك من ${update.senderName}")
                            }
                        } else {
                            val sendRes = telegramClient.sendMessage(token, update.chatId, decision.reply)
                            if (sendRes.isSuccess) {
                                repository.appendConversationMessageAndUpdate(
                                    convId = convId,
                                    sender = "bot",
                                    text = decision.reply,
                                    status = if (decision.needsHandoff) ConversationStatus.HANDOFF else null,
                                    handoffReason = if (decision.needsHandoff) decision.handoffReason else null
                                )
                                repository.recordTelegramUpdateProcessed(update.updateId, incrementReplies = true)
                                appendLiveLog(update.senderName, update.text, decision.reply, if (decision.needsHandoff) "تحويل" else "تم الرد")
                                if (decision.needsHandoff && latestAccount.notifyHandoffs) {
                                    showSuccess("تم تحويل محادثة ${update.senderName} إلى «التحويلات»")
                                }
                            }
                        }
                    }
                    delay(1_500L)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isLivePollingRunning.value = false
            }
        }
        showSuccess("بدأ البوت بالاستماع لرسائل تلجرام وفق وضع «${store.parsedReplyMode.labelAr}».")
    }

    private fun appendLiveLog(customerName: String, question: String, reply: String, outcome: String) {
        val entry = LiveTelegramLog(
            id = "${System.currentTimeMillis()}_${customerName.hashCode()}",
            customerName = customerName,
            question = question,
            reply = reply,
            outcome = outcome,
            timestampMs = System.currentTimeMillis()
        )
        _liveTelegramLogs.value = (listOf(entry) + _liveTelegramLogs.value).take(25)
    }

    fun stopLivePolling() {
        pollingJob?.cancel()
        pollingJob = null
        _isLivePollingRunning.value = false
    }

    // --- Subscriptions ---
    fun redeemActivationCode(rawCode: String, onSuccess: (SubscriptionPlan) -> Unit = {}) {
        val code = rawCode.trim()
        if (code.length < 4) {
            showError("أدخل كود التفعيل كاملاً.")
            return
        }
        viewModelScope.launch {
            _isRedeemingCode.value = true
            val res = repository.redeemActivationCode(code)
            _isRedeemingCode.value = false
            if (res.isSuccess) {
                val plan = res.getOrThrow()
                showSuccess("تم تفعيل ${plan.titleAr} بنجاح! البوت الآن جاهز للعمل.")
                onSuccess(plan)
            } else {
                showError(res.exceptionOrNull()?.message ?: "تعذّر تفعيل الكود.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
}
