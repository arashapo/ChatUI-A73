package com.example.chatui

import okhttp3.*
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import android.os.Handler
import android.os.Looper

/** Authenticated native client for AlphaCode's localhost GUI bridge. */
class AlphaCodeBridge(private val onState: (String) -> Unit, private val onReply: (String, Boolean) -> Unit) {\n    private val main = Handler(Looper.getMainLooper())\n    private fun state(message: String) = main.post { onState(message) }\n    private fun reply(message: String, streaming: Boolean) = main.post { onReply(message, streaming) }
    private val client = OkHttpClient.Builder().connectTimeout(8, TimeUnit.SECONDS).readTimeout(0, TimeUnit.MILLISECONDS).build()
    private var socket: WebSocket? = null
    private var baseUrl = "http://127.0.0.1:19731"
    private var workspace = ""

    fun connect(serverUrl: String, workingDir: String) {
        close()
        baseUrl = serverUrl.trim().trimEnd('/')
        workspace = workingDir.trim()
        if (!baseUrl.startsWith("http://127.0.0.1:") && !baseUrl.startsWith("http://localhost:")) {
            onState("فقط آدرس localhost برای امنیت مجاز است."); return
        }
        if (workspace.isBlank()) { onState("مسیر پوشه پروژه را وارد کنید."); return }
        onState("در حال اتصال به AlphaCode…")
        client.newCall(Request.Builder().url("$baseUrl/config").build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { onState("اتصال ناموفق؛ در Termux دستور alphacode gui --web را اجرا کنید.") }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) { onState("خطای سرور: HTTP ${it.code}"); return }
                    val token = JSONObject(it.body?.string().orEmpty()).optString("wsToken")
                    if (token.isBlank()) { onState("توکن اتصال دریافت نشد."); return }
                    val wsUrl = baseUrl.replaceFirst("http://", "ws://") + "/ws?token=" + java.net.URLEncoder.encode(token, "UTF-8")
                    socket = client.newWebSocket(Request.Builder().url(wsUrl).build(), object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            onState("متصل؛ آماده‌سازی پروژه…")
                            webSocket.send(JSONObject().put("action", "subscribe").put("working_dir", workspace).toString())
                        }
                        override fun onMessage(webSocket: WebSocket, text: String) {
                            try {
                                val data = JSONObject(text)
                                when (data.optString("action")) {
                                    "subscribe" -> onState(if (data.optBoolean("needs_workspace")) "مسیر پروژه معتبر نیست." else "به AlphaCode متصل شدیم.")
                                    "prompt" -> if (!data.optBoolean("ok", true)) onReply(data.optString("error", "ارسال پیام ناموفق بود."), true)
                                    "status" -> {
                                        val error = data.optString("owned_error")
                                        if (error.isNotBlank() && error != "null") onReply(error, true)
                                        val reply = data.optString("live_reply")
                                        if (reply.isNotBlank() && reply != "null") onReply(reply, data.optBoolean("owned_busy"))
                                        if (!data.optBoolean("owned_busy")) onState("آماده")
                                    }
                                }
                            } catch (_: Exception) { }
                        }
                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { onState("ارتباط قطع شد: ${t.message ?: "خطای شبکه"}") }
                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { onState("ارتباط با AlphaCode بسته شد.") }
                    })
                }
            }
        })
    }

    fun sendPrompt(prompt: String) {
        val ws = socket ?: run { onState("ابتدا اتصال را برقرار کنید."); return }
        val text = prompt.trim()
        if (text.isEmpty()) return
        ws.send(JSONObject().put("action", "prompt").put("request_id", UUID.randomUUID().toString())
            .put("session_id", "__companion__").put("prompt", text).toString())
        onState("AlphaCode در حال پردازش است…")
    }
    fun pollStatus() { socket?.send(JSONObject().put("action", "status").put("session_id", "__companion__").toString()) }
    fun close() { socket?.close(1000, "App closed"); socket = null }
}
