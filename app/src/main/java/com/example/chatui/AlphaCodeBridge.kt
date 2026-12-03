package com.example.chatui

import android.os.Handler
import android.os.Looper
import okhttp3.*
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/** Authenticated native client for AlphaCode's localhost GUI bridge. */
class AlphaCodeBridge(private val onState: (String) -> Unit, private val onReply: (String, Boolean) -> Unit, private val onBusy: (Boolean) -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private fun state(message: String) { main.post { onState(message) } }
    private fun reply(message: String, streaming: Boolean) { main.post { onReply(message, streaming) } }
    private fun busy(value: Boolean) { main.post { onBusy(value) } }
    private val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).build()
    private var socket: WebSocket? = null
    private var baseUrl = "http://127.0.0.1:19731"
    private var workspace = ""

    fun connect(serverUrl: String, workingDir: String) {
        close()
        baseUrl = serverUrl.trim().trimEnd('/')
        workspace = workingDir.trim()
        if (!baseUrl.startsWith("http://127.0.0.1:") && !baseUrl.startsWith("http://localhost:")) {
            state("فقط آدرس localhost برای امنیت مجاز است."); return
        }
        if (workspace.isBlank()) { state("مسیر پوشه پروژه را وارد کنید."); return }
        state("در حال اتصال به AlphaCode…")
        client.newCall(Request.Builder().url("$baseUrl/config").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { state("اتصال ناموفق؛ در Termux دستور alphacode gui --web را اجرا کنید.") }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) { state("خطای سرور: HTTP ${it.code}"); return }
                    val token = JSONObject(it.body?.string().orEmpty()).optString("wsToken")
                    if (token.isBlank()) { state("توکن اتصال دریافت نشد."); return }
                    val wsUrl = baseUrl.replaceFirst("http://", "ws://") + "/ws?token=" + java.net.URLEncoder.encode(token, "UTF-8")
                    socket = client.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            state("متصل؛ آماده‌سازی پروژه…")
                            webSocket.send(JSONObject().put("action", "subscribe").put("working_dir", workspace).toString())
                        }
                        override fun onMessage(webSocket: WebSocket, text: String) {
                            try {
                                val data = JSONObject(text)
                                when (data.optString("action")) {
                                    "subscribe" -> state(if (data.optBoolean("needs_workspace")) "مسیر پروژه معتبر نیست." else "به AlphaCode متصل شدیم.")
                                    "prompt" -> if (!data.optBoolean("ok", true)) { reply(data.optString("error", "ارسال پیام ناموفق بود."), false); busy(false) }
                                    "cancel" -> {
                                        if (!data.optBoolean("ok", false)) state(data.optString("error", "توقف عملیات ناموفق بود."))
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
                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { state("ارتباط قطع شد: ${t.message ?: "خطای شبکه"}") }
                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { state("ارتباط با AlphaCode بسته شد.") }
                    })
                }
            }
        })
    }

    fun sendPrompt(prompt: String) {
        val ws = socket ?: run { state("ابتدا اتصال را برقرار کنید."); return }
        val text = prompt.trim()
        if (text.isEmpty()) return
        ws.send(JSONObject().put("action", "prompt").put("request_id", UUID.randomUUID().toString())
            .put("session_id", "__companion__").put("prompt", text).toString())
        busy(true)
        state("AlphaCode در حال پردازش است…")
    }
    fun cancel() {
        val ws = socket ?: run { state("اتصال برقرار نیست؛ توقف ارسال نشد."); return }
        val sent = ws.send(JSONObject().put("action", "cancel").put("session_id", "__companion__").toString())
        if (sent) state("درخواست توقف عملیات ارسال شد…") else state("ارسال درخواست توقف ناموفق بود.")
    }
    fun pollStatus() { socket?.send(JSONObject().put("action", "status").put("session_id", "__companion__").toString()) }
    fun close() { socket?.close(1000, "App closed"); socket = null }
}
