package com.example.network

import com.example.data.CoinPackage
import com.example.data.ConnectionStatus
import com.example.data.GlobalLeaderboardEntry
import com.example.game.GameEngine
import com.example.game.OnlineCoinDto
import com.example.game.OnlineFoodDto
import com.example.game.OnlinePowerUpDto
import com.example.game.OnlineSnakeDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class OnlineLobbyState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val roomCode: String = "",
    val playersCount: Int = 0,
    val pingMs: Int = 0,
    val errorMessage: String = "",
    val serverDate: String = "",
    val inMatch: Boolean = false
)

/**
 * Real OkHttp WebSocket client connecting MARSTAN to a server-authoritative backend.
 * Zero fake bots: when disconnected or unconfigured, reports honest status.
 */
class OnlineGameClient(
    private val gameEngine: GameEngine,
    private val onServerEconomySync: (coins: Int, unlockedSkins: Set<String>, serverDate: String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    private val _lobbyState = MutableStateFlow(OnlineLobbyState())
    val lobbyState: StateFlow<OnlineLobbyState> = _lobbyState.asStateFlow()

    private var webSocket: WebSocket? = null
    private var currentWsUrl: String = ""
    private var currentNickname: String = ""
    private var currentSkinId: String = ""
    private var sessionToken: String? = null
    private var shouldReconnect = false
    private var reconnectJob: Job? = null
    private var pingJob: Job? = null

    fun isValidWsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.startsWith("wss://") || trimmed.startsWith("ws://localhost") ||
            trimmed.startsWith("ws://127.0.0.1") || trimmed.startsWith("ws://10.0.2.2") ||
            trimmed.startsWith("ws://")
    }

    private fun wsToHttpBase(wsUrl: String): String {
        val clean = wsUrl.trim().trimEnd('/')
        return when {
            clean.startsWith("wss://") -> "https://" + clean.removePrefix("wss://")
            clean.startsWith("ws://") -> "http://" + clean.removePrefix("ws://")
            else -> clean
        }
    }

    fun connect(rawUrl: String, nickname: String, skinId: String) {
        val cleaned = rawUrl.trim()
        if (!isValidWsUrl(cleaned)) {
            _lobbyState.value = _lobbyState.value.copy(
                status = ConnectionStatus.ERROR,
                errorMessage = "آدرس سرور نامعتبر است (باید با wss:// یا ws:// شروع شود)"
            )
            gameEngine.connectionStatus = ConnectionStatus.ERROR
            return
        }

        disconnect()
        currentWsUrl = cleaned
        currentNickname = nickname.trim().ifEmpty { "بازیکن" }
        currentSkinId = skinId
        shouldReconnect = true
        openSocket(isReconnect = false)
    }

    private fun openSocket(isReconnect: Boolean) {
        val status = if (isReconnect) ConnectionStatus.RECONNECTING else ConnectionStatus.CONNECTING
        _lobbyState.value = _lobbyState.value.copy(status = status, errorMessage = "")
        gameEngine.connectionStatus = status

        val request = Request.Builder().url(currentWsUrl).build()
        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val hello = JSONObject().apply {
                    put("type", "hello")
                    put("nickname", currentNickname)
                    put("skinId", currentSkinId)
                    sessionToken?.let { put("token", it) }
                }
                webSocket.send(hello.toString())
                _lobbyState.value = _lobbyState.value.copy(
                    status = ConnectionStatus.CONNECTED,
                    errorMessage = ""
                )
                gameEngine.connectionStatus = ConnectionStatus.CONNECTED
                startPingLoop()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleServerMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _lobbyState.value = _lobbyState.value.copy(
                    status = ConnectionStatus.ERROR,
                    errorMessage = t.message ?: "اتصال برقرار نشد"
                )
                gameEngine.connectionStatus = ConnectionStatus.ERROR
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                pingJob?.cancel()
                if (shouldReconnect) {
                    scheduleReconnect()
                } else {
                    _lobbyState.value = _lobbyState.value.copy(status = ConnectionStatus.DISCONNECTED, inMatch = false)
                    gameEngine.connectionStatus = ConnectionStatus.DISCONNECTED
                }
            }
        })
    }

    private fun startPingLoop() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (webSocket != null) {
                val ping = JSONObject().apply {
                    put("type", "ping")
                    put("ts", System.currentTimeMillis())
                }
                webSocket?.send(ping.toString())
                delay(3000L)
            }
        }
    }

    private fun scheduleReconnect() {
        if (!shouldReconnect) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3000L)
            if (shouldReconnect) openSocket(isReconnect = true)
        }
    }

    fun requestQuickMatch() {
        sendJson(JSONObject().put("type", "quick_match"))
    }

    fun requestCreateRoom() {
        sendJson(JSONObject().put("type", "create_room"))
    }

    fun requestJoinRoom(roomCode: String) {
        sendJson(JSONObject().apply {
            put("type", "join_room")
            put("code", roomCode.trim().uppercase())
        })
    }

    fun sendInput(angleRad: Float, boosting: Boolean) {
        val ws = webSocket ?: return
        val obj = JSONObject().apply {
            put("type", "input")
            put("angle", angleRad.toDouble())
            put("boosting", boosting)
        }
        ws.send(obj.toString())
    }

    fun sendActivateFoodMagnet() {
        sendJson(JSONObject().put("type", "activate_food_magnet"))
    }

    private fun sendJson(obj: JSONObject) {
        webSocket?.send(obj.toString())
    }

    private fun handleServerMessage(raw: String) {
        try {
            val msg = JSONObject(raw)
            when (msg.optString("type")) {
                "welcome" -> {
                    sessionToken = msg.optString("sessionToken").ifEmpty { sessionToken }
                    val serverDate = msg.optString("serverDate")
                    val coins = msg.optInt("coins", -1)
                    val unlockedArr = msg.optJSONArray("unlockedSkins")
                    val unlocked = HashSet<String>()
                    if (unlockedArr != null) {
                        for (i in 0 until unlockedArr.length()) unlocked.add(unlockedArr.getString(i))
                    }
                    _lobbyState.value = _lobbyState.value.copy(serverDate = serverDate)
                    if (coins >= 0) onServerEconomySync(coins, unlocked, serverDate)
                }

                "room_joined" -> {
                    val code = msg.optString("roomCode")
                    val radius = msg.optDouble("arenaRadius", 8500.0).toFloat()
                    val count = msg.optInt("playersCount", 1)
                    gameEngine.startOnlineSession(code, radius)
                    _lobbyState.value = _lobbyState.value.copy(
                        roomCode = code,
                        playersCount = count,
                        inMatch = true
                    )
                }

                "state" -> {
                    val yourId = msg.optInt("yourId", -1)
                    val timeSec = msg.optDouble("timeSec", 0.0).toFloat()
                    val sArr = msg.optJSONArray("snakes")
                    val snakes = ArrayList<OnlineSnakeDto>()
                    if (sArr != null) {
                        for (i in 0 until sArr.length()) {
                            val o = sArr.getJSONObject(i)
                            val sxArr = o.optJSONArray("segX")
                            val syArr = o.optJSONArray("segY")
                            val len = minOf(sxArr?.length() ?: 0, syArr?.length() ?: 0)
                            val sx = FloatArray(len) { idx -> sxArr!!.optDouble(idx, 0.0).toFloat() }
                            val sy = FloatArray(len) { idx -> syArr!!.optDouble(idx, 0.0).toFloat() }
                            snakes.add(
                                OnlineSnakeDto(
                                    id = o.optInt("id"),
                                    name = o.optString("name", "بازیکن"),
                                    skinId = o.optString("skinId", "persian_emerald"),
                                    alive = o.optBoolean("alive", true),
                                    headX = o.optDouble("hx", 0.0).toFloat(),
                                    headY = o.optDouble("hy", 0.0).toFloat(),
                                    angle = o.optDouble("angle", 0.0).toFloat(),
                                    score = o.optInt("score", 0),
                                    length = o.optInt("length", 14),
                                    boosting = o.optBoolean("boosting", false),
                                    shieldSec = o.optDouble("shieldSec", 0.0).toFloat(),
                                    coinMagnetSec = o.optDouble("coinMagnetSec", 0.0).toFloat(),
                                    turboSec = o.optDouble("turboSec", 0.0).toFloat(),
                                    foodMagnetSec = o.optDouble("foodMagnetSec", 0.0).toFloat(),
                                    foodMagnetCooldownSec = o.optDouble("foodMagnetCooldownSec", 0.0).toFloat(),
                                    invisibilitySec = o.optDouble("invisibilitySec", 0.0).toFloat(),
                                    segX = sx,
                                    segY = sy
                                )
                            )
                        }
                    }

                    val fArr = msg.optJSONArray("food")
                    val food = ArrayList<OnlineFoodDto>()
                    if (fArr != null) {
                        for (i in 0 until fArr.length()) {
                            val o = fArr.getJSONObject(i)
                            food.add(
                                OnlineFoodDto(
                                    x = o.optDouble("x").toFloat(),
                                    y = o.optDouble("y").toFloat(),
                                    radius = o.optDouble("r", 5.5).toFloat(),
                                    value = o.optInt("v", 1),
                                    colorArgb = o.optInt("c", 0xFF00F5A0.toInt()),
                                    isDeathOrb = o.optBoolean("d", false)
                                )
                            )
                        }
                    }

                    val cArr = msg.optJSONArray("coins")
                    val coins = ArrayList<OnlineCoinDto>()
                    if (cArr != null) {
                        for (i in 0 until cArr.length()) {
                            val o = cArr.getJSONObject(i)
                            coins.add(OnlineCoinDto(o.optDouble("x").toFloat(), o.optDouble("y").toFloat(), o.optInt("v", 5)))
                        }
                    }

                    val pArr = msg.optJSONArray("powerUps")
                    val pus = ArrayList<OnlinePowerUpDto>()
                    if (pArr != null) {
                        for (i in 0 until pArr.length()) {
                            val o = pArr.getJSONObject(i)
                            pus.add(OnlinePowerUpDto(o.optDouble("x").toFloat(), o.optDouble("y").toFloat(), o.optString("t", "SHIELD")))
                        }
                    }

                    gameEngine.applyOnlineSnapshot(yourId, snakes, food, coins, pus, timeSec)
                    _lobbyState.value = _lobbyState.value.copy(playersCount = snakes.size)
                }

                "game_over" -> {
                    gameEngine.applyOnlineGameOver(
                        finalScore = msg.optInt("finalScore", 0),
                        maxLength = msg.optInt("maxLength", 14),
                        finalRank = msg.optInt("finalRank", 1),
                        coinsEarned = msg.optInt("coinsEarned", 0),
                        kills = msg.optInt("kills", 0)
                    )
                    val total = msg.optInt("totalCoins", -1)
                    if (total >= 0) {
                        onServerEconomySync(total, emptySet(), _lobbyState.value.serverDate)
                    }
                }

                "pong" -> {
                    val sentTs = msg.optLong("ts", 0L)
                    if (sentTs > 0L) {
                        val rtt = (System.currentTimeMillis() - sentTs).toInt().coerceIn(1, 9999)
                        gameEngine.pingMs = rtt
                        _lobbyState.value = _lobbyState.value.copy(pingMs = rtt)
                    }
                }

                "error" -> {
                    val err = when (msg.optString("code")) {
                        "room_not_found" -> "اتاقی با این کد یافت نشد"
                        else -> "خطای سرور"
                    }
                    _lobbyState.value = _lobbyState.value.copy(errorMessage = err)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun fetchLeaderboard(rawWsUrl: String, period: String, onResult: (List<GlobalLeaderboardEntry>, Boolean) -> Unit) {
        if (!isValidWsUrl(rawWsUrl)) {
            onResult(emptyList(), false)
            return
        }
        val base = wsToHttpBase(rawWsUrl)
        scope.launch {
            try {
                val safePeriod = if (period == "weekly") "weekly" else "all"
                val req = Request.Builder().url("$base/api/leaderboard?period=$safePeriod").build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        onResult(emptyList(), false)
                        return@launch
                    }
                    val body = res.body?.string() ?: "{}"
                    val json = JSONObject(body)
                    val arr = json.optJSONArray("entries")
                    val list = ArrayList<GlobalLeaderboardEntry>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            list.add(
                                GlobalLeaderboardEntry(
                                    rank = o.optInt("rank", i + 1),
                                    nickname = o.optString("nickname", "بازیکن"),
                                    score = o.optInt("score", 0),
                                    maxLength = o.optInt("maxLength", 14),
                                    kills = o.optInt("kills", 0),
                                    skinId = o.optString("skinId", "persian_emerald")
                                )
                            )
                        }
                    }
                    onResult(list, true)
                }
            } catch (_: Exception) {
                onResult(emptyList(), false)
            }
        }
    }

    fun fetchShopConfig(rawWsUrl: String, onResult: (List<CoinPackage>, Boolean) -> Unit) {
        if (!isValidWsUrl(rawWsUrl)) {
            onResult(emptyList(), false)
            return
        }
        val base = wsToHttpBase(rawWsUrl)
        scope.launch {
            try {
                val req = Request.Builder().url("$base/api/shop-config").build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        onResult(emptyList(), false)
                        return@launch
                    }
                    val json = JSONObject(res.body?.string() ?: "{}")
                    val arr = json.optJSONArray("packages")
                    val list = ArrayList<CoinPackage>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            list.add(
                                CoinPackage(
                                    id = o.optString("id"),
                                    productId = o.optString("productId"),
                                    titleFa = o.optString("titleFa"),
                                    coins = o.optInt("coins", 0),
                                    priceToman = o.optInt("priceToman", 0),
                                    badgeFa = if (o.isNull("badgeFa")) null else o.optString("badgeFa"),
                                    stackLevel = o.optInt("stackLevel", 1)
                                )
                            )
                        }
                    }
                    onResult(list, true)
                }
            } catch (_: Exception) {
                onResult(emptyList(), false)
            }
        }
    }

    fun leaveMatch() {
        _lobbyState.value = _lobbyState.value.copy(inMatch = false, roomCode = "")
    }

    fun disconnect() {
        shouldReconnect = false
        reconnectJob?.cancel()
        pingJob?.cancel()
        webSocket?.close(1000, "client_exit")
        webSocket = null
        _lobbyState.value = OnlineLobbyState()
        gameEngine.connectionStatus = ConnectionStatus.DISCONNECTED
    }

    fun release() {
        disconnect()
        httpClient.dispatcher.executorService.shutdown()
    }
}
