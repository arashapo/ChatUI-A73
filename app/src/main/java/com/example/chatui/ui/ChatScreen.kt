package com.example.chatui.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.chatui.AlphaCodeBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ChatMessage(val user: Boolean, val text: String)

private const val TERMUX_RUN_PERMISSION = "com.termux.permission.RUN_COMMAND"
private const val TERMUX_RUN_ACTION = "com.termux.RUN_COMMAND"
private const val TERMUX_RUN_SERVICE = "com.termux.app.RunCommandService"
private const val TERMUX_HOME = "/data/data/com.termux/files/home"
private const val ALPHACODE_BINARY = "$TERMUX_HOME/alphacode/alphacode"

@Composable
fun AppRoot(dark: Boolean = true) {
    ChatUITheme(dark) { ChatScreen() }
}

@Composable
fun ChatScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var server by remember { mutableStateOf("http://127.0.0.1:19731") }
    var workspace by remember { mutableStateOf("$TERMUX_HOME/projects") }
    var input by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("اگر AlphaCode در Termux روشن است، اتصال را بزنید.") }
    var showPermissionSettings by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val chatListState = rememberLazyListState()
    val bridge = remember {
        AlphaCodeBridge(
            onState = { status = it },
            onBusy = { isBusy = it },
            onReply = { text, _ ->
                val last = messages.lastOrNull()
                if (last != null && !last.user) messages[messages.lastIndex] = ChatMessage(false, text)
                else messages.add(ChatMessage(false, text))
            }
        )
    }
    DisposableEffect(Unit) { onDispose { bridge.close() } }
    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) {
            chatListState.animateScrollToItem(messages.lastIndex)
        }
    }
    LaunchedEffect(Unit) {
        while (true) { delay(1200); bridge.pollStatus() }
    }

    val launchAlphaCode: () -> Unit = {
        try {
            val intent = Intent(TERMUX_RUN_ACTION).apply {
                setClassName("com.termux", TERMUX_RUN_SERVICE)
                putExtra("com.termux.RUN_COMMAND_PATH", ALPHACODE_BINARY)
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("gui", "--web"))
                putExtra("com.termux.RUN_COMMAND_WORKDIR", workspace.trim())
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                putExtra("com.termux.RUN_COMMAND_COMMAND_LABEL", "Start AlphaCode GUI")
                putExtra("com.termux.RUN_COMMAND_COMMAND_DESCRIPTION", "Start the local AlphaCode GUI bridge for ChatUI-A73")
            }
            context.startService(intent)
            status = "درخواست اجرای AlphaCode ارسال شد؛ در حال آماده‌سازی اتصال…"
            scope.launch {
                delay(5000)
                bridge.connect(server, workspace)
            }
        } catch (e: Exception) {
            status = "اجرای Termux ناموفق بود: ${e.message ?: "برنامه Termux را بررسی کنید."}"
        }
    }

    val openPermissionSettings: () -> Unit = {
        val settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        context.startActivity(settingsIntent)
    }

    val runAlphaCodeClick: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, TERMUX_RUN_PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            launchAlphaCode()
        } else {
            showPermissionSettings = true
            settingsExpanded = true
            status = "ابتدا مجوز را برای ChatUI-A73 فعال کنید: اطلاعات برنامه ← مجوزها ← مجوزهای اضافی ← اجرای فرمان‌ها در محیط Termux"
        }
    }

    val bg = Color(0xFF101116)
    val panel = Color(0xFF1D2029)
    val accent = Color(0xFF20C8E8)
    Column(
        Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding().imePadding().padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ChatUI-A73", color = Color.White, fontSize = 21.sp, modifier = Modifier.weight(1f))
            Text("AlphaCode", color = accent, fontSize = 14.sp)
        }
        Text(status, color = accent, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        Button(
            onClick = { bridge.connect(server, workspace) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) { Text("اتصال به AlphaCode") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { settingsExpanded = !settingsExpanded }) {
                Text(if (settingsExpanded) "بستن تنظیمات  ▴" else "⚙ تنظیمات  ▾", color = accent)
            }
        }
        if (settingsExpanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = panel,
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    OutlinedTextField(
                        value = server, onValueChange = { server = it }, singleLine = true,
                        label = { Text("آدرس پل ارتباطی") }, modifier = Modifier.fillMaxWidth(),
                        colors = fieldColors()
                    )
                    OutlinedTextField(
                        value = workspace, onValueChange = { workspace = it }, singleLine = true,
                        label = { Text("مسیر پوشه پروژه در Termux") },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        colors = fieldColors()
                    )
                    Button(
                        onClick = runAlphaCodeClick,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) { Text("اجرای AlphaCode در Termux و اتصال") }
                    if (showPermissionSettings) {
                        Text(
                            "در تنظیمات بازشده، وارد «مجوزها» و سپس «مجوزهای اضافی» شوید و گزینه «اجرای فرمان‌ها در محیط Termux» را برای ChatUI-A73 فعال کنید. این مجوز مربوط به ChatUI-A73 است، نه خود Termux.",
                            color = Color.LightGray, fontSize = 12.sp, lineHeight = 18.sp,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = openPermissionSettings,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) { Text("باز کردن تنظیمات و فعال‌سازی مجوز Termux", color = Color.White) }
                    OutlinedButton(
                        onClick = { bridge.connect(server, workspace) },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) { Text("فقط اتصال (اگر سرور روشن است)", color = Color.White) }
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Color(0xFF343744))
        LazyColumn(
            state = chatListState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { msg ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (msg.user) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (msg.user) Color(0xFF263746) else panel, shape = RoundedCornerShape(18.dp)) {
                        Text(msg.text, color = Color.White, fontSize = 15.sp, lineHeight = 23.sp, modifier = Modifier.widthIn(max = 320.dp).padding(14.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                modifier = Modifier.weight(1f), placeholder = { Text("پیام خود را بنویسید…") },
                maxLines = 5, colors = fieldColors()
            )
            IconButton(
                onClick = {
                    if (isBusy) {
                        bridge.cancel()
                    } else {
                        val text = input.trim()
                        if (text.isNotEmpty()) {
                            messages.add(ChatMessage(true, text))
                            bridge.sendPrompt(text)
                            input = ""
                        }
                    }
                },
                enabled = isBusy || input.isNotBlank()
            ) {
                Icon(
                    imageVector = if (isBusy) Icons.Default.Close else Icons.Default.Send,
                    contentDescription = if (isBusy) "توقف عملیات" else "ارسال",
                    tint = if (isBusy) Color(0xFFFF6B6B) else accent
                )
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
    focusedBorderColor = Color(0xFF20C8E8), unfocusedBorderColor = Color(0xFF454957),
    focusedLabelColor = Color(0xFF20C8E8), unfocusedLabelColor = Color.LightGray,
    cursorColor = Color(0xFF20C8E8)
)
