package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "sjssn890@gmail.com"
const val SHARED_TELEGRAM_BUSINESS_BOT = "foxgen_pro_2027_bot"

enum class UserRole(val key: String, val labelAr: String) {
    OWNER("owner", "صاحب متجر"),
    ADMIN("admin", "أدمن");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key == raw } ?: OWNER
    }
}

enum class ReplyMode(val key: String, val labelAr: String, val descriptionAr: String) {
    AUTO("auto", "تلقائي", "البوت بيرد على الزباين لحالو مباشرة"),
    DRAFT("draft", "مسودة", "البوت بيكتب الرد وبيستنى موافقتك قبل الإرسال"),
    PAUSED("paused", "موقّف", "البوت متوقف عن الرد حتى تشغّلو");

    companion object {
        fun fromKey(raw: String?): ReplyMode =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

enum class TelegramLinkType(val key: String, val labelAr: String) {
    BOTFATHER("botfather", "بوت عبر @BotFather"),
    BUSINESS("business", "Telegram Business");

    companion object {
        fun fromKey(raw: String?): TelegramLinkType =
            entries.firstOrNull { it.key == raw } ?: BOTFATHER
    }
}

enum class SubscriptionPlan(
    val id: String,
    val titleAr: String,
    val shortTitleAr: String,
    val durationDays: Int,
    val priceUsd: Int,
    val maxTelegramAccounts: Int,
    val maxWhatsappAccounts: Int,
    val badgeAr: String
) {
    NONE("none", "غير مشترك", "بدون باقة", 0, 0, 0, 0, "غير مفعّل"),
    MONTHLY_20("monthly_20", "باقة الشهر الواحد", "شهر • \$20", 30, 20, 1, 1, "الأكثر مرونة"),
    QUARTERLY_50("quarterly_50", "باقة 3 أشهر VIP", "3 أشهر • \$50", 90, 50, 3, 2, "وفّر \$10");

    companion object {
        fun fromId(raw: String?): SubscriptionPlan =
            entries.firstOrNull { it.id == raw } ?: NONE

        val paidPlans: List<SubscriptionPlan> = listOf(MONTHLY_20, QUARTERLY_50)
    }
}

enum class BotDialect(val key: String, val labelAr: String, val promptHint: String) {
    LEVANTINE("levantine", "شامية / لبنانية", "باللهجة الشامية المهذبة واللطيفة (مثل: أهلين فيك، تكرم عينك، شو حابب تعرف؟)"),
    GULF("gulf", "خليجية", "باللهجة الخليجية الودودة والمهذبة (مثل: حياك الله، أبشر، وش تامر فيه؟)"),
    EGYPTIAN("egyptian", "مصرية", "باللهجة المصرية اللطيفة والمهذبة (مثل: أهلاً بيك، تحت أمرك، حضرتك محتاج إيه؟)"),
    IRAQI("iraqi", "عراقية", "باللهجة العراقية المهذبة والترحيبية (مثل: هلا بيك، تدلل، شتحب تستفسر؟)"),
    GENERAL_ARABIC("general_arabic", "عامية بيضاء", "بلهجة عربية عامية بيضاء مفهومة للجميع، قصيرة ومهذبة");

    companion object {
        fun fromKey(raw: String?): BotDialect =
            entries.firstOrNull { it.key == raw } ?: LEVANTINE
    }
}

enum class KnowledgeSourceType(val key: String, val labelAr: String) {
    TEXT("text", "نص مباشر"),
    FILE("file", "ملف مرفوع"),
    CHAT_EXPORT("chat_export", "محادثات قديمة");

    companion object {
        fun fromKey(raw: String?): KnowledgeSourceType =
            entries.firstOrNull { it.key == raw } ?: TEXT
    }
}

enum class ConversationStatus(val key: String, val labelAr: String) {
    OPEN("open", "مفتوحة"),
    HANDOFF("handoff", "محوّلة"),
    MUTED("muted", "مكتومة");

    companion object {
        fun fromKey(raw: String?): ConversationStatus =
            entries.firstOrNull { it.key == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.OWNER.key,
    val subscriptionPlan: String = SubscriptionPlan.NONE.id,
    val subscriptionExpiresAtMs: Long = 0L,
    val activeCodeId: String? = null,
    val themeMode: String = "dark",
    val notifyHandoffs: Boolean = true,
    val notifyDrafts: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole
        get() = UserRole.fromKey(role)

    val parsedPlan: SubscriptionPlan
        get() = SubscriptionPlan.fromId(subscriptionPlan)

    val useDarkTheme: Boolean
        get() = themeMode != "light"

    val firstName: String
        get() = displayName.trim().substringBefore(" ").ifBlank { "صاحب المتجر" }

    val initialLetter: String
        get() = displayName.trim().firstOrNull()?.toString() ?: "ف"

    fun hasActiveSubscription(nowMs: Long = System.currentTimeMillis()): Boolean =
        subscriptionExpiresAtMs > nowMs && parsedPlan != SubscriptionPlan.NONE

    fun remainingDays(nowMs: Long = System.currentTimeMillis()): Int {
        val diff = subscriptionExpiresAtMs - nowMs
        if (diff <= 0L) return 0
        return ((diff + 86_399_999L) / 86_400_000L).toInt()
    }
}

@Keep
@IgnoreExtraProperties
data class StoreProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val storeName: String = "",
    val botName: String = "مساعد FOXGEN",
    val servicesAndPrices: String = "",
    val paymentMethods: String = "",
    val workingHours: String = "",
    val deliveryMethod: String = "",
    val botRulesAndNotes: String = "",
    val dialect: String = BotDialect.LEVANTINE.key,
    val replyMode: String = ReplyMode.AUTO.key,
    val showPrices: Boolean = true,
    val understandVoice: Boolean = false,
    val understandImages: Boolean = false,
    val telegramLinkType: String = TelegramLinkType.BUSINESS.key,
    val telegramBotUsername: String = "",
    val telegramWebhookUrl: String = "",
    val telegramConnected: Boolean = false,
    val telegramBotActive: Boolean = false,
    val telegramLastUpdateId: Long = 0L,
    val businessLinkCode: String = "",
    val businessConnectionId: String = "",
    val businessLinked: Boolean = false,
    val businessTelegramUserId: Long = 0L,
    val businessTelegramUsername: String = "",
    val businessLinkedAtMs: Long = 0L,
    val totalRepliesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDialect: BotDialect
        get() = BotDialect.fromKey(dialect)

    val parsedReplyMode: ReplyMode
        get() = ReplyMode.fromKey(replyMode)

    val parsedTelegramLinkType: TelegramLinkType
        get() = TelegramLinkType.fromKey(telegramLinkType)

    val isBusinessReady: Boolean
        get() = businessLinked && businessConnectionId.isNotBlank()

    val hasStoreInfo: Boolean
        get() = storeName.isNotBlank() && servicesAndPrices.isNotBlank()

    fun filledInfoCount(): Int = listOf(
        storeName,
        servicesAndPrices,
        paymentMethods,
        workingHours,
        deliveryMethod,
        botRulesAndNotes
    ).count { it.isNotBlank() }
}

@Keep
@IgnoreExtraProperties
data class KnowledgeItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val sourceType: String = KnowledgeSourceType.TEXT.key,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedSource: KnowledgeSourceType
        get() = KnowledgeSourceType.fromKey(sourceType)
}

@Keep
@IgnoreExtraProperties
data class CustomerConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val channel: String = "telegram",
    val customerName: String = "",
    val customerHandle: String = "",
    val telegramChatId: Long = 0L,
    val status: String = ConversationStatus.OPEN.key,
    val handoffReason: String = "",
    val botPausedForChat: Boolean = false,
    val lastMessage: String = "",
    val lastMessageAtMs: Long = 0L,
    val unreadCount: Long = 0L,
    val pendingDraftText: String = "",
    val pendingDraftAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ConversationStatus
        get() = ConversationStatus.fromKey(status)

    val hasPendingDraft: Boolean
        get() = pendingDraftText.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class ConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "customer", // customer, bot, owner
    val text: String = "",
    val createdAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TelegramSecret(
    @DocumentId val id: String = "",
    val userId: String = "",
    val botToken: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "customer",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val fromBot: Boolean
        get() = sender == "bot"
}

@Keep
@IgnoreExtraProperties
data class ActivationCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val planId: String = SubscriptionPlan.MONTHLY_20.id,
    val durationDays: Int = 30,
    val priceUsd: Int = 20,
    val status: String = "unused",
    val redeemedByUid: String? = null,
    val redeemedByEmail: String? = null,
    @ServerTimestamp val redeemedAt: Timestamp? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val used: Boolean
        get() = status == "used"

    val parsedPlan: SubscriptionPlan
        get() = SubscriptionPlan.fromId(planId)
}

data class TelegramBotInfo(
    val id: Long,
    val username: String,
    val firstName: String,
    val webhookUrl: String = "",
    val pendingUpdateCount: Int = 0
)

@Keep
@IgnoreExtraProperties
data class SharedBotSecret(
    @DocumentId val id: String = "",
    val botToken: String = "",
    val webhookUrl: String = "",
    val lastUpdateId: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TelegramIncomingUpdate(
    val updateId: Long,
    val chatId: Long,
    val senderName: String,
    val senderHandle: String,
    val text: String,
    val fromUserId: Long = 0L,
    val businessConnectionId: String = "",
    val isBusinessMessage: Boolean = false
)

data class TelegramBusinessConnectionEvent(
    val updateId: Long,
    val connectionId: String,
    val userId: Long,
    val userChatId: Long,
    val username: String,
    val enabled: Boolean,
    val canReply: Boolean
)

data class SharedBotPollBatch(
    val highestUpdateId: Long,
    val messages: List<TelegramIncomingUpdate>,
    val businessConnections: List<TelegramBusinessConnectionEvent>
)

data class SharedBotEventLog(
    val id: String,
    val label: String,
    val detail: String,
    val outcome: String,
    val timestampMs: Long
)

data class BotStructuredDecision(
    val reply: String,
    val needsHandoff: Boolean,
    val handoffReason: String
)

data class LiveTelegramLog(
    val id: String,
    val customerName: String,
    val question: String,
    val reply: String,
    val outcome: String,
    val timestampMs: Long
)

sealed interface UiLoadState<out T> {
    data object Loading : UiLoadState<Nothing>
    data class Success<T>(val data: T) : UiLoadState<T>
    data class Error(val message: String) : UiLoadState<Nothing>
}
