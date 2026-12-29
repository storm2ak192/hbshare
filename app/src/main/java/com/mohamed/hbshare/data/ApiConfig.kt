package com.mohamed.hbshare.data

/**
 * كل الإعدادات القابلة للتغيير في مكان واحد.
 *
 * WORKER_BASE: لينك الـCloudflare Worker بتاع الغرف (هو اللي شايل مفتاح هايبربيم،
 * مش التطبيق). لو سايبه فاضي أو زي ما هو، التطبيق بيكلم هايبربيم مباشرة بمفتاح
 * بيتحط من الإعدادات — ده للاختبار بس.
 */
object ApiConfig {
    const val WORKER_BASE = "https://hb-rooms.topzen19.workers.dev"

    /**
     * مفتاح التطبيق اللي بيتبعت في هيدر X-App-Key للـWorker.
     * القيمة الحقيقية بتتحط وقت البناء من GitHub Secret (WORKER_APP_KEY)
     * عشان متتكتبش في ريبو عام.
     */
    const val WORKER_APP_KEY = "WORKER_APP_KEY_PLACEHOLDER"

    const val ENGINE_URL = "https://engine.hyperbeam.com/v0"

    // شات الغرفة: بروكر MQTT عام مجاني بدون حساب ولا كارت.
    const val MQTT_URI = "ssl://broker.hivemq.com:8883"
    const val MQTT_FALLBACK_URI = "tcp://broker.hivemq.com:1883"
    const val TOPIC_ROOT = "hbshare/v1"

    const val REGION = "NA"
    const val WIDTH = 1280
    const val HEIGHT = 720
    const val FPS = 30
    const val OFFLINE_TIMEOUT_SECONDS = 900

    fun workerConfigured(base: String): Boolean =
        base.isNotBlank() && !base.contains("PLACEHOLDER")
}
