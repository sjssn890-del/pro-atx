package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.ActivationCode
import com.example.data.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.model.BotDialect
import com.example.data.model.ConversationMessage
import com.example.data.model.ConversationStatus
import com.example.data.model.CustomerConversation
import com.example.data.model.KnowledgeItem
import com.example.data.model.KnowledgeSourceType
import com.example.data.model.ReplyMode
import com.example.data.model.SharedBotSecret
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.TelegramLinkType
import com.example.data.model.TelegramSecret
import com.example.data.model.TestChatMessage
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.Locale

class FoxgenRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google أولاً.")

    private fun isBootstrappedAdmin(user: FirebaseUser): Boolean =
        user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
            user.isEmailVerified

    suspend fun ensureUserAccount(
        user: FirebaseUser,
        pendingDisplayName: String = "",
        pendingStoreName: String = ""
    ): Result<Unit> {
        val docPath = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val role = if (isBootstrappedAdmin(user)) UserRole.ADMIN.key else UserRole.OWNER.key
                val safeName = (pendingDisplayName.takeIf { it.isNotBlank() }
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "صاحب متجر").take(100)
                val safeEmail = (user.email ?: "owner@foxgen.app").take(160)
                docRef.set(
                    mapOf(
                        "userId" to user.uid,
                        "email" to safeEmail,
                        "displayName" to safeName,
                        "role" to role,
                        "subscriptionPlan" to SubscriptionPlan.NONE.id,
                        "subscriptionExpiresAtMs" to 0L,
                        "themeMode" to "dark",
                        "notifyHandoffs" to true,
                        "notifyDrafts" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (pendingStoreName.isNotBlank()) {
                val storeRef = db.collection("stores").document(user.uid)
                if (!storeRef.get().await().exists()) {
                    storeRef.set(defaultStoreCreateMap(user.uid, pendingStoreName.trim().take(120))).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun defaultStoreCreateMap(uid: String, storeName: String = ""): Map<String, Any> = mapOf(
        "userId" to uid,
        "storeName" to storeName,
        "botName" to "مساعد FOXGEN",
        "servicesAndPrices" to "",
        "paymentMethods" to "",
        "workingHours" to "",
        "deliveryMethod" to "",
        "botRulesAndNotes" to "",
        "dialect" to BotDialect.LEVANTINE.key,
        "replyMode" to ReplyMode.AUTO.key,
        "showPrices" to true,
        "understandVoice" to false,
        "understandImages" to false,
        "telegramLinkType" to TelegramLinkType.BUSINESS.key,
        "telegramBotUsername" to "",
        "telegramWebhookUrl" to "",
        "telegramConnected" to false,
        "telegramBotActive" to false,
        "telegramLastUpdateId" to 0L,
        "businessLinkCode" to "",
        "businessConnectionId" to "",
        "businessLinked" to false,
        "businessTelegramUserId" to 0L,
        "businessTelegramUsername" to "",
        "businessLinkedAtMs" to 0L,
        "totalRepliesCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private suspend fun ensureStoreDocumentExists(uid: String) {
        val docRef = db.collection("stores").document(uid)
        if (!docRef.get().await().exists()) {
            docRef.set(defaultStoreCreateMap(uid)).await()
        }
    }

    // --- User Preferences ---
    suspend fun updateUserTheme(darkTheme: Boolean): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "themeMode" to if (darkTheme) "dark" else "light",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPrefs(handoffs: Boolean, drafts: Boolean): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "notifyHandoffs" to handoffs,
                    "notifyDrafts" to drafts,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Real-time Streams ---
    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, "users/$uid")
                    throw error
                }
        )
    }

    fun observeStore(uid: String): Flow<StoreProfile?> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("stores").document(uid).snapshots()
                .map { it.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, "stores/$uid")
                    throw error
                }
        )
    }

    fun observeTelegramSecret(uid: String): Flow<TelegramSecret?> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("stores").document(uid).collection("secrets").document("telegram").snapshots()
                .map { it.toObject(TelegramSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.GET, "stores/$uid/secrets/telegram")
                    throw error
                }
        )
    }

    fun observeKnowledge(uid: String): Flow<List<KnowledgeItem>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("knowledge")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(KnowledgeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/knowledge")
                    throw error
                }
        )
    }

    fun observeConversations(uid: String): Flow<List<CustomerConversation>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("lastMessageAtMs", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CustomerConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/conversations")
                    throw error
                }
        )
    }

    fun observeConversationMessages(uid: String, convId: String): Flow<List<ConversationMessage>> = flow {
        require(uid.isNotBlank() && convId.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("conversations").document(convId)
                .collection("messages")
                .orderBy("createdAtMs", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ConversationMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/conversations/$convId/messages")
                    throw error
                }
        )
    }

    // --- Store & Bot Configuration ---
    suspend fun saveStoreInfo(
        storeName: String,
        servicesAndPrices: String,
        paymentMethods: String,
        workingHours: String,
        deliveryMethod: String,
        botRulesAndNotes: String,
        dialect: BotDialect
    ): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            val docRef = db.collection("stores").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val create = defaultStoreCreateMap(uid).toMutableMap()
                create["storeName"] = storeName.trim().take(120)
                create["servicesAndPrices"] = servicesAndPrices.trim().take(4000)
                create["paymentMethods"] = paymentMethods.trim().take(1500)
                create["workingHours"] = workingHours.trim().take(800)
                create["deliveryMethod"] = deliveryMethod.trim().take(1500)
                create["botRulesAndNotes"] = botRulesAndNotes.trim().take(3000)
                create["dialect"] = dialect.key
                docRef.set(create).await()
            } else {
                docRef.update(
                    mapOf(
                        "storeName" to storeName.trim().take(120),
                        "servicesAndPrices" to servicesAndPrices.trim().take(4000),
                        "paymentMethods" to paymentMethods.trim().take(1500),
                        "workingHours" to workingHours.trim().take(800),
                        "deliveryMethod" to deliveryMethod.trim().take(1500),
                        "botRulesAndNotes" to botRulesAndNotes.trim().take(3000),
                        "dialect" to dialect.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBotPersonality(
        botName: String,
        dialect: BotDialect,
        botRulesAndNotes: String
    ): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf(
                    "botName" to botName.trim().ifBlank { "مساعد FOXGEN" }.take(80),
                    "dialect" to dialect.key,
                    "botRulesAndNotes" to botRulesAndNotes.trim().take(3000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReplyMode(mode: ReplyMode): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf(
                    "replyMode" to mode.key,
                    "telegramBotActive" to (mode != ReplyMode.PAUSED),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBotFeatureToggle(field: String, value: Boolean): Result<Unit> {
        require(field in setOf("showPrices", "understandVoice", "understandImages"))
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf(
                    field to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Knowledge Base ("علّمه") ---
    suspend fun addKnowledgeItem(
        title: String,
        content: String,
        sourceType: KnowledgeSourceType
    ): Result<Unit> {
        var path = "users/unauthenticated/knowledge"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            val cleanContent = content.trim().take(8000)
            require(cleanTitle.isNotBlank() && cleanContent.isNotBlank()) { "العنوان والمحتوى مطلوبان" }
            val ref = db.collection("users").document(uid).collection("knowledge").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "sourceType" to sourceType.key,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteKnowledgeItem(itemId: String): Result<Unit> {
        var path = "users/unauthenticated/knowledge/$itemId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/knowledge/$itemId"
            db.collection("users").document(uid).collection("knowledge").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Unified Customer Conversations ---
    suspend fun recordIncomingTelegramMessage(
        chatId: Long,
        customerName: String,
        customerHandle: String,
        text: String
    ): Result<String> {
        val convId = "tg_${chatId.toString().replace("-", "n")}"
        var path = "users/unauthenticated/conversations/$convId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$convId"
            val nowMs = System.currentTimeMillis()
            val convRef = db.collection("users").document(uid).collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            val existing = convRef.get().await()

            val batch = db.batch()
            if (!existing.exists()) {
                batch.set(
                    convRef,
                    mapOf(
                        "userId" to uid,
                        "channel" to "telegram",
                        "customerName" to customerName.trim().ifBlank { "زبون تلجرام" }.take(120),
                        "customerHandle" to customerHandle.trim().take(120),
                        "telegramChatId" to chatId,
                        "status" to ConversationStatus.OPEN.key,
                        "handoffReason" to "",
                        "botPausedForChat" to false,
                        "lastMessage" to text.trim().take(1000),
                        "lastMessageAtMs" to nowMs,
                        "unreadCount" to 1L,
                        "pendingDraftText" to "",
                        "pendingDraftAtMs" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    convRef,
                    mapOf(
                        "customerName" to customerName.trim().ifBlank { "زبون تلجرام" }.take(120),
                        "customerHandle" to customerHandle.trim().take(120),
                        "lastMessage" to text.trim().take(1000),
                        "lastMessageAtMs" to nowMs,
                        "unreadCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "sender" to "customer",
                    "text" to text.trim().take(4000),
                    "createdAtMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun appendConversationMessageAndUpdate(
        convId: String,
        sender: String,
        text: String,
        pauseBot: Boolean? = null,
        status: ConversationStatus? = null,
        handoffReason: String? = null,
        clearDraft: Boolean = false
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$convId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$convId"
            val nowMs = System.currentTimeMillis()
            val convRef = db.collection("users").document(uid).collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            val updates = mutableMapOf<String, Any>(
                "lastMessage" to text.trim().take(1000),
                "lastMessageAtMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (pauseBot != null) updates["botPausedForChat"] = pauseBot
            if (status != null) updates["status"] = status.key
            if (handoffReason != null) updates["handoffReason"] = handoffReason.take(300)
            if (clearDraft) {
                updates["pendingDraftText"] = ""
                updates["pendingDraftAtMs"] = 0L
            }
            if (sender == "owner") updates["unreadCount"] = 0L

            val batch = db.batch()
            batch.update(convRef, updates)
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "sender" to sender,
                    "text" to text.trim().take(4000),
                    "createdAtMs" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDraftReply(
        convId: String,
        draftText: String,
        markHandoff: Boolean = false,
        handoffReason: String = ""
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$convId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$convId"
            val updates = mutableMapOf<String, Any>(
                "pendingDraftText" to draftText.trim().take(4000),
                "pendingDraftAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markHandoff) {
                updates["status"] = ConversationStatus.HANDOFF.key
                updates["handoffReason"] = handoffReason.take(300)
            }
            db.collection("users").document(uid).collection("conversations").document(convId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun discardDraftReply(convId: String): Result<Unit> {
        var path = "users/unauthenticated/conversations/$convId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$convId"
            db.collection("users").document(uid).collection("conversations").document(convId).update(
                mapOf(
                    "pendingDraftText" to "",
                    "pendingDraftAtMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationStatus(
        convId: String,
        status: ConversationStatus,
        botPausedForChat: Boolean,
        handoffReason: String = ""
    ): Result<Unit> {
        var path = "users/unauthenticated/conversations/$convId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/conversations/$convId"
            db.collection("users").document(uid).collection("conversations").document(convId).update(
                mapOf(
                    "status" to status.key,
                    "botPausedForChat" to botPausedForChat,
                    "handoffReason" to handoffReason.take(300),
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun exportConversationsJson(): Result<String> {
        return try {
            val uid = requireUserId()
            val convSnap = db.collection("users").document(uid).collection("conversations").get().await()
            val arr = JSONArray()
            for (doc in convSnap.documents) {
                val obj = JSONObject().apply {
                    put("customerName", doc.getString("customerName").orEmpty())
                    put("customerHandle", doc.getString("customerHandle").orEmpty())
                    put("channel", doc.getString("channel").orEmpty())
                    put("status", doc.getString("status").orEmpty())
                    put("lastMessage", doc.getString("lastMessage").orEmpty())
                }
                arr.put(obj)
            }
            Result.success(arr.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/conversations")
            Result.failure(e)
        }
    }

    // --- Telegram Connection ---
    suspend fun saveTelegramConnection(
        botToken: String,
        botUsername: String,
        webhookUrl: String,
        botActive: Boolean,
        linkType: TelegramLinkType
    ): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            val storeRef = db.collection("stores").document(uid)
            val secretRef = storeRef.collection("secrets").document("telegram")
            val secretExists = secretRef.get().await().exists()
            val batch = db.batch()
            if (secretExists) {
                batch.update(
                    secretRef,
                    mapOf("botToken" to botToken.trim().take(220), "updatedAt" to FieldValue.serverTimestamp())
                )
            } else {
                batch.set(
                    secretRef,
                    mapOf(
                        "userId" to uid,
                        "botToken" to botToken.trim().take(220),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                storeRef,
                mapOf(
                    "telegramLinkType" to linkType.key,
                    "telegramBotUsername" to botUsername.trim().take(100),
                    "telegramWebhookUrl" to webhookUrl.trim().take(500),
                    "telegramConnected" to true,
                    "telegramBotActive" to botActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTelegramWebhook(webhookUrl: String): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf("telegramWebhookUrl" to webhookUrl.trim().take(500), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTelegramBotActive(active: Boolean): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf(
                    "telegramBotActive" to active,
                    "replyMode" to if (active) ReplyMode.AUTO.key else ReplyMode.PAUSED.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTelegramUpdateProcessed(nextUpdateId: Long, incrementReplies: Boolean): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            val updates = mutableMapOf<String, Any>(
                "telegramLastUpdateId" to nextUpdateId.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementReplies) {
                updates["totalRepliesCount"] = FieldValue.increment(1L)
            }
            db.collection("stores").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementRepliesCount(): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            db.collection("stores").document(uid).update(
                mapOf("totalRepliesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun disconnectTelegram(): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            val storeRef = db.collection("stores").document(uid)
            val secretRef = storeRef.collection("secrets").document("telegram")
            val batch = db.batch()
            if (storeRef.get().await().exists()) {
                batch.update(
                    storeRef,
                    mapOf(
                        "telegramBotUsername" to "",
                        "telegramWebhookUrl" to "",
                        "telegramConnected" to false,
                        "telegramBotActive" to false,
                        "telegramLastUpdateId" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (secretRef.get().await().exists()) batch.delete(secretRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Shared Telegram Business Bot (@foxgen_pro_2027_bot) ---
    suspend fun getOrCreateBusinessLinkCode(): Result<String> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            ensureStoreDocumentExists(uid)
            val docRef = db.collection("stores").document(uid)
            val snap = docRef.get().await()
            val existingCode = snap.getString("businessLinkCode").orEmpty().trim()
            if (existingCode.length >= 6) {
                docRef.update(
                    mapOf(
                        "telegramLinkType" to TelegramLinkType.BUSINESS.key,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(existingCode)
            }
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val suffix = buildString {
                repeat(8) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
            }
            val newCode = "FXB-$suffix"
            docRef.update(
                mapOf(
                    "businessLinkCode" to newCode,
                    "telegramLinkType" to TelegramLinkType.BUSINESS.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun disconnectTelegramBusiness(): Result<Unit> {
        var path = "stores/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "stores/$uid"
            val docRef = db.collection("stores").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val hasBotFather = !snap.getString("telegramBotUsername").isNullOrBlank()
            val updates = mutableMapOf<String, Any>(
                "businessConnectionId" to "",
                "businessLinked" to false,
                "businessTelegramUserId" to 0L,
                "businessTelegramUsername" to "",
                "businessLinkedAtMs" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!hasBotFather) {
                updates["telegramConnected"] = false
                updates["telegramBotActive"] = false
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSharedBotSecret(adminUid: String): Flow<SharedBotSecret?> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("platformConfig").document("sharedTelegramSecret").snapshots()
                .map { it.toObject(SharedBotSecret::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == adminUid) handleFirestoreError(fsErr ?: error, OperationType.GET, "platformConfig/sharedTelegramSecret")
                    throw error
                }
        )
    }

    suspend fun saveSharedBotSecret(botToken: String, webhookUrl: String? = null): Result<Unit> {
        val path = "platformConfig/sharedTelegramSecret"
        return try {
            requireUserId()
            val docRef = db.collection("platformConfig").document("sharedTelegramSecret")
            val snap = docRef.get().await()
            val cleanToken = botToken.trim().take(220)
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "botToken" to cleanToken,
                        "webhookUrl" to (webhookUrl?.trim().orEmpty().take(500)),
                        "lastUpdateId" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "botToken" to cleanToken,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (webhookUrl != null) {
                    updates["webhookUrl"] = webhookUrl.trim().take(500)
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSharedBotWebhookUrl(webhookUrl: String): Result<Unit> {
        val path = "platformConfig/sharedTelegramSecret"
        return try {
            requireUserId()
            db.collection("platformConfig").document("sharedTelegramSecret").update(
                mapOf(
                    "webhookUrl" to webhookUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSharedBotLastUpdateId(lastUpdateId: Long): Result<Unit> {
        val path = "platformConfig/sharedTelegramSecret"
        return try {
            requireUserId()
            db.collection("platformConfig").document("sharedTelegramSecret").update(
                mapOf(
                    "lastUpdateId" to lastUpdateId.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkStoreBusinessByCode(
        code: String,
        tgUserId: Long,
        tgUsername: String
    ): Result<StoreProfile?> {
        val cleanCode = code.trim().uppercase(Locale.US)
        if (cleanCode.length < 4) return Result.success(null)
        return try {
            requireUserId()
            val snap = db.collection("stores").get().await()
            val targetDoc = snap.documents.firstOrNull {
                it.getString("businessLinkCode")?.trim()?.uppercase(Locale.US) == cleanCode
            } ?: return Result.success(null)
            val storeUid = targetDoc.id
            val cleanUser = tgUsername.trim().removePrefix("@").take(100)
            db.collection("stores").document(storeUid).update(
                mapOf(
                    "telegramLinkType" to TelegramLinkType.BUSINESS.key,
                    "telegramConnected" to true,
                    "telegramBotActive" to true,
                    "businessLinked" to true,
                    "businessTelegramUserId" to tgUserId,
                    "businessTelegramUsername" to cleanUser,
                    "businessLinkedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val store = targetDoc.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(
                store?.copy(
                    id = storeUid,
                    userId = store.userId.ifBlank { storeUid },
                    businessLinked = true,
                    businessTelegramUserId = tgUserId,
                    businessTelegramUsername = cleanUser
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stores")
            Result.failure(e)
        }
    }

    suspend fun attachBusinessConnectionToStore(
        tgUserId: Long,
        connectionId: String,
        enabled: Boolean,
        tgUsername: String
    ): Result<StoreProfile?> {
        return try {
            requireUserId()
            val snap = db.collection("stores").get().await()
            val targetDoc = snap.documents.firstOrNull {
                (it.get("businessTelegramUserId") as? Number)?.toLong() == tgUserId
            } ?: return Result.success(null)
            val storeUid = targetDoc.id
            val cleanUser = tgUsername.trim().removePrefix("@").take(100)
            db.collection("stores").document(storeUid).update(
                mapOf(
                    "telegramLinkType" to TelegramLinkType.BUSINESS.key,
                    "telegramConnected" to enabled,
                    "telegramBotActive" to enabled,
                    "businessLinked" to enabled,
                    "businessConnectionId" to if (enabled) connectionId.take(160) else "",
                    "businessTelegramUsername" to cleanUser.ifBlank { targetDoc.getString("businessTelegramUsername").orEmpty() },
                    "businessLinkedAtMs" to if (enabled) System.currentTimeMillis() else 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val store = targetDoc.toObject(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(
                store?.copy(
                    id = storeUid,
                    userId = store.userId.ifBlank { storeUid },
                    businessLinked = enabled,
                    businessConnectionId = if (enabled) connectionId else ""
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "stores")
            Result.failure(e)
        }
    }

    suspend fun incrementStoreRepliesForAdmin(storeUid: String): Result<Unit> {
        val path = "stores/$storeUid"
        return try {
            requireUserId()
            db.collection("stores").document(storeUid).update(
                mapOf(
                    "totalRepliesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Test Chat Simulator ---
    fun observeTestChats(uid: String): Flow<List<TestChatMessage>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("users").document(uid).collection("testChats")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(TestChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$uid/testChats")
                    throw error
                }
        )
    }

    suspend fun addTestChatMessage(sender: String, text: String): Result<Unit> {
        var path = "users/unauthenticated/testChats"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("testChats").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "sender" to sender,
                    "text" to text.trim().take(4000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearTestChats(): Result<Unit> {
        var path = "users/unauthenticated/testChats"
        return try {
            val uid = requireUserId()
            path = "users/$uid/testChats"
            val snap = db.collection("users").document(uid).collection("testChats").get().await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Subscriptions & Activation Codes ---
    suspend fun redeemActivationCode(rawCode: String): Result<SubscriptionPlan> {
        val codeId = rawCode.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "")
        if (codeId.length < 4 || codeId.length > 64) {
            return Result.failure(IllegalArgumentException("صيغة كود التفعيل غير صحيحة."))
        }
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userEmail = (auth.currentUser?.email ?: "owner@foxgen.app").take(160)
        val codeRef = db.collection("activationCodes").document(codeId)
        val userRef = db.collection("users").document(uid)

        return try {
            val unlockedPlan = db.runTransaction { tx ->
                val codeSnap = tx.get(codeRef)
                if (!codeSnap.exists()) throw IllegalStateException("كود التفعيل غير موجود، تأكد من كتابته بشكل صحيح.")
                if (codeSnap.getString("status") != "unused") throw IllegalStateException("هذا الكود مستخدم مسبقاً.")
                val plan = SubscriptionPlan.fromId(codeSnap.getString("planId"))
                if (plan == SubscriptionPlan.NONE) throw IllegalStateException("باقة الكود غير صالحة.")
                val durationDays = (codeSnap.get("durationDays") as? Number)?.toLong() ?: plan.durationDays.toLong()
                val userSnap = tx.get(userRef)
                val currentExpiresMs = (userSnap.get("subscriptionExpiresAtMs") as? Number)?.toLong() ?: 0L
                val newExpiresMs = maxOf(currentExpiresMs, System.currentTimeMillis()) + (durationDays * 86_400_000L)
                tx.update(
                    codeRef,
                    mapOf(
                        "status" to "used",
                        "redeemedByUid" to uid,
                        "redeemedByEmail" to userEmail,
                        "redeemedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "subscriptionPlan" to plan.id,
                        "subscriptionExpiresAtMs" to newExpiresMs,
                        "activeCodeId" to codeId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                plan
            }.await()
            Result.success(unlockedPlan)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "activationCodes/$codeId")
            Result.failure(e)
        }
    }

    // --- Admin Console ---
    fun observeAllUsers(adminUid: String): Flow<List<UserAccount>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { u -> u.subscriptionExpiresAtMs } }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == adminUid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeAllStores(adminUid: String): Flow<List<StoreProfile>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("stores").snapshots()
                .map { it.toObjects(StoreProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == adminUid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "stores")
                    throw error
                }
        )
    }

    fun observeAllActivationCodes(adminUid: String): Flow<List<ActivationCode>> = flow {
        require(adminUid.isNotBlank())
        emitAll(
            db.collection("activationCodes").snapshots()
                .map { it.toObjects(ActivationCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { c -> c.createdAt?.toDate()?.time ?: 0L } }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == adminUid) handleFirestoreError(fsErr ?: error, OperationType.LIST, "activationCodes")
                    throw error
                }
        )
    }

    suspend fun generateActivationCodes(plan: SubscriptionPlan, count: Int): Result<List<String>> {
        if (plan == SubscriptionPlan.NONE) return Result.failure(IllegalArgumentException("اختر باقة صالحة."))
        val safeCount = count.coerceIn(1, 10)
        return try {
            val adminUid = requireUserId()
            val prefix = if (plan == SubscriptionPlan.MONTHLY_20) "FX-1M" else "FX-3M"
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val generated = mutableListOf<String>()
            val batch = db.batch()
            repeat(safeCount) {
                val suffix = buildString { repeat(8) { append(alphabet[secureRandom.nextInt(alphabet.length)]) } }
                val code = "$prefix-$suffix"
                batch.set(
                    db.collection("activationCodes").document(code),
                    mapOf(
                        "code" to code,
                        "planId" to plan.id,
                        "durationDays" to plan.durationDays,
                        "priceUsd" to plan.priceUsd,
                        "status" to "unused",
                        "createdByUid" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                generated.add(code)
            }
            batch.commit().await()
            Result.success(generated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activationCodes")
            Result.failure(e)
        }
    }

    suspend fun deleteActivationCode(codeId: String): Result<Unit> = try {
        requireUserId()
        db.collection("activationCodes").document(codeId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "activationCodes/$codeId")
        Result.failure(e)
    }

    suspend fun adminToggleUserSubscription(
        targetUser: UserAccount,
        plan: SubscriptionPlan,
        durationDays: Int
    ): Result<Unit> {
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        return try {
            requireUserId()
            val newExpiresMs = if (plan == SubscriptionPlan.NONE || durationDays <= 0) 0L
            else maxOf(targetUser.subscriptionExpiresAtMs, System.currentTimeMillis()) + (durationDays.toLong() * 86_400_000L)
            db.collection("users").document(targetUid).update(
                mapOf(
                    "subscriptionPlan" to plan.id,
                    "subscriptionExpiresAtMs" to newExpiresMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }
}

fun formatExpiryDateAr(expiresAtMs: Long): String {
    if (expiresAtMs <= 0L) return "غير مفعّل"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = expiresAtMs }
    return String.format(Locale.US, "%04d/%02d/%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
}

fun formatTimestampAr(timestamp: Timestamp?): String {
    if (timestamp == null) return "الآن"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestamp.toDate().time }
    return String.format(Locale.US, "%04d/%02d/%02d", cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
}

fun formatRelativeTimeAr(timeMs: Long): String {
    if (timeMs <= 0L) return ""
    val diffMin = ((System.currentTimeMillis() - timeMs) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMin < 1L -> "الآن"
        diffMin < 60L -> "قبل $diffMin د"
        diffMin < 1_440L -> "قبل ${diffMin / 60L} س"
        else -> formatExpiryDateAr(timeMs)
    }
}
