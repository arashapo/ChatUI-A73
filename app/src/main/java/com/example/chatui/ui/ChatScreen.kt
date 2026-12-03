package com.example.chatui.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar

data class Msg(val fromUser: Boolean, val text: String)

/** نقطه ورود UI؛ جهت صفحه و تم را تنظیم می‌کند. */
@Composable
fun AppRoot(dark: Boolean = isSystemInDarkTheme()) {
    val dir = if (RTL_UI) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        ChatUITheme(dark) { ChatScreen() }
    }
}

@Composable
fun ChatScreen() {
    val c = ChatTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<Msg>() }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val send = {
        val t = input.trim()
        if (t.isNotEmpty()) {
            messages.add(Msg(true, t))
            messages.add(Msg(false, "این یک پاسخ نمایشی است؛ هنوز هیچ هوش مصنوعی‌ای به برنامه وصل نشده."))
            input = ""
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(onNewChat = {
                messages.clear()
                scope.launch { drawerState.close() }
            })
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(c.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            TopBar(
                onMenu = { scope.launch { drawerState.open() } },
                onNew = { messages.clear() },
            )
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (messages.isEmpty()) {
                    Greeting()
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(22.dp),
                    ) {
                        items(messages) { MessageRow(it) }
                    }
                }
            }
            InputBar(value = input, onChange = { input = it }, onSend = send)
        }
    }
}

@Composable
private fun TopBar(onMenu: () -> Unit, onNew: () -> Unit) {
    val c = ChatTheme.colors
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) {
            Icon(Icons.Default.Menu, contentDescription = "منو", tint = c.text)
        }
        Text(
            "دستیار",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            color = c.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
        )
        IconButton(onClick = onNew) {
            Icon(Icons.Default.Edit, contentDescription = "گفتگوی جدید", tint = c.text)
        }
    }
}

private fun greeting(): String {
    val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (h) {
        in 5..11 -> "صبح بخیر"
        in 12..16 -> "ظهر بخیر"
        in 17..20 -> "عصر بخیر"
        else -> "شب بخیر"
    }
}

@Composable
private fun Greeting() {
    val c = ChatTheme.colors
    Column(
        Modifier.fillMaxSize().padding(bottom = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spark(Modifier.size(40.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            greeting(),
            color = c.text,
            fontSize = 34.sp,
            fontFamily = FontFamily.Serif,
        )
        Spacer(Modifier.height(6.dp))
        Text("امروز چه کمکی از من برمیاد؟", color = c.subtext, fontSize = 16.sp)
    }
}

@Composable
private fun MessageRow(m: Msg) {
    val c = ChatTheme.colors
    if (m.fromUser) {
        // پیام کاربر: حباب خاکستری گرم، سمت شروع صفحه (راست در حالت فارسی)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (RTL_UI) Arrangement.Start else Arrangement.End,
        ) {
            Surface(
                color = c.userBubble,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.widthIn(max = 300.dp),
            ) {
                Text(
                    m.text,
                    color = c.text,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    } else {
        // پاسخ دستیار: متن آزاد بدون حباب + جرقه‌ی کوچک زیر آن
        Column(Modifier.fillMaxWidth()) {
            Text(m.text, color = c.text, fontSize = 16.sp, lineHeight = 26.sp)
            Spacer(Modifier.height(10.dp))
            Spark(Modifier.size(16.dp))
        }
    }
}

@Composable
private fun InputBar(value: String, onChange: (String) -> Unit, onSend: () -> Unit) {
    val c = ChatTheme.colors
    val canSend = value.isNotBlank()
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        color = c.surface,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, c.border),
        shadowElevation = 2.dp,
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            TextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("از دستیار بپرس", color = c.subtext, fontSize = 16.sp) },
                maxLines = 6,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    cursorColor = c.accent,
                    focusedTextColor = c.text,
                    unfocusedTextColor = c.text,
                ),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.background)
                        .clickable { },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "افزودن", tint = c.text, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("مدل پیش‌فرض ▾", color = c.subtext, fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (canSend) c.accent else c.disabled)
                        .clickable(enabled = canSend) { onSend() },
                    contentAlignment = Alignment.Center,
                ) {
                    ArrowUp(
                        color = if (canSend) c.onAccent else c.subtext,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ArrowUp(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        drawLine(color, Offset(w / 2f, h * 0.82f), Offset(w / 2f, h * 0.2f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.22f, h * 0.45f), Offset(w / 2f, h * 0.18f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.78f, h * 0.45f), Offset(w / 2f, h * 0.18f), sw, StrokeCap.Round)
    }
}

// ───────────────────────── منوی کشویی ─────────────────────────

private val sampleChats = listOf(
    "کمک برای نوشتن ایمیل",
    "ایده‌های سفر آخر هفته",
    "توضیح یک مفهوم ساده",
    "برنامه‌ی تمرین هفتگی",
    "ترجمه‌ی یک متن",
)

@Composable
private fun DrawerContent(onNewChat: () -> Unit) {
    val c = ChatTheme.colors
    ModalDrawerSheet(
        drawerContainerColor = c.background,
        modifier = Modifier.width(320.dp),
    ) {
        Column(Modifier.fillMaxHeight().padding(16.dp)) {
            // جستجو
            Surface(color = c.userBubble, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = c.subtext, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("جستجو در گفتگوها", color = c.subtext, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            DrawerItem("گفتگوی جدید", accent = true, onClick = onNewChat)
            Spacer(Modifier.height(16.dp))
            Text("اخیر", color = c.subtext, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            sampleChats.forEach { DrawerItem(it, onClick = {}) }

            Spacer(Modifier.weight(1f))

            // پروفایل
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(c.userBubble),
                    contentAlignment = Alignment.Center,
                ) { Text("ک", color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium) }
                Spacer(Modifier.width(12.dp))
                Text("کاربر", color = c.text, fontSize = 16.sp)
            }
        }
    }
}

@Composable
private fun DrawerItem(title: String, accent: Boolean = false, onClick: () -> Unit) {
    val c = ChatTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (accent) {
            Icon(Icons.Default.Add, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(
            title,
            color = if (accent) c.accent else c.text,
            fontSize = 16.sp,
            maxLines = 1,
            fontWeight = if (accent) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

// ───────────────────────── پیش‌نمایش Galaxy A73 ─────────────────────────
// ۱۰۸۰×۲۴۰۰ پیکسل، تراکم پیش‌فرض سامسونگ ≈ ۴۲۰ → حدود ۴۱۱×۹۱۴ dp

@Preview(name = "Galaxy A73 - روشن", device = "spec:width=411dp,height=914dp,dpi=420", showSystemUi = true)
@Composable
private fun PreviewLight() = AppRoot(dark = false)

@Preview(name = "Galaxy A73 - تیره", device = "spec:width=411dp,height=914dp,dpi=420", showSystemUi = true)
@Composable
private fun PreviewDark() = AppRoot(dark = true)
