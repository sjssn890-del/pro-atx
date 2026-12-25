package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.FoxgenBotBrain
import com.example.data.model.ActivationCode
import com.example.data.model.SHARED_TELEGRAM_BUSINESS_BOT
import com.example.data.model.SharedBotEventLog
import com.example.data.model.SharedBotSecret
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UiLoadState
import com.example.data.model.UserAccount
import com.example.data.remote.TelegramBotClient
import com.example.data.repository.FoxgenRepository
import com.example.firebase.formatArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val ADMIN_TAG = "AdminViewModel"

class AdminViewModel(
    private val adminUid: String,
    private val repository: FoxgenRepository,
    private val telegramClient: TelegramBotClient = TelegramBotClient(),
    private val botBrain: FoxgenBotBrain = FoxgenBotBrain()
) : ViewModel() {

    val usersState: StateFlow<UiLoadState<List<UserAccount>>> = repository.observeAllUsers(adminUid)
        .map<List<UserAccount>, UiLoadState<List<UserAccount>>> { UiLoadState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiLoadState.Error(formatArabicFirestoreError(fsErr ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val storesState: StateFlow<List<StoreProfile>> = repository.observeAllStores(adminUid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val codesState: StateFlow<UiLoadState<List<ActivationCode>>> = repository.observeAllActivationCodes(adminUid)
        .map<List<ActivationCode>, UiLoadState<List<ActivationCode>>> { UiLoadState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiLoadState.Error(formatArabicFirestoreError(fsErr ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val sharedBotSecretState: StateFlow<SharedBotSecret?> = repository.observeSharedBotSecret(adminUid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.e(ADMIN_TAG, "Failed to observe shared bot secret", fsErr ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _latestGeneratedCodes = MutableStateFlow<List<String>>(emptyList())
    val latestGeneratedCodes: StateFlow<List<String>> = _latestGeneratedCodes.asStateFlow()

    private val _isSharedBotBusy = MutableStateFlow(false)
    val isSharedBotBusy: StateFlow<Boolean> = _isSharedBotBusy.asStateFlow()

    private val _isSharedBotPolling = MutableStateFlow(false)
    val isSharedBotPolling: StateFlow<Boolean> = _isSharedBotPolling.asStateFlow()

    private val _sharedBotLogs = MutableStateFlow<List<SharedBotEventLog>>(emptyList())
    val sharedBotLogs: StateFlow<List<SharedBotEventLog>> = _sharedBotLogs.asStateFlow()

    private val _adminBanner = MutableStateFlow<Pair<Boolean, String>?>(null)
    val adminBanner: StateFlow<Pair<Boolean, String>?> = _adminBanner.asStateFlow()

    private var sharedPollingJob: Job? = null

    fun clearBanner() {
        _adminBanner.value = null
    }

    fun generateCodes(plan: SubscriptionPlan, count: Int) {
        viewModelScope.launch {
            _isGenerating.value = true
            val res = repository.generateActivationCodes(plan, count)
            _isGenerating.value = false
            if (res.isSuccess) {
                val codes = res.getOrThrow()
                _latestGeneratedCodes.value = codes
                _adminBanner.value = true to "تم توليد ${codes.size} كود لـ ${plan.titleAr} بنجاح."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun deleteUnusedCode(code: String) {
        viewModelScope.launch {
            val res = repository.deleteActivationCode(code)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم حذف الكود $code."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun grantPlanDays(user: UserAccount, plan: SubscriptionPlan) {
        viewModelScope.launch {
            val res = repository.adminToggleUserSubscription(user, plan, plan.durationDays)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم تمديد اشتراك ${user.displayName} (${plan.shortTitleAr})."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun revokeSubscription(user: UserAccount) {
        viewModelScope.launch {
            val res = repository.adminToggleUserSubscription(user, SubscriptionPlan.NONE, 0)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم إيقاف اشتراك ${user.displayName}."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    // --- Shared @foxgen_pro_2027_bot Management ---
    fun saveSharedBotToken(rawToken: String) {
        val token = rawToken.trim()
        if (token.isBlank()) {
            _adminBanner.value = false to "الصق توكن @$SHARED_TELEGRAM_BUSINESS_BOT من @BotFather."
            return
        }
        viewModelScope.launch {
            _isSharedBotBusy.value = true
            val verifyRes = telegramClient.verifyBot(token)
            if (verifyRes.isFailure) {
                _isSharedBotBusy.value = false
                _adminBanner.value = false to (verifyRes.exceptionOrNull()?.message ?: "تعذّر التحقق من التوكن.")
                return@launch
            }
            val info = verifyRes.getOrThrow()
            val saveRes = repository.saveSharedBotSecret(token, info.webhookUrl)
            _isSharedBotBusy.value = false
            if (saveRes.isSuccess) {
                _adminBanner.value = true to "تم حفظ والتحقق من البوت المشترك @${info.username} بأمان."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(saveRes.exceptionOrNull())
            }
        }
    }

    fun registerSharedBotWebhook(rawUrl: String) {
        val token = sharedBotSecretState.value?.botToken.orEmpty()
        if (token.isBlank()) {
            _adminBanner.value = false to "احفظ توكن البوت المشترك أولاً."
            return
        }
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            _adminBanner.value = false to "رابط Webhook يجب أن يبدأ بـ https://"
            return
        }
        viewModelScope.launch {
            _isSharedBotBusy.value = true
            val res = telegramClient.setWebhook(token, cleanUrl)
            if (res.isSuccess) {
                stopSharedBotPolling()
                repository.updateSharedBotWebhookUrl(cleanUrl)
                _adminBanner.value = true to "تم تفعيل Webhook مع business_message بنجاح."
            } else {
                _adminBanner.value = false to (res.exceptionOrNull()?.message ?: "تعذّر تسجيل الـ Webhook.")
            }
            _isSharedBotBusy.value = false
        }
    }

    fun removeSharedBotWebhook() {
        val token = sharedBotSecretState.value?.botToken.orEmpty()
        if (token.isBlank()) return
        viewModelScope.launch {
            _isSharedBotBusy.value = true
            val res = telegramClient.deleteWebhook(token)
            if (res.isSuccess) {
                repository.updateSharedBotWebhookUrl("")
                _adminBanner.value = true to "تم إلغاء Webhook. يمكنك الآن تشغيل الاستماع المباشر."
            } else {
                _adminBanner.value = false to (res.exceptionOrNull()?.message ?: "تعذّر إلغاء Webhook.")
            }
            _isSharedBotBusy.value = false
        }
    }

    fun startSharedBotPolling() {
        val secret = sharedBotSecretState.value
        val token = secret?.botToken.orEmpty()
        if (token.isBlank()) {
            _adminBanner.value = false to "أضف توكن @$SHARED_TELEGRAM_BUSINESS_BOT أولاً."
            return
        }
        if (!secret?.webhookUrl.isNullOrBlank()) {
            _adminBanner.value = false to "ألغِ الـ Webhook أولاً لتشغيل الاستماع المباشر."
            return
        }
        if (sharedPollingJob?.isActive == true) return

        _isSharedBotPolling.value = true
        _adminBanner.value = true to "بدأ الاستماع المباشر لـ @$SHARED_TELEGRAM_BUSINESS_BOT"

        sharedPollingJob = viewModelScope.launch {
            var nextOffset = (secret?.lastUpdateId ?: 0L).let { if (it > 0L) it + 1L else 0L }
            try {
                while (isActive) {
                    val batchRes = telegramClient.getSharedBotUpdates(token, nextOffset)
                    if (batchRes.isFailure) {
                        val msg = batchRes.exceptionOrNull()?.message.orEmpty()
                        if ("Webhook" in msg || "Unauthorized" in msg) {
                            _adminBanner.value = false to msg
                            break
                        }
                        delay(4_000L)
                        continue
                    }

                    val batch = batchRes.getOrThrow()
                    val latestStores = storesState.value

                    // 1) Process business_connection updates
                    for (conn in batch.businessConnections) {
                        val attachRes = repository.attachBusinessConnectionToStore(
                            tgUserId = conn.userId,
                            connectionId = conn.connectionId,
                            enabled = conn.enabled && conn.canReply,
                            tgUsername = conn.username
                        )
                        val matched = attachRes.getOrNull()
                        val storeLabel = matched?.storeName?.ifBlank { "@${conn.username}" } ?: "ID ${conn.userId}"
                        appendSharedLog(
                            label = "ربط Business: $storeLabel",
                            detail = "connection_id: ${conn.connectionId.take(12)}...",
                            outcome = if (conn.enabled && conn.canReply) "مفعّل" else "معطّل"
                        )
                        if (conn.enabled && conn.canReply && matched != null) {
                            telegramClient.sendMessage(
                                token = token,
                                chatId = conn.userChatId,
                                text = "✅ تم تفعيل الرد التلقائي على حسابك في Telegram Business لمتجر «${matched.storeName.ifBlank { "متجرك" }}»."
                            )
                        }
                    }

                    // 2) Process regular /start CODE messages and business_message customer inquiries
                    for (msg in batch.messages) {
                        if (!msg.isBusinessMessage) {
                            val trimmed = msg.text.trim()
                            if (trimmed.startsWith("/start", ignoreCase = true)) {
                                val parts = trimmed.split(Regex("\\s+"))
                                val code = parts.getOrNull(1).orEmpty().trim()
                                if (code.isNotBlank()) {
                                    val linkRes = repository.linkStoreBusinessByCode(
                                        code = code,
                                        tgUserId = msg.fromUserId,
                                        tgUsername = msg.senderHandle
                                    )
                                    val matched = linkRes.getOrNull()
                                    if (matched != null) {
                                        telegramClient.sendMessage(
                                            token = token,
                                            chatId = msg.chatId,
                                            text = "✅ انربط حسابك بلوحة التحكم\n\nالخطوة الأخيرة لتفعيل الردود من حسابك:\n1) الإعدادات\n2) Telegram Business\n3) Chatbots\n4) اكتب @$SHARED_TELEGRAM_BUSINESS_BOT\n5) فعّل «الرد على الرسائل» واختر المحادثات"
                                        )
                                        appendSharedLog(
                                            label = "ربط حساب: ${msg.senderName}",
                                            detail = "كود $code → ${matched.storeName.ifBlank { matched.id }}",
                                            outcome = "تم الربط"
                                        )
                                    } else {
                                        telegramClient.sendMessage(
                                            token = token,
                                            chatId = msg.chatId,
                                            text = "⚠️ كود الربط غير صالح أو غير موجود. اضغط «اربط حسابي بتلجرام» داخل التطبيق وحاول مجدداً."
                                        )
                                        appendSharedLog(
                                            label = "كود غير صالح",
                                            detail = "${msg.senderName}: $code",
                                            outcome = "مرفوض"
                                        )
                                    }
                                } else {
                                    telegramClient.sendMessage(
                                        token = token,
                                        chatId = msg.chatId,
                                        text = "أهلاً بك في FOXGEN Reply! لربط حسابك اضغط زر «اربط حسابي بتلجرام» من شاشة القنوات داخل التطبيق."
                                    )
                                }
                            }
                        } else {
                            val store = latestStores.firstOrNull {
                                it.businessConnectionId == msg.businessConnectionId && it.businessLinked
                            }
                            if (store == null) {
                                appendSharedLog(
                                    label = "رسالة Business غير مرتبطة",
                                    detail = "conn: ${msg.businessConnectionId.take(12)}...",
                                    outcome = "تجاهل"
                                )
                                continue
                            }
                            if (!store.telegramBotActive) {
                                continue
                            }
                            val decision = try {
                                botBrain.evaluateCustomerMessage(store, emptyList(), msg.text)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.e(ADMIN_TAG, "Shared bot AI failed for store ${store.id}", e)
                                null
                            } ?: continue

                            val sendRes = telegramClient.sendMessage(
                                token = token,
                                chatId = msg.chatId,
                                text = decision.reply,
                                businessConnectionId = msg.businessConnectionId
                            )
                            if (sendRes.isSuccess) {
                                repository.incrementStoreRepliesForAdmin(store.userId.ifBlank { store.id })
                                appendSharedLog(
                                    label = "${store.storeName.ifBlank { "متجر" }} ← ${msg.senderName}",
                                    detail = msg.text.take(60),
                                    outcome = if (decision.needsHandoff) "تحويل" else "تم الرد"
                                )
                            }
                        }
                    }

                    if (batch.highestUpdateId >= nextOffset) {
                        nextOffset = batch.highestUpdateId + 1L
                        repository.updateSharedBotLastUpdateId(batch.highestUpdateId)
                    }

                    delay(1_500L)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isSharedBotPolling.value = false
            }
        }
    }

    fun stopSharedBotPolling() {
        sharedPollingJob?.cancel()
        sharedPollingJob = null
        _isSharedBotPolling.value = false
    }

    private fun appendSharedLog(label: String, detail: String, outcome: String) {
        val item = SharedBotEventLog(
            id = "${System.currentTimeMillis()}_${label.hashCode()}",
            label = label,
            detail = detail,
            outcome = outcome,
            timestampMs = System.currentTimeMillis()
        )
        _sharedBotLogs.value = (listOf(item) + _sharedBotLogs.value).take(20)
    }

    override fun onCleared() {
        super.onCleared()
        sharedPollingJob?.cancel()
    }
}
