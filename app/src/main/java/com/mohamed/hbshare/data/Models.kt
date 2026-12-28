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
