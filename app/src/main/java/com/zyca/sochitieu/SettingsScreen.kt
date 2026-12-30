package com.zyca.sochitieu

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(say: (String, Boolean) -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val d = Store.data

    val saveCsv = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(("\uFEFF" + Store.csv()).toByteArray(Charsets.UTF_8))
                }
                say("Đã lưu file CSV", false)
            } catch (e: Exception) {
                say("Không lưu được file", false)
            }
        }
    }

    val saveBak = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(Store.exportJson().toByteArray(Charsets.UTF_8))
                }
                say("Đã lưu bản sao lưu", false)
            } catch (e: Exception) {
                say("Không lưu được file", false)
            }
        }
    }

    val openBak = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val raw = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val text = if (raw == null) "" else String(raw, Charsets.UTF_8)
                if (Store.importJson(text)) say("Đã khôi phục dữ liệu", false)
                else say("File này không phải bản sao lưu", false)
            } catch (e: Exception) {
                say("Không đọc được file", false)
            }
        }
    }

    ScreenTitle("Cài đặt", "Chu kỳ, thông báo, dữ liệu", "Xong", onDone)

    // ----- Chu kỳ -----
    Panel {
        Text("Chu kỳ tính theo", color = Ink2, fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 11.dp))
        Segmented(
            listOf(Pair("1", "Tháng dương lịch"), Pair("10", "Ngày lương (10)")),
            d.cycleStart.toString()
        ) { Store.setCycleStart(it.toInt()) }
        Text(
            if (d.cycleStart == 1)
                "Lương về ngày 10, nên đầu tháng con số còn lại sẽ thấp rồi nhảy lên. Dễ so sánh tháng này với tháng kia."
            else
                "Lương về đúng đầu chu kỳ, nên còn lại bắt đầu cao rồi vơi dần. Dễ biết còn bao nhiêu mà xài.",
            color = Ink3, fontSize = 11.5.sp, modifier = Modifier.padding(top = 11.dp)
        )
    }

    Box(Modifier.height(12.dp))

    // ----- Đọc thông báo -----
    val enabled = NotifListener.isEnabled(ctx)
    Panel {
        Text("Đọc thông báo ngân hàng", color = Ink, fontSize = 15.sp)
        Text(
            if (enabled) "Đang bật. Thông báo của các app anh chọn bên dưới sẽ tự vào hộp chờ."
            else "Chưa bật. Bật lên thì khoản chi qua MoMo và ngân hàng tự vào hộp chờ, anh chỉ cần gán danh mục.",
            color = Ink2, fontSize = 12.5.sp, modifier = Modifier.padding(top = 6.dp)
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            SoftButton(
                if (enabled) "Mở lại phần cài đặt quyền" else "Bật quyền đọc thông báo",
                Modifier.weight(1f), primary = !enabled
            ) {
                try {
                    ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } catch (e: Exception) {
                    say("Máy không mở được trang cài đặt này", false)
                }
            }
        }
        Text(
            "Nhớ tắt tối ưu hoá pin cho app, không thì Android sẽ ngắt nền và thông báo bị lọt.",
            color = Ink3, fontSize = 11.5.sp, modifier = Modifier.padding(top = 10.dp)
        )
    }

    Box(Modifier.height(12.dp))

    // ----- App đang theo dõi -----
    Panel {
        Text("App theo dõi", color = Ink, fontSize = 15.sp)
        if (d.apps.isEmpty()) {
            Text(
                "Chưa thấy app nào. App chỉ hiện ở đây sau khi bắn một thông báo có số tiền, nên game và app nhắn tin không lọt vào.",
                color = Ink3, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
            )
        } else {
            Text("Chạm để bật tắt. Chạm tên ví để đổi ví.", color = Ink3, fontSize = 11.5.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            for (a in d.apps.sortedByDescending { it.seen }) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TapBox(
                        Modifier.weight(1f).height(40.dp), radius = 10,
                        fill = if (a.watch) S2 else Color.Transparent,
                        stroke = if (a.watch) Line2 else Line,
                        onClick = { Store.setWatch(a.pkg, !a.watch, a.wallet) }
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Dot(if (a.watch) Up else Ink3, 7)
                            Column(Modifier.weight(1f)) {
                                Text(a.label, color = if (a.watch) Ink else Ink3, fontSize = 13.sp,
                                    maxLines = 1)
                                Text(
                                    a.seen.toString() + " thông báo có số tiền",
                                    color = Ink3, fontSize = 10.sp, maxLines = 1
                                )
                            }
                        }
                    }
                    TapBox(
                        Modifier.height(40.dp), radius = 10, stroke = Line,
                        onClick = {
                            val order = listOf("nh", "momo", "cash", "grab")
                            val i = order.indexOf(a.wallet)
                            val next = order[(if (i < 0) 0 else i + 1) % order.size]
                            Store.setWatch(a.pkg, a.watch, next)
                        }
                    ) {
                        Text(walletOf(a.wallet).label, color = Ink2, fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }
    }

    Box(Modifier.height(12.dp))

    // ----- Đối soát ví -----
    Panel {
        Text("Đối soát ví", color = Ink, fontSize = 15.sp)
        Text(
            "Đếm tiền thật rồi nhập vào đây. Số dư trong sổ sẽ khớp lại với thực tế.",
            color = Ink3, fontSize = 11.5.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )
        for (w in WALLETS) {
            var txt by remember(w.id) { mutableStateOf("") }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(w.label, color = Ink, fontSize = 13.sp)
                    Text("sổ đang ghi " + money(d.balances[w.id] ?: 0L), color = Ink3, fontSize = 11.sp)
                }
                OutlinedTextField(
                    value = txt,
                    onValueChange = { s -> txt = s.filter { ch -> ch.isDigit() } },
                    modifier = Modifier.width(118.dp),
                    singleLine = true,
                    placeholder = { Text("số thật", color = Ink3, fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = S2,
                        unfocusedContainerColor = S2,
                        focusedTextColor = Ink,
                        unfocusedTextColor = Ink
                    )
                )
                SoftButton("Đặt") {
                    val v = txt.toLongOrNull()
                    if (v == null) say("Nhập số đã", false)
                    else {
                        Store.setBalance(w.id, v)
                        txt = ""
                        say(w.label + " còn " + money(v) + " đ", true)
                    }
                }
            }
        }
    }

    Box(Modifier.height(12.dp))

    // ----- Dữ liệu -----
    Panel {
        Text("Dữ liệu của anh", color = Ink, fontSize = 15.sp)
        Text(
            "Nằm trong máy này, không gửi đi đâu. Gỡ app là mất, nên thỉnh thoảng lưu một bản sao.",
            color = Ink3, fontSize = 11.5.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoftButton("Xuất CSV", Modifier.weight(1f)) { saveCsv.launch("so-chi-tieu.csv") }
            SoftButton("Sao lưu", Modifier.weight(1f)) { saveBak.launch("so-chi-tieu-backup.json") }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SoftButton("Khôi phục từ file sao lưu", Modifier.weight(1f)) {
                openBak.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        }
    }

    Box(Modifier.height(12.dp))

    // ----- Xoá dữ liệu -----
    var armWipe by remember { mutableStateOf(false) }
    Panel(stroke = Down.copy(alpha = 0.22f)) {
        Text("Xoá dữ liệu", color = Ink, fontSize = 15.sp)
        Text(
            "Xoá hết giao dịch, số dư bốn ví về 0, hộp chờ trống. Giữ lại kiểu chu kỳ và danh sách app theo dõi. Không lấy lại được, nên sao lưu trước nếu còn cần.",
            color = Ink3, fontSize = 11.5.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 11.dp)
        )
        Row(Modifier.fillMaxWidth()) {
            SoftButton(
                if (armWipe) "Chắc chưa? Bấm lần nữa" else "Xoá sạch, bắt đầu lại",
                Modifier.weight(1f),
                danger = armWipe
            ) {
                if (!armWipe) {
                    armWipe = true
                    say("Bấm lần nữa để xoá thật", false)
                } else {
                    armWipe = false
                    Store.wipe()
                    Nav.armDel = null
                    say("Đã xoá sạch. Vào Đối soát ví nhập số dư đầu.", true)
                    onDone()
                }
            }
        }
    }

    Box(Modifier.height(24.dp))
}
