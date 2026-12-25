package com.example.data.remote

import android.util.Log
import com.example.data.model.TelegramBotInfo
import com.example.data.model.TelegramIncomingUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "TelegramBotClient"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

class TelegramBotClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(token: String): String = "https://api.telegram.org/bot${token.trim()}"

    suspend fun verifyBot(token: String): Result<TelegramBotInfo> = withContext(Dispatchers.IO) {
        try {
            val trimmed = token.trim()
            if (trimmed.length < 20 || !trimmed.contains(":")) {
                return@withContext Result.failure(
                    IllegalArgumentException("صيغة التوكن غير صحيحة. انسخ التوكن الكامل من @BotFather.")
                )
            }

            val meRequest = Request.Builder()
                .url("${baseUrl(trimmed)}/getMe")
                .get()
                .build()
            val meBody = client.newCall(meRequest).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(extractTelegramError(raw, "التوكن غير صالح أو تم إلغاؤه."))
                    )
                }
                raw
            }
            val meJson = JSONObject(meBody)
            if (!meJson.optBoolean("ok", false)) {
                return@withContext Result.failure(
                    IllegalStateException(meJson.optString("description", "فشل التحقق من البوت."))
                )
            }
            val result = meJson.getJSONObject("result")
            val botId = result.getLong("id")
            val username = result.optString("username", "")
            val firstName = result.optString("first_name", username)

            var webhookUrl = ""
            var pendingUpdates = 0
            try {
                val whRequest = Request.Builder()
                    .url("${baseUrl(trimmed)}/getWebhookInfo")
                    .get()
                    .build()
                client.newCall(whRequest).execute().use { whResp ->
                    val whRaw = whResp.body?.string().orEmpty()
                    if (whResp.isSuccessful && whRaw.isNotBlank()) {
                        val whJson = JSONObject(whRaw)
                        if (whJson.optBoolean("ok", false)) {
                            val whResult = whJson.getJSONObject("result")
                            webhookUrl = whResult.optString("url", "")
                            pendingUpdates = whResult.optInt("pending_update_count", 0)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read webhook info", e)
            }

            Result.success(
                TelegramBotInfo(
                    id = botId,
                    username = username,
                    firstName = firstName,
                    webhookUrl = webhookUrl,
                    pendingUpdateCount = pendingUpdates
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "verifyBot failed", e)
            Result.failure(IllegalStateException("تعذّر الاتصال بخوادم تلجرام: ${e.localizedMessage ?: "خطأ شبكة"}"))
        }
    }

    suspend fun setWebhook(token: String, webhookUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanUrl = webhookUrl.trim()
            if (!cleanUrl.startsWith("https://")) {
                return@withContext Result.failure(
                    IllegalArgumentException("رابط الـ Webhook يجب أن يبدأ بـ https://")
                )
            }
            val payload = JSONObject().apply {
                put("url", cleanUrl)
                put("allowed_updates", JSONArray(listOf("message")))
            }.toString()

            val request = Request.Builder()
                .url("${baseUrl(token)}/setWebhook")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(extractTelegramError(raw, "فشل تسجيل الـ Webhook."))
                    )
                }
                val json = JSONObject(raw)
                if (!json.optBoolean("ok", false)) {
                    return@withContext Result.failure(
                        IllegalStateException(json.optString("description", "فشل تسجيل الـ Webhook."))
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "setWebhook failed", e)
            Result.failure(IllegalStateException("تعذّر تسجيل الـ Webhook: ${e.localizedMessage ?: "خطأ"}"))
        }
    }

    suspend fun deleteWebhook(token: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("drop_pending_updates", false)
            }.toString()
            val request = Request.Builder()
                .url("${baseUrl(token)}/deleteWebhook")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(extractTelegramError(raw, "تعذّر إلغاء الـ Webhook."))
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteWebhook failed", e)
            Result.failure(e)
        }
    }

    suspend fun getUpdates(
        token: String,
        offset: Long
    ): Result<List<TelegramIncomingUpdate>> = withContext(Dispatchers.IO) {
        try {
            val url = "${baseUrl(token)}/getUpdates?offset=$offset&timeout=10&allowed_updates=%5B%22message%22%5D"
            val request = Request.Builder()
                .url(url)
                .get()
                .build()
            val raw = client.newCall(request).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(extractTelegramError(body, "تعذّر جلب رسائل تلجرام."))
                    )
                }
                body
            }
            val root = JSONObject(raw)
            if (!root.optBoolean("ok", false)) {
                return@withContext Result.failure(
                    IllegalStateException(root.optString("description", "فشل قراءة التحديثات."))
                )
            }
            val arr = root.optJSONArray("result") ?: JSONArray()
            val updates = mutableListOf<TelegramIncomingUpdate>()
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val updateId = item.optLong("update_id", 0L)
                val message = item.optJSONObject("message") ?: continue
                val text = message.optString("text", "")
                if (text.isBlank()) continue
                val chat = message.optJSONObject("chat") ?: continue
                val chatId = chat.optLong("id", 0L)
                val from = message.optJSONObject("from")
                val firstName = from?.optString("first_name", "").orEmpty()
                val username = from?.optString("username", "").orEmpty()
                val senderName = when {
                    firstName.isNotBlank() -> firstName
                    username.isNotBlank() -> "@$username"
                    else -> "زبون تلجرام"
                }
                val senderHandle = if (username.isNotBlank()) "@$username" else "$chatId"
                if (updateId > 0L && chatId != 0L) {
                    updates.add(
                        TelegramIncomingUpdate(
                            updateId = updateId,
                            chatId = chatId,
                            senderName = senderName,
                            senderHandle = senderHandle,
                            text = text
                        )
                    )
                }
            }
            Result.success(updates)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getUpdates failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        token: String,
        chatId: Long,
        text: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("chat_id", chatId)
                put("text", text)
            }.toString()
            val request = Request.Builder()
                .url("${baseUrl(token)}/sendMessage")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(extractTelegramError(raw, "فشل إرسال الرد عبر تلجرام."))
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "sendMessage failed", e)
            Result.failure(e)
        }
    }

    private fun extractTelegramError(rawBody: String, fallback: String): String {
        return try {
            val json = JSONObject(rawBody)
            val desc = json.optString("description", "")
            when {
                "Unauthorized" in desc -> "التوكن غير صحيح (Unauthorized). تأكد من نسخه من @BotFather."
                "Conflict" in desc && "webhook" in desc.lowercase() -> "البوت مربوط بـ Webhook حالياً. ألغِ الـ Webhook لتفعيل الرد المباشر."
                desc.isNotBlank() -> desc
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }
}
