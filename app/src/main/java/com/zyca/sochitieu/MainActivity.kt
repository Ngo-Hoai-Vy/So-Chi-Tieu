package com.zyca.sochitieu

import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(applicationContext)
        setContent {
            AppTheme { AppRoot() }
        }
    }
}

@Composable
fun AppRoot() {
    var tab by remember { mutableStateOf("home") }
    val ctx = LocalContext.current
    val say: (String) -> Unit = { msg -> Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp)
        ) {
            when (tab) {
                "home" -> HomeScreen(onOpenSettings = { tab = "set" })
                "add" -> AddScreen(say = say, done = { tab = "home" })
                "box" -> InboxScreen(say = say)
                else -> SettingsScreen(say = say, onDone = { tab = "home" })
            }
        }

        BottomNav(
            tab = tab,
            pendingCount = Store.data.pending.size,
            onPick = { tab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 18.dp)
        )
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
            .background(Surf2, RoundedCornerShape(999.dp))
            .border(1.dp, Line2, RoundedCornerShape(999.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (item in items) {
            val on = item.first == tab
            TapBox(
                Modifier.height(42.dp),
                radius = 999,
                fill = if (on) Ink else Color.Transparent,
                border = Color.Transparent,
                onClick = { onPick(item.first) }
            ) {
                Row(
                    Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        item.second,
                        color = if (on) Bg else Ink3,
                        fontSize = 13.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                    )
                    if (item.third > 0) {
                        Box(
                            Modifier.background(Down, RoundedCornerShape(999.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                item.third.toString(),
                                color = Bg,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenTitle(title: String, sub: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            if (sub.isNotEmpty()) {
                Text(sub, color = Ink3, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (action != null) {
            TapBox(Modifier.height(34.dp), radius = 999, border = Line, onClick = onAction) {
                Text(action, color = Ink2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 13.dp))
            }
        }
    }
}
