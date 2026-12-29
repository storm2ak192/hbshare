package com.mohamed.hbshare.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * مصدر الجلسات: إما الـWorker (الوضع العادي، المفتاح بعيد عن التطبيق)
 * أو هايبربيم مباشرة بمفتاح من الإعدادات (وضع اختبار).
 */
object RoomApi {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val JSON = "application/json; charset=utf-8".toMediaType()

    data class Created(val code: String, val session: HbSession)

    suspend fun createRoom(
        workerBase: String,
        apiKey: String,
        options: StreamOptions = StreamOptions.of(
            StreamOptions.DEFAULT_RESOLUTION,
            StreamOptions.DEFAULT_FPS,
            StreamOptions.DEFAULT_QUALITY,
        ),
    ): Created = withContext(Dispatchers.IO) {
        if (ApiConfig.workerConfigured(workerBase)) {
            val body = JSONObject().apply { options.toJson { k, v -> put(k, v) } }
            val request = Request.Builder()
                .url("${workerBase.trimEnd('/')}/room")
                .addHeader("X-App-Key", ApiConfig.WORKER_APP_KEY)
                .post(body.toString().toRequestBody(JSON))
                .build()
            val json = execute(request)
            val code = json.optString("code")
            val embed = json.optString("embed_url")
            if (code.isBlank() || embed.isBlank()) throw HbException("رد الـWorker غير مكتمل (code/embed_url).")
            Created(code, HbSession(json.optString("session_id"), embed, json.optString("admin_token"), json.optString("secret")))
        } else {
            val code = randomCode()
            Created(code, startDirect(code, apiKey, options))
        }
    }

    suspend fun joinRoom(workerBase: String, code: String, apiKey: String): HbSession =
        withContext(Dispatchers.IO) {
            if (ApiConfig.workerConfigured(workerBase)) {
                val request = Request.Builder()
                    .url("${workerBase.trimEnd('/')}/room/$code")
                    .addHeader("X-App-Key", ApiConfig.WORKER_APP_KEY)
                    .get()
                    .build()
                val json = execute(request)
                val embed = json.optString("embed_url")
                if (embed.isBlank()) throw HbException("الغرفة دي مش موجودة. اتأكد من الكود.")
                HbSession(json.optString("session_id"), embed, json.optString("admin_token"), json.optString("secret"))
            } else {
                startDirect(
                    code,
                    apiKey,
                    StreamOptions.of(
                        StreamOptions.DEFAULT_RESOLUTION,
                        StreamOptions.DEFAULT_FPS,
                        StreamOptions.DEFAULT_QUALITY,
                    ),
                )
            }
        }

    suspend fun closeRoom(workerBase: String, code: String, sessionId: String, apiKey: String): Boolean =
        withContext(Dispatchers.IO) {
            if (ApiConfig.workerConfigured(workerBase)) {
                val request = Request.Builder()
                    .url("${workerBase.trimEnd('/')}/room/$code")
                    .addHeader("X-App-Key", ApiConfig.WORKER_APP_KEY)
                    .delete()
                    .build()
                runCatching { http.newCall(request).execute().use { it.isSuccessful } }.getOrDefault(false)
            } else {
                runCatching { endDirect(sessionId, apiKey) }.getOrDefault(false)
            }
        }


    /**
     * نقل التحكم: إلغاء صلاحية control من الكل ما عدا المستخدم ده، وبعدين تأكيدها له.
     * بنستخدم REST بتاع الجلسة (addRoles/removeRoles) بالـadmin_token لأن دوال الـSDK
     * بترجع خطأ cbor مع السيرفر الحالي، والـREST بيرد {"r":true}.
     */
    suspend fun setControl(embedUrl: String, adminToken: String, userId: String): Boolean =
        withContext(Dispatchers.IO) {
            if (embedUrl.isBlank() || adminToken.isBlank() || userId.isBlank()) return@withContext false
            val base = embedUrl.substringBefore('?')
            val revoke = postSession(base, "/removeRoles", adminToken, "[[\"$userId\"],[\"control\"],true]")
            val grant = postSession(base, "/addRoles", adminToken, "[[\"$userId\"],[\"control\"],false]")
            revoke && grant
        }

