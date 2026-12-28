package com.mohamed.hbshare.data

import android.content.Context

object Prefs {
    private const val FILE = "hbshare_prefs"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun workerBase(ctx: Context): String {
        val saved = sp(ctx).getString("worker_base", "").orEmpty()
        return if (saved.isNotBlank()) saved else ApiConfig.WORKER_BASE
    }

    fun setWorkerBase(ctx: Context, base: String) {
        sp(ctx).edit().putString("worker_base", base.trim()).apply()
    }

    fun apiKey(ctx: Context): String {
        val saved = sp(ctx).getString("api_key", "").orEmpty()
        return if (saved.isNotBlank()) saved else ""
    }

    fun setApiKey(ctx: Context, key: String) {
        sp(ctx).edit().putString("api_key", key.trim()).apply()
    }

    fun resolution(ctx: Context): Int = sp(ctx).getInt("resolution", StreamOptions.DEFAULT_RESOLUTION)

    fun fps(ctx: Context): Int = sp(ctx).getInt("fps", StreamOptions.DEFAULT_FPS)

    fun quality(ctx: Context): String = sp(ctx).getString("quality", StreamOptions.DEFAULT_QUALITY) ?: StreamOptions.DEFAULT_QUALITY

    fun setStreamOptions(ctx: Context, resolution: Int, fps: Int, quality: String) {
        sp(ctx).edit().putInt("resolution", resolution).putInt("fps", fps).putString("quality", quality).apply()
    }

    fun name(ctx: Context): String = sp(ctx).getString("name", "").orEmpty()

    fun setName(ctx: Context, name: String) {
        sp(ctx).edit().putString("name", name.trim()).apply()
    }
}
