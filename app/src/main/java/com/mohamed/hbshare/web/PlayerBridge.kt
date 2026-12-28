package com.mohamed.hbshare.web

/** جسر بسيط بين الواجهة وصفحة المشغل جوه الـWebView. */
object PlayerBridge {
    @Volatile
    var evaluate: ((String) -> Unit)? = null

    fun takeControl() {
        evaluate?.invoke("window.hbs && window.hbs.takeControl();")
    }

    fun giveEveryoneControl() {
        evaluate?.invoke("window.hbs && window.hbs.giveEveryoneControl();")
    }

    fun setVolume(volume: Float) {
        evaluate?.invoke("window.hbs && window.hbs.setVolume($volume);")
    }
}
