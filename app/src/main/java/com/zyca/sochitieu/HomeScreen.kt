package com.zyca.sochitieu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(onOpenSettings: () -> Unit) {
    val d = Store.data
    val c = Store.cycle()
    val t = Store.totals()
    val thu = t.first
    val chi = t.second
    val con = t.third

    val title = if (d.cycleStart == 1) {
        "Tháng " + (shortDate(c.from).substring(3).trimStart('0'))
    } else "Chu kỳ " + shortDate(c.from)

    ScreenTitle(
        title,
        shortDate(c.from) + " – " + shortDate(c.to) + " · còn " + c.daysLeft + " ngày",
        "Cài đặt", onOpenSettings
    )

    // Thẻ số dư chính
    Panel(padding = 20, radius = 24, fill = Surf2) {
        Text("Còn lại trong chu kỳ", color = Ink2, fontSize = 13.sp)
        Text(
            moneyShort(con) + " đ",
            color = if (con < 0) Down else Ink,
            fontSize = 36.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 3.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniStat("Thu", moneyShort(thu), Up, Modifier.weight(1f))
            MiniStat("Chi", moneyShort(chi), Down, Modifier.weight(1f))
        }
        Box(
            Modifier.fillMaxWidth().padding(top = 16.dp).height(3.dp)
                .background(Color(0x1AFFFFFF), RoundedCornerShape(3.dp))
        ) {
            val frac = c.daysDone.toFloat() / c.totalDays.toFloat()
            Box(
                Modifier.fillMaxWidth(if (frac > 1f) 1f else frac).height(3.dp)
                    .background(Ink2, RoundedCornerShape(3.dp))
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp)) {
            Text("Ngày " + c.daysDone + "/" + c.totalDays, color = Ink3, fontSize = 12.sp)
            Box(Modifier.weight(1f))
            Text(money(if (c.daysDone > 0) chi / c.daysDone else 0L) + " đ/ngày",
                color = Ink3, fontSize = 12.sp)
        }
    }

    // Nguồn thu
    val srcs = Store.bySource()
    if (srcs.isNotEmpty()) {
        val line = StringBuilder("Thu từ: ")
        for (i in srcs.indices) {
            if (i > 0) line.append(" · ")
            line.append(catOf(srcs[i].first).label).append(" ").append(moneyShort(srcs[i].second))
        }
        Text(line.toString(), color = Ink3, fontSize = 12.sp,
            modifier = Modifier.padding(top = 10.dp))
    }

    Label("Ví của anh · tổng " + moneyShort(Store.totalBalance()))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (w in WALLETS) {
            Box(
                Modifier.width(140.dp)
                    .background(Surf, RoundedCornerShape(18.dp))
                    .border(1.dp, Line, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Dot(Color(w.color), 8)
                    Text(w.label, color = Ink2, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 9.dp))
                    Text(money(d.balances[w.id] ?: 0L), color = Ink, fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
                    Text(if (w.note.isEmpty()) " " else w.note, color = Ink3, fontSize = 10.sp,
                        modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }

    Label("Tiền đi đâu")
    val cats = Store.byCategory()
    if (cats.isEmpty()) {
        Panel { Text("Chu kỳ này chưa có khoản chi nào.", color = Ink3, fontSize = 14.sp) }
    } else {
        Panel(padding = 16, radius = 24) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Donut(cats, chi)
                Column(Modifier.padding(start = 16.dp)) {
                    val n = if (cats.size > 4) 4 else cats.size
                    for (i in 0 until n) {
                        val cc = catOf(cats[i].first)
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Dot(Color(cc.color), 8)
                            Text(cc.label, color = Ink, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(pct(cats[i].second, chi), color = Ink2, fontSize = 13.sp,
                                fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(top = 12.dp)) {
            for (p in cats) {
                val cc = catOf(p.first)
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        .background(Surf, RoundedCornerShape(14.dp))
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(34.dp)
                            .background(Color(cc.color).copy(alpha = 0.16f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(cc.label.substring(0, 1), color = Color(cc.color),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(cc.label, color = Ink, fontSize = 14.sp)
                        Text(pct(p.second, chi) + " chi tiêu", color = Ink3, fontSize = 11.sp)
                    }
                    Text(money(p.second), color = Ink, fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun pct(v: Long, total: Long): String {
    if (total <= 0L) return "0%"
    return Math.round(v * 100.0 / total).toString() + "%"
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(Color(0x0DFFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column {
            Text(label, color = Ink2, fontSize = 12.sp)
            Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun Donut(cats: List<Pair<String, Long>>, total: Long) {
    Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(120.dp)) {
            if (total <= 0L) return@Canvas
            val w = 26f
            var start = -90f
            val inset = w / 2f
            for (p in cats) {
                val sweep = (p.second.toFloat() / total.toFloat()) * 360f
                val gap = if (sweep > 6f) 2f else 0f
                drawArc(
                    color = Color(catOf(p.first).color),
                    startAngle = start,
                    sweepAngle = sweep - gap,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    style = Stroke(width = w)
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Đã chi", color = Ink2, fontSize = 11.sp)
            Text(moneyShort(total), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
