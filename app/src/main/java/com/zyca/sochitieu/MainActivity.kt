package com.zyca.sochitieu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Trạng thái dùng chung giữa các màn hình. */
object Nav {
    val tabState = mutableStateOf("home")
    var tab: String
        get() = tabState.value
        set(v) { tabState.value = v }

    /** Id khoản đang chờ xác nhận xoá (chạm lần hai mới xoá thật). */
    val armDelState = mutableStateOf<String?>(null)
    var armDel: String?
        get() = armDelState.value
        set(v) { armDelState.value = v }
}

/** Thanh thông báo ở đáy, có nút hoàn tác. */
object Snack {
    val msg = mutableStateOf<String?>(null)
    val undoable = mutableStateOf(false)
    val seq = mutableStateOf(0)

    fun show(text: String, canUndo: Boolean) {
        msg.value = text
        undoable.value = canUndo
        seq.value = seq.value + 1
    }

    fun hide() { msg.value = null }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(applicationContext)
        setContent { AppTheme { AppRoot() } }
    }
}

@Composable
fun AppRoot() {
    val say: (String, Boolean) -> Unit = { m, u -> Snack.show(m, u) }

    LaunchedEffect(Snack.seq.value) {
        if (Snack.msg.value != null) {
            delay(if (Snack.undoable.value) 6500L else 2700L)
            Snack.hide()
        }
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 130.dp)
        ) {
            when (Nav.tab) {
                "home" -> HomeScreen(onOpenSettings = { Nav.tab = "set" }, say = say)
                "add" -> AddScreen(say = say, done = { Nav.tab = "home" })
                "box" -> InboxScreen(say = say)
                else -> SettingsScreen(say = say, onDone = { Nav.tab = "home" })
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val m = Snack.msg.value
            if (m != null) {
                Row(
                    Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        .background(Ink, RoundedCornerShape(999.dp))
                        .padding(start = 18.dp, end = 7.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(m, color = Bg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    if (Snack.undoable.value) {
                        Box(Modifier.padding(start = 12.dp)) {
                            TapBox(
                                Modifier.height(32.dp),
                                radius = 999,
                                fill = Color(0x1A07080B),
                                stroke = Color(0x2E07080B),
                                onClick = {
                                    if (Store.undo()) {
                                        Nav.armDel = null
                                        Snack.show("Đã hoàn tác", false)
                                    } else Snack.show("Không còn gì để hoàn tác", false)
                                }
                            ) {
                                Text(
                                    "Hoàn tác", color = Bg, fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 13.dp)
                                )
                            }
                        }
                    }
                }
            }
            BottomNav(
                tab = Nav.tab,
                pendingCount = Store.data.pending.size,
                onPick = { Nav.armDel = null; Nav.tab = it },
                modifier = Modifier.padding(bottom = 18.dp)
            )
        }
    }
}

@Composable
fun BottomNav(tab: String, pendingCount: Int, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf(
        Triple("home", "Tổng quan", 0),
        Triple("add", "Ghi sổ", 0),
        Triple("box", "Hộp chờ", pendingCount)
    )
    Row(
        modifier
            .background(S2, RoundedCornerShape(999.dp))
            .border(1.dp, Line2, RoundedCornerShape(999.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (item in items) {
            val on = item.first == tab
            TapBox(
                Modifier.height(44.dp),
                radius = 999,
                fill = if (on) Ink else Color.Transparent,
                stroke = Color.Transparent,
                onClick = { onPick(item.first) }
            ) {
                Row(
                    Modifier.padding(horizontal = if (on) 18.dp else 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Ico(navIcon(item.first), if (on) Bg else Ink3, 19)
                    if (on) {
                        Text(
                            item.second, color = Bg, fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (item.third > 0) {
                        Box(
                            Modifier.background(Down, RoundedCornerShape(999.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                item.third.toString(), color = Bg, fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun navIcon(tab: String): String = when (tab) {
    "home" -> "navhome"
    "add" -> "navadd"
    else -> "navbox"
}

@Composable
fun ScreenTitle(title: String, sub: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            if (sub.isNotEmpty()) {
                Text(sub, color = Ink3, fontSize = 12.5.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (action != null) {
            TapBox(Modifier.height(38.dp), radius = 999, fill = S2, stroke = Line,
                onClick = onAction) {
                Text(action, color = Ink2, fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 15.dp))
            }
        }
    }
}
