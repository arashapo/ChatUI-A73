package com.example.chatui

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Starts the existing AlphaCode installation in the user's Termux environment. */
object TermuxLauncher {
    fun startAlphaCode(context: Context): String? {
        try {
            context.packageManager.getPackageInfo("com.termux", 0)
        } catch (_: Exception) {
            return "Termux روی گوشی نصب نیست."
        }

        val intent = Intent().apply {
            component = ComponentName("com.termux", "com.termux.app.RunCommandService")
            action = "com.termux.RUN_COMMAND"
            putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
            putExtra(
                "com.termux.RUN_COMMAND_ARGUMENTS",
                arrayOf(
                    "-lc",
                    "if ! (echo > /dev/tcp/127.0.0.1/19731) 2>/dev/null; then " +
                        "cd \"\$HOME/alphacode\" && exec ./alphacode gui --web; fi"
                )
            )
            putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        }

        return try {
            context.startService(intent)
            null
        } catch (_: SecurityException) {
            "مجوز اجرای فرمان Termux را به ChatUI بدهید و allow-external-apps را فعال کنید."
        } catch (_: Exception) {
            "اجرای AlphaCode از Termux ناموفق بود؛ مجوز RUN_COMMAND را بررسی کنید."
        }
    }
}
