package com.example.chatui

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.chatui.ui.AppRoot

/**
 * اگر true باشد، برنامه فقط روی Samsung Galaxy A73 (مدل‌های SM-A73x) باز می‌شود.
 * برای تست روی شبیه‌ساز یا گوشی دیگر روی false بماند.
 */
const val LOCK_TO_A73 = false

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isA73 = Build.MODEL.startsWith("SM-A73", ignoreCase = true)
        setContent {
            if (LOCK_TO_A73 && !isA73) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("این قالب فقط برای Galaxy A73 طراحی شده است.")
                }
            } else {
                AppRoot()
            }
        }
    }
}
