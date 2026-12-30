package com.zyca.sochitieu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AddScreen(say: (String) -> Unit, done: () -> Unit) {
    var mode by remember { mutableStateOf("chi") }
    var amount by remember { mutableLongStateOf(0L) }
    var wallet by remember { mutableStateOf("cash") }

    val sub = when (mode) {
        "chi" -> "Gõ số tiền, chạm danh mục là xong"
        "thu" -> "Thu nhập Grab lấy số ròng trong app Grab"
        else -> "Tiền đổi chỗ giữa các ví, không tính thu chi"
    }

    ScreenTitle("Ghi sổ", sub)

    Segmented(
        listOf(Pair("chi", "Chi"), Pair("thu", "Thu"), Pair("chuyen", "Chuyển ví")),
        mode
    ) { mode = it }

    Column(
        Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            if (amount == 0L) "0" else money(amount),
            color = if (amount == 0L) Ink3 else Ink,
            fontSize = 42.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text("ĐỒNG", color = Ink3, fontSize = 11.sp, letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 6.dp))
    }

    Row(
        Modifier.fillMaxWidth().padding(bottom = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (q in listOf(20000L, 50000L, 100000L, 200000L)) {
            TapBox(Modifier.weight(1f).height(38.dp), radius = 999, border = Line,
                onClick = { amount = q }) {
                Text(moneyShort(q), color = Ink2, fontSize = 12.sp)
            }
        }
    }

    if (mode == "chi") {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (w in listOf("cash", "momo", "nh")) {
                val on = w == wallet
                TapBox(
                    Modifier.weight(1f).height(38.dp), radius = 999,
                    fill = if (on) Ink else Color.Transparent,
                    border = if (on) Ink else Line,
                    onClick = { wallet = w }
                ) {
                    Text(walletOf(w).label, color = if (on) Bg else Ink2, fontSize = 12.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }

    KeyPad { k ->
        amount = when (k) {
            "del" -> amount / 10
            "000" -> if (amount == 0L) 0L else amount * 1000
            else -> {
                val v = amount * 10 + (k.toLongOrNull() ?: 0L)
                if (v > 999_999_999L) amount else v
            }
        }
    }

    when (mode) {
        "chi" -> {
            Label("Chạm danh mục để lưu")
            GridOfTwo(CATS.map { Triple(it.id, it.label, it.color) }) { id ->
                if (amount <= 0L) say("Gõ số tiền trước đã")
                else {
                    Store.addChi(amount, id, wallet)
                    say("Đã ghi chi " + money(amount) + " đ · " + catOf(id).label)
                    amount = 0L; done()
                }
            }
        }
        "thu" -> {
            Label("Chạm nguồn thu để lưu")
            GridOfTwo(SRCS.map { Triple(it.id, it.label, catOf(it.cat).color) }) { id ->
                if (amount <= 0L) say("Gõ số tiền trước đã")
                else {
                    val s = srcOf(id)
                    Store.addThu(amount, id)
                    say(
                        "Đã ghi thu " + money(amount) + " đ · " +
                            (s?.label ?: "Khác") + " → " + walletOf(s?.wallet ?: "cash").label
                    )
                    amount = 0L; done()
                }
            }
        }
        else -> {
            Label("Chạm việc anh vừa làm")
            Column {
                for (m in MOVES) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TapBox(
                            Modifier.fillMaxWidth().height(62.dp),
                            onClick = {
                                if (amount <= 0L) say("Gõ số tiền trước đã")
                                else {
                                    Store.move(amount, m.from, m.to)
                                    say(m.label + " " + money(amount) + " đ · không tính thu chi")
                                    amount = 0L; done()
                                }
                            }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(34.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("→", color = Acc, fontSize = 17.sp)
                                }
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(m.label, color = Ink, fontSize = 14.sp)
                                    Text(m.hint, color = Ink3, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(Modifier.height(16.dp))
}

@Composable
private fun GridOfTwo(items: List<Triple<String, String, Long>>, onPick: (String) -> Unit) {
    var i = 0
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        while (i < items.size) {
            val a = items[i]
            val b = if (i + 1 < items.size) items[i + 1] else null
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                CatCell(a, Modifier.weight(1f), onPick)
                if (b != null) CatCell(b, Modifier.weight(1f), onPick)
                else Box(Modifier.weight(1f))
            }
            i += 2
        }
    }
}

@Composable
private fun CatCell(
    item: Triple<String, String, Long>,
    modifier: Modifier,
    onPick: (String) -> Unit
) {
    TapBox(modifier.height(50.dp), onClick = { onPick(item.first) }) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Dot(Color(item.third), 9)
            Text(item.second, color = Ink, fontSize = 13.sp)
        }
    }
}
