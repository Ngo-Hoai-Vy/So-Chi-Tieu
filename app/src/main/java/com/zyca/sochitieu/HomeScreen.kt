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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Date

@Composable
fun HomeScreen(onOpenSettings: () -> Unit, say: (String, Boolean) -> Unit) {
    val d = Store.data
    val c = Store.cycle()
    val t = Store.totals()
    val thu = t.first
    val chi = t.second
    val con = t.third
    val all = c.totalDays
    val done = c.daysDone

    val cal = Calendar.getInstance()
    cal.time = c.from
    val title = if (d.cycleStart == 1) "Tháng " + (cal.get(Calendar.MONTH) + 1)
    else "Chu kỳ " + shortDate(c.from)

    ScreenTitle(
        title,
        shortDate(c.from) + " – " + shortDate(c.to) + " · còn " + c.daysLeft + " ngày",
        "Cài đặt", onOpenSettings
    )

    HeroCard(thu, chi, con, done, all)

    Label("Bảy ngày gần nhất", "tổng " + moneyShort(week().second))
    WeekChart()

    Label("Tiền ở đâu ra")
    val srcs = Store.bySource()
    if (srcs.isEmpty()) {
        Panel { Text("Chu kỳ này chưa ghi khoản thu nào.", color = Ink3, fontSize = 13.sp) }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (p in srcs) {
                val cc = catOf(p.first)
                val frac = if (thu > 0) p.second.toFloat() / thu.toFloat() else 0f
                ListRow(
                    p.first, Color(cc.color), cc.n(),
                    pct(p.second, thu) + " thu nhập",
                    money(p.second), Up, frac
                )
            }
        }
    }

    Label("Ví của anh", "tổng " + moneyShort(Store.totalBalance()))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        for (w in WALLETS) {
            Box(
                Modifier.width(146.dp)
                    .background(S1, RoundedCornerShape(20.dp))
                    .border(1.dp, Line, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Column {
                    IcoBox(w.id, Color(w.color), 30, 16, 10)
                    Text(w.label, color = Ink2, fontSize = 12.sp,
                        modifier = Modifier.padding(top = 11.dp))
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
        Panel { Text("Chu kỳ này chưa có khoản chi nào.", color = Ink3, fontSize = 13.sp) }
    } else {
        Panel(padding = 18, radius = 20) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Donut(cats, chi)
                Column(Modifier.padding(start = 18.dp)) {
                    val n = if (cats.size > 4) 4 else cats.size
                    for (i in 0 until n) {
                        val cc = catOf(cats[i].first)
                        Row(
                            Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Dot(Color(cc.color), 7)
                            Text(cc.n(), color = Ink2, fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f), maxLines = 1)
                            Text(pct(cats[i].second, chi), color = Ink, fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Column(
            Modifier.padding(top = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (p in cats) {
                val cc = catOf(p.first)
                val frac = if (chi > 0) p.second.toFloat() / chi.toFloat() else 0f
                ListRow(
                    p.first, Color(cc.color), cc.n(),
                    pct(p.second, chi) + " chi tiêu",
                    money(p.second), Ink, frac
                )
            }
        }
    }

    Label("Gần đây", "chạm hai lần để xoá")
    RecentList(say)

    Box(Modifier.height(10.dp))
}

private fun Cat.n(): String = this.label

private fun pct(v: Long, total: Long): String {
    if (total <= 0L) return "0%"
    return Math.round(v * 100.0 / total).toString() + "%"
}

@Composable
private fun HeroCard(thu: Long, chi: Long, con: Long, done: Int, all: Int) {
    val tf = if (all > 0) done.toFloat() / all.toFloat() else 0f
    val sf = if (thu > 0) chi.toFloat() / thu.toFloat() else 0f
    val over = sf > tf
    Box(
        Modifier.fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(HeroA, HeroB)),
                RoundedCornerShape(28.dp)
            )
            .border(1.dp, Line2, RoundedCornerShape(28.dp))
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 20.dp)
    ) {
        Column {
            Text("CÒN LẠI TRONG CHU KỲ", color = Ink2, fontSize = 11.5.sp, letterSpacing = 1.sp)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                Text(
                    moneyShort(con),
                    color = if (con < 0) Down else Ink,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("đ", color = Ink2, fontSize = 18.sp,
                    modifier = Modifier.padding(start = 5.dp, bottom = 5.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStat("Thu", moneyShort(thu), Up, Modifier.weight(1f))
                MiniStat("Chi", moneyShort(chi), Down, Modifier.weight(1f))
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (thu > 0) "Đã tiêu " + Math.round(sf * 100) + "% thu nhập" else "Nhịp tiêu",
                    color = Ink2, fontSize = 11.5.sp, modifier = Modifier.weight(1f)
                )
                val tagColor = if (thu <= 0) Up else if (over) Down else Up
                Box(
                    Modifier.background(tagColor.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (thu <= 0) "chưa có thu" else if (over) "vượt nhịp" else "dư nhịp",
                        color = tagColor, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                Modifier.fillMaxWidth().padding(top = 9.dp).height(7.dp)
                    .background(Color(0x12FFFFFF), RoundedCornerShape(7.dp))
            ) {
                Box(
                    Modifier.fillMaxWidth(if (tf > 1f) 1f else tf).height(7.dp)
                        .background(Color(0x2BFFFFFF), RoundedCornerShape(7.dp))
                )
                Box(
                    Modifier.fillMaxWidth(if (sf > 1f) 1f else sf).height(7.dp)
                        .background(
                            Brush.horizontalGradient(
                                if (over) listOf(Down, Warm) else listOf(Acc, Up)
                            ),
                            RoundedCornerShape(7.dp)
                        )
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Ngày $done/$all", color = Ink3, fontSize = 11.sp)
                Box(Modifier.weight(1f))
                Text(
                    money(if (done > 0) chi / done else 0L) + " đ/ngày",
                    color = Ink3, fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(Color(0x0AFFFFFF), RoundedCornerShape(14.dp))
            .border(1.dp, Color(0x0AFFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Column {
            Text(label, color = Ink2, fontSize = 11.5.sp)
            Text(value, color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/** Trả về bảy ngày gần nhất và tổng chi của chúng. */
private fun week(): Pair<List<Triple<String, Long, Boolean>>, Long> {
    val byDay = HashMap<String, Long>()
    for (t in Store.data.txs) {
        if (t.type != "chi") continue
        byDay[t.date] = (byDay[t.date] ?: 0L) + t.amount
    }
    val names = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
    val out = ArrayList<Triple<String, Long, Boolean>>()
    var total = 0L
    for (k in 6 downTo 0) {
        val cal = Calendar.getInstance()
        cal.time = Date()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_MONTH, -k)
        val key = dayKey(cal.time)
        val v = byDay[key] ?: 0L
        total += v
        out.add(Triple(names[cal.get(Calendar.DAY_OF_WEEK) - 1], v, k == 0))
    }
    return Pair(out, total)
}

@Composable
private fun WeekChart() {
    val days = week().first
    var mx = 0L
    for (x in days) if (x.second > mx) mx = x.second
    Row(
        Modifier.fillMaxWidth()
            .background(S1, RoundedCornerShape(20.dp))
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (x in days) {
            val h = if (x.second > 0L && mx > 0L) {
                val v = Math.round(x.second.toDouble() / mx.toDouble() * 62.0).toInt()
                if (v < 12) 12 else v
            } else 5
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    Modifier.fillMaxWidth().height(h.dp)
                        .background(
                            if (x.third) Acc else Color(0x38FFFFFF),
                            RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp,
                                bottomStart = 3.dp, bottomEnd = 3.dp)
                        )
                )
                Text(
                    x.first,
                    color = if (x.third) Ink else Ink3,
                    fontSize = 10.sp,
                    fontWeight = if (x.third) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentList(say: (String, Boolean) -> Unit) {
    val list = Store.recent()
    if (list.isEmpty()) {
        Panel { Text("Chưa ghi khoản nào.", color = Ink3, fontSize = 13.sp) }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (t in list) {
            val armed = Nav.armDel == t.id
            val isMove = t.type == "chuyen"
            val cc = catOf(t.cat)
            val color = if (isMove) Acc else Color(cc.color)
            val title = if (isMove) walletOf(t.from).label + " → " + walletOf(t.wallet).label
            else cc.label
            val sub = shortDay(t.date) + (if (isMove) "" else " · " + walletOf(t.wallet).label)
            val amt = when {
                armed -> "Xoá?"
                t.type == "thu" -> "+" + money(t.amount)
                isMove -> money(t.amount)
                else -> "−" + money(t.amount)
            }
            val amtColor = when {
                t.type == "thu" -> Up
                isMove -> Ink2
                else -> Ink
            }
            ListRow(
                if (isMove) "move" else t.cat, color, title, sub, amt, amtColor,
                -1f, armed
            ) {
                if (armed) {
                    Nav.armDel = null
                    Store.deleteTx(t.id)
                    say("Đã xoá " + money(t.amount) + " đ", true)
                } else {
                    Nav.armDel = t.id
                    say("Chạm lần nữa để xoá khoản này", false)
                }
            }
        }
    }
}

private fun shortDay(iso: String): String {
    val p = iso.split("-")
    return if (p.size == 3) p[2] + "/" + p[1] else iso
}

@Composable
private fun Donut(cats: List<Pair<String, Long>>, total: Long) {
    Box(Modifier.size(118.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(118.dp)) {
            if (total <= 0L) return@Canvas
            val w = 26f
            var start = -90f
            val inset = w / 2f
            for (p in cats) {
                val sweep = (p.second.toFloat() / total.toFloat()) * 360f
                val gap = if (sweep > 8f) 3f else 0f
                drawArc(
                    color = Color(catOf(p.first).color),
                    startAngle = start,
                    sweepAngle = sweep - gap,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    style = Stroke(width = w, cap = StrokeCap.Round)
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ĐÃ CHI", color = Ink2, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(moneyShort(total), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}
