package com.example.data.ai

import android.util.Log
import com.example.data.model.BotStructuredDecision
import com.example.data.model.KnowledgeItem
import com.example.data.model.StoreProfile
import com.example.data.model.TestChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FoxgenBotBrain"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private val decisionSchema = Schema.obj(
    properties = mapOf(
        "reply" to Schema.string(description = "Short polite colloquial Arabic reply grounded ONLY in store data."),
        "needsHandoff" to Schema.boolean(description = "True if the question is outside store knowledge or customer asks for a human/manager/complaint/special discount."),
        "handoffReason" to Schema.string(description = "Short Arabic reason for handoff, or empty string if false.")
    )
)

class FoxgenBotBrain {

    private fun buildKnowledgeBlock(knowledge: List<KnowledgeItem>): String {
        if (knowledge.isEmpty()) return "لا توجد معلومات تدريب إضافية مضافة بعد."
        return knowledge.take(25).joinToString("\n\n") { item ->
            "• [${item.title} (${item.parsedSource.labelAr})]:\n${item.content.take(1200)}"
        }
    }

    private fun buildSystemInstruction(store: StoreProfile, knowledge: List<KnowledgeItem>): Content {
        val dialectHint = store.parsedDialect.promptHint
        val pricePolicy = if (store.showPrices) {
            "يمكنك ذكر الأسعار المحددة في معلومات المتجر حرفياً بدون تغيير أو اختراع."
        } else {
            "تنبيه مهم: ميزة إظهار الأسعار متوقفة حالياً! ممنوع ذكر أي رقم سعر، واطلب بلطف من الزبون أن يتابع صاحب المتجر لإعطائه السعر المناسب."
        }

        val instruction = """
            أنت "${store.botName.ifBlank { "مساعد FOXGEN" }}"، مساعد الرد الذكي الرسمي لمتجر "${store.storeName.ifBlank { "المتجر" }}" على منصة FOXGEN Reply.

            قواعد صارمة جداً:
            1. جاوب حصراً وبشكل مباشر من "معلومات المتجر" و"معارف التدريب" المذكورة أدناه فقط.
            2. ممنوع تخترع أي سعر أو منتج أو خدمة أو عرض أو خصم أو موعد غير موجود حرفياً.
            3. سياسة الأسعار: $pricePolicy
            4. إذا الزبون سأل عن شيء غير موجود بالمعلومات، أو طلب التحدث مع شخص حقيقي / صاحب المتجر / شكوى / تفاوض سعر:
               قول بلطف إنو رح تحوّل المحادثة لصاحب المتجر ليرد عليه بأقرب وقت.
            5. احكي $dialectHint.
            6. ردودك قصيرة ومهذبة (1 إلى 3 جمل واضحة).
            7. لا تذكر إنك نموذج ذكاء اصطناعي أو Gemini أو Google.

            === معلومات المتجر الرسمية ===
            اسم المتجر: ${store.storeName.ifBlank { "غير محدد بعد" }}
            الخدمات والأسعار:
            ${store.servicesAndPrices.ifBlank { "غير محددة بعد" }}

            طرق الدفع:
            ${store.paymentMethods.ifBlank { "غير محددة بعد" }}

            أوقات الدوام:
            ${store.workingHours.ifBlank { "غير محددة بعد" }}

            طريقة التسليم والتوصيل:
            ${store.deliveryMethod.ifBlank { "غير محددة بعد" }}

            ملاحظات وقواعد إضافية:
            ${store.botRulesAndNotes.ifBlank { "لا توجد ملاحظات إضافية" }}

            === معارف التدريب (من قسم علّمه) ===
            ${buildKnowledgeBlock(knowledge)}
            === نهاية المعلومات الرسمية ===
        """.trimIndent()
        return content { text(instruction) }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content,
        structuredJson: Boolean = false
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            temperature = 0.25f
            if (structuredJson) {
                responseMimeType = "application/json"
                responseSchema = decisionSchema
                maxOutputTokens = 4096
            }
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        store: StoreProfile,
        knowledge: List<KnowledgeItem>,
        structuredJson: Boolean = false,
        block: suspend (GenerativeModel) -> T
    ): T {
        val sysInstruction = buildSystemInstruction(store, knowledge)
        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysInstruction, structuredJson)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysInstruction, structuredJson)
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamReply(
        store: StoreProfile,
        knowledge: List<KnowledgeItem>,
        history: List<TestChatMessage>,
        userMessage: String
    ): Flow<String> = flow {
        val chatHistory = history.takeLast(12).map { msg ->
            content(if (msg.fromBot) "model" else "user") {
                text(msg.text)
            }
        }
        val fullReply = runWithFallback(store, knowledge, structuredJson = false) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullReply.isBlank()) {
            throw IllegalStateException("لم يُرجِع البوت أي نص، يرجى المحاولة مجدداً.")
        }
    }

    suspend fun evaluateCustomerMessage(
        store: StoreProfile,
        knowledge: List<KnowledgeItem>,
        userMessage: String
    ): BotStructuredDecision {
        val jsonRaw = runWithFallback(store, knowledge, structuredJson = true) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(
                "رسالة الزبون:\n$userMessage\n\nقيّم الرسالة وأرجع JSON فقط حسب المخطط."
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonRaw.isBlank()) {
            throw IllegalStateException("لم يُرجِع النموذج قراراً.")
        }
        val obj = JSONObject(jsonRaw)
        return BotStructuredDecision(
            reply = obj.optString("reply", "").trim().ifBlank {
                "تكرم عينك، رح يحاكيك صاحب المتجر بأقرب وقت ليعطيك الجواب الأكيد."
            },
            needsHandoff = obj.optBoolean("needsHandoff", false),
            handoffReason = obj.optString("handoffReason", "").trim()
        )
    }

    suspend fun summarizeTrainingText(rawChatsOrDoc: String): String {
        val sys = content {
            text(
                """
                أنت خبير تنظيم معرفة لمتاجر التجارة الإلكترونية.
                استخرج من النص أو المحادثات القديمة التالية فقط:
                - الأسئلة الشائعة وإجاباتها
                - أسلوب الترحيب والرد المهذب
                - أي سياسات أو شروط متكررة
                اكتب الملخص بنقاط عربية مختصرة ومرتبة وجاهزة لتدريب بوت الرد التلقائي.
                """.trimIndent()
            )
        }
        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, sys, structuredJson = false)
        val buffer = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primary.generateContentStream(rawChatsOrDoc.take(7000)).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sys, structuredJson = false)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallback.generateContentStream(rawChatsOrDoc.take(7000)).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            }
        } catch (e: CancellationException) {
            throw e
        }
        val result = buffer.toString().trim()
        if (result.isBlank()) {
            throw IllegalStateException("لم يتم استخراج معلومات من النص، حاول إضافة نص أوضح.")
        }
        return result
    }
}
