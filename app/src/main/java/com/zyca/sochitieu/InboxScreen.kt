package com.zyca.sochitieu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InboxScreen(say: (String) -> Unit) {
    val d = Store.data
    ScreenTitle("Hộp chờ", "Thông báo app đọc được, chờ anh duyệt")

    if (!NotifListener.isEnabled(androidx.compose.ui.platform.LocalContext.current)) {
        Panel(fill = Surf, border = Color(0x33FFC14D)) {
            Text("Chưa bật quyền đọc thông báo", color = Warm, fontSize = 14.sp,
                fontWeight = FontWeight.Medium)
            Text(
                "Vào phần Cài đặt của app để bật. Chưa bật thì hộp chờ sẽ luôn trống và anh phải ghi tay mọi khoản.",
                color = Ink2, fontSize = 12.5.sp, modifier = Modifier.padding(top = 6.dp)
            )
        }
        Box(Modifier.height(12.dp))
    }

    if (d.pending.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().padding(top = 50.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Hết rồi.", color = Ink3, fontSize = 14.sp)
            Text("Sổ sách của anh đã sạch.", color = Ink3, fontSize = 14.sp)
        }
        return
    }

    val shown = HashSet<String>()
    for (p in d.pending) {
        if (shown.contains(p.id)) continue
        if (p.pairedWith != null) {
            shown.add(p.id); shown.add(p.pairedWith)
            PairCard(p, say)
        } else if (p.incoming) {
            IncomingCard(p, say)
        } else {
            OutgoingCard(p, say)
        }
        Box(Modifier.height(10.dp))
    }
}

private fun clock(t: Long): String =
    SimpleDateFormat("HH:mm dd/MM", Locale.US).format(Date(t))

@Composable
private fun PairCard(p: Pending, say: (String) -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .background(Color(0x14FFC14D), RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x40FFC14D), RoundedCornerShape(18.dp))
            .padding(15.dp)
    ) {
        Column {
            Text("HAI THÔNG BÁO KHỚP CẶP · " + clock(p.time), color = Warm, fontSize = 11.sp,
                letterSpacing = 0.5.sp)
            val other = walletOf(p.pairWallet ?: "nh").label
            val here = walletOf(p.wallet).label
            Text(
                (if (p.incoming) "$other trừ " else "$here trừ ") + money(p.amount),
                color = Ink2, fontSize = 13.sp, modifier = Modifier.padding(top = 9.dp)
            )
            Text(
                (if (p.incoming) "$here cộng " else "$other cộng ") + money(p.amount),
                color = Ink2, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftButton("Gộp thành chuyển ví", Modifier.weight(1f), primary = true) {
                    Store.mergePair(p.id)
                    say("Đã gộp thành một lần chuyển ví")
                }
                SoftButton("Tách ra", Modifier.weight(1f)) {
                    Store.unpair(p.id)
                    say("Đã tách, giờ anh tự gán danh mục")
                }
            }
        }
    }
}

@Composable
private fun IncomingCard(p: Pending, say: (String) -> Unit) {
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.text.take(70), color = Ink, fontSize = 14.sp)
                Text(p.appLabel + " · " + clock(p.time), color = Ink3, fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
            Text("+" + money(p.amount), color = Up, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold)
        }
        Text("Tiền mới, hay tiền cũ đổi chỗ?", color = Ink3, fontSize = 12.5.sp,
            modifier = Modifier.padding(top = 11.dp))
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftButton("Khách Grab trả", Modifier.weight(1f), primary = true) {
                Store.pendingFromGrab(p.id)
                say("Chuyển ví Grab → " + walletOf(p.wallet).label + " · không tính thu")
            }
            SoftButton("Cuốc ngoài", Modifier.weight(1f)) {
                Store.pendingToThu(p.id, "ngoai_ck")
                say("Đã ghi thu " + money(p.amount) + " đ · Cuốc ngoài")
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftButton("Thu khác", Modifier.weight(1f)) {
                Store.pendingToThu(p.id, "khacthu")
                say("Đã ghi thu " + money(p.amount) + " đ · Khác")
            }
            SoftButton("Bỏ qua", Modifier.weight(1f)) {
                Store.dismissPending(p.id)
                say("Đã bỏ qua")
            }
        }
    }
}

@Composable
private fun OutgoingCard(p: Pending, say: (String) -> Unit) {
    Panel {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.text.take(70), color = Ink, fontSize = 14.sp)
                Text(p.appLabel + " · " + clock(p.time), color = Ink3, fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
            Text("−" + money(p.amount), color = Down, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold)
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var i = 0
            while (i < CATS.size) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    var j = 0
                    while (j < 3) {
                        val idx = i + j
                        if (idx < CATS.size) {
                            val c = CATS[idx]
                            TapBox(
                                Modifier.weight(1f).height(38.dp), radius = 10,
                                fill = Surf2, border = Line,
                                onClick = {
                                    Store.pendingToChi(p.id, c.id)
                                    say("Đã ghi " + money(p.amount) + " đ vào " + c.label)
                                }
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Dot(Color(c.color), 7)
                                    Text(c.label, color = Ink2, fontSize = 10.5.sp, maxLines = 1)
                                }
                            }
                        } else Box(Modifier.weight(1f))
                        j += 1
                    }
                }
                i += 3
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SoftButton("Bỏ qua", Modifier.weight(1f)) {
                Store.dismissPending(p.id)
                say("Đã bỏ qua")
            }
        }
    }
}
