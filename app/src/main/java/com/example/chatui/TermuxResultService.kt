package com.example.chatui

import android.app.IntentService
import android.content.Intent

/** Receives the completed command output returned by Termux RUN_COMMAND. */
object TermuxResultHandler {
    @Volatile var listener: ((String, String, Int) -> Unit)? = null

    fun deliver(stdout: String, stderr: String, exitCode: Int) {
        listener?.invoke(stdout, stderr, exitCode)
    }
}

class TermuxResultService : IntentService("ChatUITermuxResult") {
    override fun onHandleIntent(intent: Intent?) {
        val result = intent?.getBundleExtra("result") ?: return
        val stdout = result.getString("stdout").orEmpty()
        val stderr = result.getString("stderr").orEmpty()
        val exitCode = result.getInt("exitCode", -1)
        TermuxResultHandler.deliver(stdout, stderr, exitCode)
    }
}
