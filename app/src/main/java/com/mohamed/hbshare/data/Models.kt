package com.mohamed.hbshare.data

data class HbSession(
    val sessionId: String,
    val embedUrl: String,
    val adminToken: String,
    val secret: String = "",
) {
    /** اسم موضوع الشات: الكود + سيكرت عشان محدش يخمن شات غرفة تانية. */
    fun chatKey(code: String): String = if (secret.isBlank()) code else "$code-$secret"
}

data class ChatMsg(
    val id: String,
    val name: String,
    val text: String,
    val ts: Long,
)

data class Participant(
    val id: String,
    val name: String,
)

class HbException(message: String) : Exception(message)

/** إعدادات جودة البث اللي بتتبعت مع طلب إنشاء الغرفة. */
data class StreamOptions(
    val width: Int,
    val height: Int,
    val fps: Int,
    val quality: String,
) {
    fun toJson(put: (String, Any) -> Unit) {
        put("width", width)
        put("height", height)
        put("fps", fps)
        put("quality", quality)
    }

    companion object {
        const val DEFAULT_RESOLUTION = 720
        const val DEFAULT_FPS = 30
        const val DEFAULT_QUALITY = "smooth"

        fun of(resolution: Int, fps: Int, quality: String): StreamOptions {
            val height = resolution.coerceIn(360, 1080)
            val width = when (height) {
                1080 -> 1920
                720 -> 1280
                480 -> 854
                else -> 1280
            }
            return StreamOptions(width, height, fps.coerceIn(24, 60), quality)
        }

        /** تقدير استهلاك المشاهد في الساعة بالميجا (تقريبي). */
        fun estimateMbPerHour(resolution: Int, fps: Int, quality: String): Int {
            val base = when (resolution) {
                1080 -> 1100.0
                480 -> 250.0
                else -> 540.0
            }
            val fpsFactor = when (fps) {
                24 -> 0.8
                60 -> 2.0
                else -> 1.0
            }
            val qualityFactor = when (quality) {
                "sharp" -> 3.0
                "blocky" -> 0.6
                else -> 1.0
            }
            return (base * fpsFactor * qualityFactor).toInt()
        }
    }
}
