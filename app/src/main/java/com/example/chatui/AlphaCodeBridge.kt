package com.example.chatui

import android.os.Handler
import android.os.Looper
import okhttp3.*
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Connects the native chat UI to AlphaCode's loopback-only GUI protocol. */
class AlphaCodeBridge(
    private val onState: (String) -> Unit,
    private val onReply: (String, Boolean) -> Unit,
    private val onBusy: (Boolean) -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private fun state(message: String) { main.post { onState(message) } }
    private fun reply(message: String, streaming: Boolean) { main.post { onReply(message, streaming) } }
    private fun busy(value: Boolean) { main.post { onBusy(value) } }

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()
    private var socket: WebSocket? = null
    private var baseUrl = "http://127.0.0.1:19731"
    private var workspace = ""
    @Volatile private var connectGeneration = 0

    /** Retries while the AlphaCode process started by Termux finishes booting. */
    fun connect(serverUrl: String, workingDir: String) {
        close()
        baseUrl = serverUrl.trim().trimEnd('/')
        workspace = workingDir.trim()
        if (workspace.isBlank()) {
            state("مسیر پوشه کاری خالی است.")
            return
        }
        if (!baseUrl.startsWith("http://127.0.0.1:") && !baseUrl.startsWith("http://localhost:")) {
            state("اتصال فقط از طریق همین گوشی مجاز است.")
            return
        }
        val generation = ++connectGeneration
        state("در حال انتظار برای آماده‌شدن AlphaCode در Termux…")
        connectAttempt(generation, 1)
    }

    private fun connectAttempt(generation: Int, attempt: Int) {
        if (generation != connectGeneration) return
        val request = Request.Builder().url("$baseUrl/config").build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                retryOrFail(generation, attempt)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (generation != connectGeneration) return
                    if (!it.isSuccessful) {
                        retryOrFail(generation, attempt)
                        return
                    }
                    val token = try { JSONObject(it.body?.string().orEmpty()).optString("wsToken") }
                    catch (_: Exception) { "" }
                    if (token.isBlank()) {
                        retryOrFail(generation, attempt)
                        return
                    }
                    openSocket(generation, token)
                }
            }
        })
    }

    private fun retryOrFail(generation: Int, attempt: Int) {
        if (attempt >= 30) {
            state("AlphaCode آماده نشد. اجرای آن در Termux را بررسی کنید.")
            return
        }
        main.postDelayed({ connectAttempt(generation, attempt + 1) }, 1000)
    }

    private fun openSocket(generation: Int, token: String) {
        val wsUrl = baseUrl.replaceFirst("http://", "ws://") +
            "/ws?token=" + URLEncoder.encode(token, "UTF-8")
        socket = client.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (generation != connectGeneration) {
                    webSocket.close(1000, "Replaced")
                    return
                }
                state("در حال اتصال به نشست AlphaCode…")
                webSocket.send(JSONObject().put("action", "subscribe").put("working_dir", workspace).toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val data = JSONObject(text)
                    when (data.optString("action")) {
                        "subscribe" -> state(
                            if (data.optBoolean("needs_workspace")) "پوشه کاری در AlphaCode معتبر نیست."
                            else "AlphaCode متصل و آماده است."
                        )
                        "prompt" -> if (!data.optBoolean("ok", true)) {
                            reply(data.optString("error", "ارسال پیام ناموفق بود."), false)
                            busy(false)
                        }
                        "cancel" -> {
                            if (!data.optBoolean("ok", false)) state(data.optString("error", "توقف ناموفق بود."))
                            else if (data.optBoolean("cancelled")) state("درخواست توقف ارسال شد…")
                        }
                        "status" -> {
                            busy(data.optBoolean("owned_busy"))
                            val error = data.optString("owned_error")
                            if (error.isNotBlank() && error != "null") reply(error, false)
                            val answer = data.optString("live_reply")
                            if (answer.isNotBlank() && answer != "null") reply(answer, data.optBoolean("owned_busy"))
                            if (!data.optBoolean("owned_busy")) state("آماده")
                        }
                    }
                } catch (_: Exception) { }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (generation == connectGeneration) state("ارتباط با AlphaCode قطع شد.")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (generation == connectGeneration) state("ارتباط با AlphaCode بسته شد.")
            }
        })
    }

    fun sendPrompt(prompt: String) {
        val ws = socket ?: run { state("AlphaCode هنوز متصل نشده است."); return }
        val text = prompt.trim()
        if (text.isEmpty()) return
        val sent = ws.send(
            JSONObject().put("action", "prompt")
                .put("request_id", UUID.randomUUID().toString())
                .put("session_id", "__companion__")
                .put("prompt", text).toString()
        )
        if (sent) {
            busy(true)
            state("AlphaCode در حال پاسخ‌گویی است…")
        } else state("ارسال پیام انجام نشد؛ اتصال را بررسی کنید.")
    }

    fun cancel() {
        val ws = socket ?: run { state("اتصال برقرار نیست."); return }
        if (ws.send(JSONObject().put("action", "cancel").put("session_id", "__companion__").toString())) {
            state("درخواست توقف ارسال شد…")
        } else state("ارسال فرمان توقف ناموفق بود.")
    }

    fun pollStatus() {
        socket?.send(JSONObject().put("action", "status").put("session_id", "__companion__").toString())
    }

    fun close() {
        connectGeneration++
        socket?.close(1000, "ChatUI closed")
        socket = null
    }
}
