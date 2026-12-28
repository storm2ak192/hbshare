package com.mohamed.hbshare

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohamed.hbshare.chat.ChatClient
import com.mohamed.hbshare.data.ApiConfig
import com.mohamed.hbshare.data.ChatMsg
import com.mohamed.hbshare.data.HbSession
import com.mohamed.hbshare.data.Participant
import com.mohamed.hbshare.data.Prefs
import com.mohamed.hbshare.data.RoomApi
import com.mohamed.hbshare.data.StreamOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { Home, Room }

data class UiState(
    val screen: Screen = Screen.Home,
    val name: String = "",
    val codeInput: String = "",
    val linkInput: String = "",
    val busy: Boolean = false,
    val error: String? = null,
    val roomCode: String = "",
    val session: HbSession? = null,
    val chat: List<ChatMsg> = emptyList(),
    val participants: List<Participant> = emptyList(),
    val controllerName: String? = null,
    val chatStatus: String = "",
    val myUserId: String? = null,
    val isHost: Boolean = false,
    val simpleMode: Boolean = false,
    val workerBase: String = ApiConfig.WORKER_BASE,
    val apiKey: String = "",
    val resolution: Int = StreamOptions.DEFAULT_RESOLUTION,
    val fps: Int = StreamOptions.DEFAULT_FPS,
    val quality: String = StreamOptions.DEFAULT_QUALITY,
) {
    val shareLink: String
        get() = if (roomCode.isBlank()) "" else
            if (session == null || session.secret.isBlank()) "hbshare://$roomCode"
            else "hbshare://$roomCode/${session.secret}"
}

class RoomViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(
        UiState(
            name = Prefs.name(app),
            workerBase = Prefs.workerBase(app),
            apiKey = Prefs.apiKey(app),
            resolution = Prefs.resolution(app),
            fps = Prefs.fps(app),
            quality = Prefs.quality(app),
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var chat: ChatClient? = null

    fun setName(v: String) {
        _state.update { it.copy(name = v) }
        Prefs.setName(getApplication(), v)
    }

    fun setCodeInput(v: String) {
        _state.update { it.copy(codeInput = v.uppercase().filter { c -> c.isLetterOrDigit() }.take(12)) }
    }

    fun setLinkInput(v: String) {
        _state.update { it.copy(linkInput = v.trim()) }
    }

    fun setWorkerBase(v: String) {
        _state.update { it.copy(workerBase = v.trim()) }
        Prefs.setWorkerBase(getApplication(), v)
    }

    fun setApiKey(v: String) {
        _state.update { it.copy(apiKey = v.trim()) }
        Prefs.setApiKey(getApplication(), v)
    }

    fun setResolution(v: Int) {
        _state.update { it.copy(resolution = v) }
        saveStreamOptions()
    }

    fun setFps(v: Int) {
        _state.update { it.copy(fps = v) }
        saveStreamOptions()
    }

    fun setQuality(v: String) {
        _state.update { it.copy(quality = v) }
        saveStreamOptions()
    }

    private fun saveStreamOptions() {
        val s = _state.value
        Prefs.setStreamOptions(getApplication(), s.resolution, s.fps, s.quality)
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun prefillCode(code: String) {
        _state.update { it.copy(codeInput = code.uppercase()) }
    }

    fun createRoom() {
        val s = _state.value
        if (s.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val created = RoomApi.createRoom(
                    s.workerBase,
                    s.apiKey,
                    StreamOptions.of(s.resolution, s.fps, s.quality),
                )
                enterRoom(created.code, created.session, isHost = true)
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "تعذر إنشاء الغرفة") }
            }
        }
    }

    fun joinByCode() {
        val s = _state.value
        val code = s.codeInput.trim().uppercase()
        if (code.length < 4) {
            _state.update { it.copy(error = "اكتب كود الغرفة (٦ حروف أو أرقام)") }
            return
        }
        if (s.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val session = RoomApi.joinRoom(s.workerBase, code, s.apiKey)
                enterRoom(code, session, isHost = false)
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "تعذر الانضمام") }
            }
        }
    }

    fun joinByLink() {
        val raw = _state.value.linkInput.trim()
        if (raw.isBlank()) {
            _state.update { it.copy(error = "الصق لينك الغرفة الأول") }
            return
        }
        val parsed = parseLink(raw)
        if (parsed != null) {
            val (code, secret) = parsed
            if (secret.isNotBlank()) {
                _state.update { it.copy(busy = true, error = null) }
                viewModelScope.launch {
                    try {
                        val session = RoomApi.joinRoom(_state.value.workerBase, code, _state.value.apiKey)
                        enterRoom(code, session, isHost = false)
                    } catch (e: Exception) {
                        _state.update { it.copy(busy = false, error = e.message ?: "تعذر الانضمام") }
                    }
                }
            } else {
                _state.update { it.copy(codeInput = code) }
                joinByCode()
            }
            return
        }
        if (raw.startsWith("http://") || raw.startsWith("https://")) {
            val chatKey = "L" + Integer.toHexString(raw.hashCode()).uppercase().take(8)
            enterRoom(chatKey, HbSession("", raw, "", ""), isHost = false)
            return
        }
        _state.update { it.copy(error = "اللينك ده مش مفهوم. لازم يبدأ بـ hbshare:// أو https://") }
    }

    private fun parseLink(raw: String): Pair<String, String>? {
        val lower = raw.lowercase()
        if (!lower.startsWith("hbshare://")) return null
        val rest = raw.substringAfter("hbshare://").trim().trim('/')
        val parts = rest.split('/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return null
        val code = parts[0].uppercase()
        val secret = if (parts.size > 1) parts[1] else ""
        return if (code.isBlank()) null else code to secret
    }

    private fun enterRoom(code: String, session: HbSession, isHost: Boolean) {
        chat?.close()
        val name = _state.value.name.trim().ifBlank { "ضيف" }
        val client = ChatClient(
            room = session.chatKey(code),
            myName = name,
            onMessage = { msg -> addMessage(msg) },
            onPresence = { list -> _state.update { it.copy(participants = list) } },
            onController = { who -> _state.update { it.copy(controllerName = who) } },
            onStatus = { st -> _state.update { it.copy(chatStatus = st) } },
        )
        chat = client
        client.connect()
        _state.update {
            it.copy(
                busy = false,
                screen = Screen.Room,
                roomCode = code,
                session = session,
                chat = emptyList(),
                participants = emptyList(),
                controllerName = null,
                myUserId = null,
                isHost = isHost,
                simpleMode = false,
                error = null,
            )
        }
    }

    private fun addMessage(msg: ChatMsg) {
        _state.update { st ->
            if (st.chat.any { it.id == msg.id }) st
            else st.copy(chat = (st.chat + msg).takeLast(200))
        }
    }

    fun send(text: String) {
        chat?.send(text)
    }

    fun onPlayerReady(userId: String) {
        _state.update { it.copy(myUserId = userId) }
    }

    fun onSimpleMode() {
        _state.update { it.copy(simpleMode = true) }
    }

    fun takeControl() {
        val s = _state.value
        val uid = s.myUserId
        val session = s.session
        if (uid.isNullOrBlank() || session == null || session.adminToken.isBlank()) {
            _state.update { it.copy(error = "لسه بيتوصل بالمتصفح… استنى ثانية وجرب تاني") }
            return
        }
        viewModelScope.launch {
            val ok = RoomApi.setControl(session.embedUrl, session.adminToken, uid)
            if (ok) {
                chat?.announceControl()
                _state.update { it.copy(controllerName = s.name.ifBlank { "ضيف" }) }
            } else {
                _state.update { it.copy(error = "مش قادر آخد التحكم دلوقتي. جرب تاني.") }
            }
        }
    }

    fun giveEveryoneControl() {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            RoomApi.giveEveryoneControl(session.embedUrl, session.adminToken)
            _state.update { it.copy(controllerName = null) }
        }
    }

    fun leaveRoom(endForAll: Boolean) {
        val s = _state.value
        chat?.close()
        chat = null
        if (endForAll) {
            viewModelScope.launch {
                RoomApi.closeRoom(s.workerBase, s.roomCode, s.session?.sessionId.orEmpty(), s.apiKey)
            }
        }
        _state.update {
            it.copy(
                screen = Screen.Home,
                session = null,
                roomCode = "",
                chat = emptyList(),
                participants = emptyList(),
                controllerName = null,
                myUserId = null,
                simpleMode = false,
            )
        }
    }

    override fun onCleared() {
        chat?.close()
        chat = null
        super.onCleared()
    }
}