    suspend fun giveEveryoneControl(embedUrl: String, adminToken: String): Boolean =
        withContext(Dispatchers.IO) {
            if (embedUrl.isBlank() || adminToken.isBlank()) return@withContext false
            postSession(embedUrl.substringBefore('?'), "/addRoles", adminToken, "[[],[\"control\"],true]")
        }

    private fun postSession(base: String, path: String, adminToken: String, body: String): Boolean {
        val request = Request.Builder()
            .url(base + path)
            .addHeader("Authorization", "Bearer $adminToken")
            .post(body.toRequestBody(JSON))
            .build()
        return runCatching { http.newCall(request).execute().use { it.isSuccessful } }.getOrDefault(false)
    }

    private fun execute(request: Request): JSONObject {
        http.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errJson = runCatching { JSONObject(body) }.getOrNull()
                val errCode = errJson?.optString("error").orEmpty()
                val errMsg = errJson?.optString("message").orEmpty()
                val hyperbeamBusy = errCode.contains("vm_requests") ||
                    errMsg.contains("rate-limit", true) ||
                    errMsg.contains("rate limit", true)

                throw HbException(
                    when {
                        resp.code == 401 || errCode.contains("app_key", true) || errCode.contains("unauthorized", true) ->
                            "التطبيق نسخة قديمة، نزّل آخر نسخة."
                        resp.code == 429 && (errCode.contains("max_concurrent") || errMsg.contains("max_concurrent", true)) ->
                            "كل الغرف مشغولة دلوقتي (3 غرف شغالة كحد أقصى).\nاقفل غرفة أو جرب بعد شوية."
                        resp.code == 429 && hyperbeamBusy ->
                            "هايبربيم مشغولة دلوقتي (طلبات كتير في وقت قصير).\nاستنى دقيقة وجرب تاني."
                        resp.code == 429 ->
                            "الحد المسموح من الغرف خلص.\nجرب تاني بعد شوية."
                        resp.code == 404 -> "الغرفة دي مش موجودة. اتأكد من الكود."
                        resp.code == 401 || resp.code == 403 -> "الغرفة مش مسموحة ($resp.code)."
                        else -> "فشل الطلب (${resp.code}): ${body.take(140)}"
                    }
                )
            }
            return runCatching { JSONObject(body) }.getOrElse { throw HbException("رد غير مفهوم من السيرفر.") }
        }
    }

    private fun startDirect(tag: String, apiKey: String, options: StreamOptions): HbSession {
        if (apiKey.isBlank() || apiKey == "HB_API_KEY_PLACEHOLDER") {
            throw HbException("مفيش سيرفر غرف مضبوط ومفيش مفتاح. افتح الإعدادات.")
        }
        val payload = JSONObject().apply {
            put("tag", tag)
            put("region", ApiConfig.REGION)
            put("width", options.width)
            put("height", options.height)
            put("fps", options.fps)
            put("quality", JSONObject().put("mode", options.quality))
            put("adblock", true)
            put("start_url", "about:blank")
            put("timeout", JSONObject().put("offline", ApiConfig.OFFLINE_TIMEOUT_SECONDS))
            put("locale", JSONObject().put("language", "ar,en").put("country", "EG"))
        }
        val request = Request.Builder()
            .url("${ApiConfig.ENGINE_URL}/vm")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody(JSON))
            .build()
        val json = execute(request)
        return HbSession(json.optString("session_id"), json.optString("embed_url"), json.optString("admin_token"), json.optString("secret"))
    }

    private fun endDirect(sessionId: String, apiKey: String): Boolean {
        if (sessionId.isBlank()) return false
        val request = Request.Builder()
            .url("${ApiConfig.ENGINE_URL}/vm/$sessionId")
            .addHeader("Authorization", "Bearer $apiKey")
            .delete()
            .build()
        return http.newCall(request).execute().use { it.isSuccessful }
    }

    fun randomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet.random() }.joinToString("")
    }
}
