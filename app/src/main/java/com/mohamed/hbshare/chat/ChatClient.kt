package com.mohamed.hbshare.chat

import com.mohamed.hbshare.data.ApiConfig
import com.mohamed.hbshare.data.ChatMsg
import com.mohamed.hbshare.data.Participant
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.net.ssl.SSLContext

/**
 * شات الغرفة والحضور عبر بروكر MQTT عام مجاني (بدون حساب ولا كارت).
 * موضوعات الغرفة:  hbshare/v1/<code>/msg  و  /p/<clientId>  و  /ctrl
 */
class ChatClient(
    private val room: String,
    private val myName: String,
    private val onMessage: (ChatMsg) -> Unit,
    private val onPresence: (List<Participant>) -> Unit,
    private val onController: (String?) -> Unit,
    private val onStatus: (String) -> Unit,
) {
    private val clientId = "hbs_" + UUID.randomUUID().toString().replace("-", "").take(12)
    private val base = "${ApiConfig.TOPIC_ROOT}/$room"
    private var client: MqttAsyncClient? = null
    private val presence = LinkedHashMap<String, Participant>()
    private val history = ArrayList<ChatMsg>()
    @Volatile private var connected = false
    @Volatile private var closed = false

    fun connect() {
        Thread {
            if (!tryConnect(ApiConfig.MQTT_URI)) {
                tryConnect(ApiConfig.MQTT_FALLBACK_URI)
            }
        }.apply { isDaemon = true }.start()
    }

    private fun tryConnect(uri: String): Boolean {
        return try {
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                isAutomaticReconnect = true
                connectionTimeout = 12
                keepAliveInterval = 30
                setWill("$base/p/$clientId", ByteArray(0), 1, true)
                if (uri.startsWith("ssl")) {
                    socketFactory = SSLContext.getInstance("TLS").apply { init(null, null, null) }.socketFactory
                }
            }
            val c = MqttAsyncClient(uri, clientId, MemoryPersistence())
            c.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    connected = true
                    onStatus("الشات متصل")
                    subscribe(c)
                    publishPresence(c)
                }

                override fun connectionLost(cause: Throwable?) {
                    connected = false
                    onStatus("الشات بيحاول يتصل…")
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    if (topic == null || message == null) return
                    handle(topic, String(message.payload))
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })
            c.connect(options).waitForCompletion(15000)
            client = c
            true
        } catch (e: Exception) {
            onStatus("الشات مش متاح دلوقتي")
            false
        }
    }

    private fun subscribe(c: MqttAsyncClient) {
        runCatching {
            c.subscribe(
                arrayOf("$base/msg", "$base/p/+", "$base/ctrl", "$base/hist"),
                intArrayOf(0, 1, 1, 1)
            )
        }
    }

    private fun publishPresence(c: MqttAsyncClient) {
        val payload = JSONObject().put("id", clientId).put("n", myName).toString()
        runCatching {
            c.publish("$base/p/$clientId", MqttMessage(payload.toByteArray()).apply {
                qos = 1
                isRetained = true
            })
        }
    }

    private fun handle(topic: String, payload: String) {
        if (payload.isBlank()) {
            // رسالة presence محذوفة
            if (topic.contains("/p/")) {
                presence.remove(topic.substringAfterLast('/'))
                onPresence(presence.values.toList())
            }
            return
        }
        try {
            when {
                topic.endsWith("/msg") -> {
                    val o = JSONObject(payload)
                    val msg = ChatMsg(
                        id = o.optString("id"),
                        name = o.optString("n"),
                        text = o.optString("t"),
                        ts = o.optLong("ts", System.currentTimeMillis()),
                    )
                    if (msg.text.isNotBlank()) {
                        remember(msg)
                        onMessage(msg)
                    }
                }
                topic.contains("/p/") -> {
                    val o = JSONObject(payload)
                    presence[o.optString("id")] = Participant(o.optString("id"), o.optString("n"))
                    onPresence(presence.values.toList())
                }
                topic.endsWith("/ctrl") -> {
                    val o = JSONObject(payload)
                    onController(o.optString("n").ifBlank { null })
                }
                topic.endsWith("/hist") -> {
                    val arr = JSONArray(payload)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val msg = ChatMsg(
                            o.optString("id"), o.optString("n"), o.optString("t"), o.optLong("ts")
                        )
                        if (msg.text.isNotBlank()) onMessage(msg)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun remember(msg: ChatMsg) {
        if (history.any { it.id == msg.id }) return
        history.add(msg)
        while (history.size > 40) history.removeAt(0)
    }

    fun send(text: String) {
        val c = client ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val msg = ChatMsg(
            id = UUID.randomUUID().toString(),
            name = myName,
            text = trimmed.take(500),
            ts = System.currentTimeMillis(),
        )
        remember(msg)
        runCatching {
            c.publish("$base/msg", MqttMessage(JSONObject().apply {
                put("id", msg.id); put("n", msg.name); put("t", msg.text); put("ts", msg.ts)
            }.toString().toByteArray()).apply { qos = 0 })
        }
        val arr = JSONArray()
        history.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id); put("n", it.name); put("t", it.text); put("ts", it.ts)
            })
        }
        runCatching {
            c.publish("$base/hist", MqttMessage(arr.toString().toByteArray()).apply {
                qos = 0
                isRetained = true
            })
        }
        onMessage(msg)
    }

    fun announceControl() {
        val c = client ?: return
        runCatching {
            c.publish("$base/ctrl", MqttMessage(JSONObject().put("n", myName).toString().toByteArray()).apply {
                qos = 1
                isRetained = true
            })
        }
    }

    fun isConnected(): Boolean = connected

    fun close() {
        closed = true
        val c = client ?: return
        client = null
        Thread {
            runCatching {
                c.publish("$base/p/$clientId", MqttMessage(ByteArray(0)).apply {
                    qos = 1
                    isRetained = true
                })
            }
            runCatching { c.disconnectForcibly(500, 500) }
            runCatching { c.close() }
        }.apply { isDaemon = true }.start()
    }
}
