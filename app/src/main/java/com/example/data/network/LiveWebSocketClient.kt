package com.example.data.network

import com.example.data.model.ConnectionStatus
import com.example.data.model.IncomingRoundPayload
import com.example.data.model.RoundsListResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

class LiveWebSocketClient(
    private val onRoundReceived: (IncomingRoundPayload, String) -> Unit,
    private val onMalformedMessage: (String, String) -> Unit
) {
    private var webSocket: WebSocket? = null
    private var currentEndpoint: String = ""

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val payloadAdapter = NetworkClientFactory.moshi.adapter(IncomingRoundPayload::class.java)
    private val batchAdapter = NetworkClientFactory.moshi.adapter(RoundsListResponse::class.java)

    fun connect(wsUrl: String, apiToken: String) {
        val trimmedUrl = wsUrl.trim()
        if (!trimmedUrl.startsWith("ws://") && !trimmedUrl.startsWith("wss://")) {
            _connectionStatus.value = ConnectionStatus.Error(
                message = "WebSocket URL must start with ws:// or wss://",
                endpoint = trimmedUrl
            )
            return
        }

        disconnect()
        currentEndpoint = trimmedUrl
        _connectionStatus.value = ConnectionStatus.Connecting(trimmedUrl)

        val client = NetworkClientFactory.buildOkHttpClient(apiToken)
        val requestBuilder = Request.Builder().url(trimmedUrl)
        val token = apiToken.trim()
        if (token.isNotEmpty()) {
            requestBuilder.header("Authorization", "Bearer $token")
            requestBuilder.header("X-API-Key", token)
        }

        val connectStartedAt = System.currentTimeMillis()

        webSocket = client.newWebSocket(requestBuilder.build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val latency = (System.currentTimeMillis() - connectStartedAt).coerceAtLeast(1L)
                _connectionStatus.value = ConnectionStatus.Connected(
                    endpoint = currentEndpoint,
                    latencyMs = latency,
                    lastMessageAt = System.currentTimeMillis()
                )
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val now = System.currentTimeMillis()
                val current = _connectionStatus.value
                val latency = (current as? ConnectionStatus.Connected)?.latencyMs
                _connectionStatus.value = ConnectionStatus.Connected(
                    endpoint = currentEndpoint,
                    latencyMs = latency,
                    lastMessageAt = now
                )

                try {
                    val json = JSONObject(text)
                    val type = json.optString("type", "")
                    if (type == "ping" || type == "pong" || type == "heartbeat") {
                        if (type == "ping") {
                            webSocket.send("""{"type":"pong"}""")
                        }
                        return
                    }

                    if (json.has("rounds")) {
                        val batch = batchAdapter.fromJson(text)
                        if (batch != null) {
                            batch.rounds.forEach { item ->
                                onRoundReceived(item, text)
                            }
                            return
                        }
                    }

                    val targetJson = if (json.has("data") && json.optJSONObject("data") != null) {
                        json.getJSONObject("data").toString()
                    } else {
                        text
                    }
                    val parsed = payloadAdapter.fromJson(targetJson)
                    if (parsed != null) {
                        onRoundReceived(parsed, targetJson)
                    } else {
                        onMalformedMessage(text, "Unable to parse WebSocket JSON into round payload.")
                    }
                } catch (e: Exception) {
                    onMalformedMessage(text, "Malformed WebSocket message: ${e.message ?: "JSON error"}")
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                _connectionStatus.value = ConnectionStatus.Disconnected
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connectionStatus.value = ConnectionStatus.Disconnected
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val codeSuffix = response?.code?.let { " (HTTP $it)" } ?: ""
                _connectionStatus.value = ConnectionStatus.Error(
                    message = (t.message ?: "WebSocket connection failed") + codeSuffix,
                    endpoint = currentEndpoint
                )
            }
        })
    }

    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        if (_connectionStatus.value !is ConnectionStatus.Error) {
            _connectionStatus.value = ConnectionStatus.Disconnected
        }
    }

    fun resetErrorToDisconnected() {
        if (_connectionStatus.value is ConnectionStatus.Error) {
            _connectionStatus.value = ConnectionStatus.Disconnected
        }
    }
}
