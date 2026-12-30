package com.zyca.sochitieu

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- Danh mục, ví, thao tác chuyển ví ----------

class Cat(val id: String, val label: String, val color: Long)

val CATS: List<Cat> = listOf(
    Cat("an", "Ăn uống", 0xFFFF8A5B),
    Cat("xang", "Xăng xe", 0xFFFFC14D),
    Cat("xe", "Xe cộ", 0xFF7C8AFF),
    Cat("nha", "Nhà cửa", 0xFF4ECDC4),
    Cat("mua", "Mua sắm", 0xFFF56EB3),
    Cat("suckhoe", "Sức khoẻ", 0xFF6BD88E),
    Cat("giadinh", "Hiếu hỉ, gia đình", 0xFFB983FF),
    Cat("giaitri", "Giải trí", 0xFF4DA6FF),
    Cat("khac", "Khác", 0xFF8A8F9C)
)

/** Danh mục thu, dùng cho báo cáo. */
class ThuCat(val id: String, val label: String, val color: Long)

val THU_CATS: List<ThuCat> = listOf(
    ThuCat("grab", "Grab", 0xFF4ADE80),
    ThuCat("ngoai", "Cuốc ngoài", 0xFF4DA6FF),
    ThuCat("tip", "Tiền tip", 0xFFFFC14D),
    ThuCat("luong", "Lương", 0xFF5B8DEF),
    ThuCat("khacthu", "Khác", 0xFF8A8F9C)
)

/**
 * Một nút ghi thu. Nhiều nút có thể cùng đổ về một danh mục: cuốc ngoài trả tiền mặt
 * và trả chuyển khoản là hai nút, vì tiền vào hai ví khác nhau, nhưng khi xem báo cáo
 * thì gộp chung thành "Cuốc ngoài".
 */
class Src(val id: String, val label: String, val wallet: String, val cat: String)

val SRCS: List<Src> = listOf(
    Src("grab", "Grab (số ròng)", "grab", "grab"),
    Src("ngoai_cash", "Cuốc ngoài · tiền mặt", "cash", "ngoai"),
    Src("ngoai_ck", "Cuốc ngoài · chuyển khoản", "nh", "ngoai"),
    Src("tip", "Tip tiền mặt", "cash", "tip"),
    Src("luong", "Lương", "nh", "luong"),
    Src("khacthu", "Khác", "cash", "khacthu")
)

fun srcOf(id: String): Src? {
    for (s in SRCS) if (s.id == id) return s
    return null
}

class Wallet(val id: String, val label: String, val color: Long, val note: String = "")

val WALLETS: List<Wallet> = listOf(
    Wallet("cash", "Tiền mặt", 0xFF6BD88E),
    Wallet("momo", "MoMo", 0xFFF56EB3),
    Wallet("nh", "Ngân hàng", 0xFF5B8DEF),
    Wallet("grab", "Ví Grab", 0xFF4ADE80, "ví tín dụng + ví tiền mặt")
)

class MoveDef(val id: String, val label: String, val hint: String, val from: String, val to: String)

val MOVES: List<MoveDef> = listOf(
    MoveDef("napgrab", "Nạp ví tín dụng từ bank", "Ngân hàng → Grab", "nh", "grab"),
    MoveDef("napgrabmomo", "Nạp ví tín dụng từ MoMo", "MoMo → Grab", "momo", "grab"),
    MoveDef("rutgrab", "Rút ví tiền mặt về bank", "Grab → Ngân hàng", "grab", "nh"),
    MoveDef("khachtra", "Khách trả tiền mặt", "Grab → Tiền mặt", "grab", "cash"),
    MoveDef("khachck", "Khách Grab trả chuyển khoản", "Grab → Ngân hàng", "grab", "nh"),
    MoveDef("napmomo", "Nạp MoMo từ bank", "Ngân hàng → MoMo", "nh", "momo"),
    MoveDef("momobank", "Chuyển MoMo về bank", "MoMo → Ngân hàng", "momo", "nh"),
    MoveDef("rutatm", "Rút tiền ATM", "Ngân hàng → Tiền mặt", "nh", "cash")
)

/**
 * Icon vẽ bằng đường path, cùng hệ toạ độ 24x24 như SVG. Compose dựng lại được bằng
 * PathParser nên dùng chung một chuỗi với bản web, khỏi phải vẽ hai lần.
 */
val ICONS: Map<String, String> = mapOf(
    "an" to "M7 3v8M5 3v4a2 2 0 0 0 4 0V3M17 3c-1.4 0-2.4 2-2.4 4.4S16 11 17 11v10M7 11v10",
    "xang" to "M4 20V5a2 2 0 0 1 2-2h5a2 2 0 0 1 2 2v15M3 20h12M6 8.5h5M16.5 8l2.5 2.5V16a1.5 1.5 0 0 0 3 0v-6l-2.5-2.5",
    "xe" to "M5 13l1.6-4.3A2 2 0 0 1 8.5 7h7a2 2 0 0 1 1.9 1.7L19 13M5 13h14v4H5zM7.5 17v1.6M16.5 17v1.6",
    "nha" to "M4 11l8-7 8 7M6.5 10v9h11v-9",
    "mua" to "M5.5 8h13l-1 11.5h-11zM9 8V6a3 3 0 0 1 6 0v2",
    "suckhoe" to "M3.6 12a8.4 8.4 0 1 0 16.8 0a8.4 8.4 0 1 0 -16.8 0M12 8v8M8 12h8",
    "giadinh" to "M4.5 11h15v8.5h-15zM3.5 7.5h17V11h-17zM12 7.5v12M12 7.5S10.8 3.5 8.8 3.5a2 2 0 0 0 0 4M12 7.5s1.2-4 3.2-4a2 2 0 0 1 0 4",
    "giaitri" to "M3.6 12a8.4 8.4 0 1 0 16.8 0a8.4 8.4 0 1 0 -16.8 0M10.2 9.2l5 2.8-5 2.8z",
    "khac" to "M6 12h.01M12 12h.01M18 12h.01",
    "grab" to "M3.6 12a8.4 8.4 0 1 0 16.8 0a8.4 8.4 0 1 0 -16.8 0M9.1 12a2.9 2.9 0 1 0 5.8 0a2.9 2.9 0 1 0 -5.8 0M12 3.6V9M4.4 16.4l4.3-2.5M19.6 16.4l-4.3-2.5",
    "ngoai" to "M12 20.5s6.5-6 6.5-10.5a6.5 6.5 0 1 0-13 0c0 4.5 6.5 10.5 6.5 10.5zM9.6 10a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0",
    "tip" to "M12 19.6l-6.1-5.9a3.9 3.9 0 0 1 6.1-4.8 3.9 3.9 0 0 1 6.1 4.8z",
    "luong" to "M4 8h16v11.5H4zM9 8V6a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2M4 13h16",
    "khacthu" to "M3.6 12a8.4 8.4 0 1 0 16.8 0a8.4 8.4 0 1 0 -16.8 0M12 8v8M8 12h8",
    "cash" to "M3 9.5a2.5 2.5 0 0 1 2.5-2.5h13a2.5 2.5 0 0 1 2.5 2.5v5a2.5 2.5 0 0 1-2.5 2.5h-13a2.5 2.5 0 0 1-2.5-2.5zM9.6 12a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0",
    "momo" to "M3 9.5a3.5 3.5 0 0 1 3.5-3.5h11a3.5 3.5 0 0 1 3.5 3.5v5a3.5 3.5 0 0 1-3.5 3.5h-11a3.5 3.5 0 0 1-3.5-3.5zM7 14.5v-5l2.4 2.6L11.8 9.5v5M13.6 14.5v-5L16 12.1l2.4-2.6v5",
    "nh" to "M3.5 10L12 4.5l8.5 5.5M5.5 10v8M9.5 10v8M14.5 10v8M18.5 10v8M3.5 19.5h17",
    "move" to "M5 12h13M13 7l5 5-5 5",
    "chuyen" to "M5 12h13M13 7l5 5-5 5",
    "navhome" to "M4 11l8-7 8 7M6 10v9h12v-9",
    "navadd" to "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0M12 8.5v7M8.5 12h7",
    "navbox" to "M4 7h16v12H4zM4 12h4l1.5 2.5h5L16 12h4"
)

fun iconOf(id: String): String = ICONS[id] ?: ICONS["khac"]!!

fun catOf(id: String): Cat {
    for (c in CATS) if (c.id == id) return c
    for (t in THU_CATS) if (t.id == id) return Cat(t.id, t.label, t.color)
    return Cat(id, "Khác", 0xFF8A8F9C)
}

fun walletOf(id: String): Wallet {
    for (w in WALLETS) if (w.id == id) return w
    return Wallet(id, id, 0xFF8A8F9C)
}

// ---------- Bản ghi ----------

class Tx(
    val id: String,
    val date: String,      // yyyy-MM-dd
    val type: String,      // "thu" | "chi" | "chuyen"
    val amount: Long,
    val cat: String,
    val wallet: String,    // với "chuyen" đây là ví nhận
    val from: String = ""  // chỉ dùng cho "chuyen": ví chuyển đi
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id); o.put("date", date); o.put("type", type)
        o.put("amount", amount); o.put("cat", cat); o.put("wallet", wallet)
        if (from.isNotEmpty()) o.put("from", from)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Tx = Tx(
            o.optString("id", System.nanoTime().toString()),
            o.optString("date", ""),
            o.optString("type", "chi"),
            o.optLong("amount", 0L),
            o.optString("cat", "khac"),
            o.optString("wallet", "cash"),
            o.optString("from", "")
        )
    }
}

/** Một thông báo đã đọc được, đang chờ người dùng duyệt. */
class Pending(
    val id: String,
    val time: Long,
    val pkg: String,
    val appLabel: String,
    val wallet: String,
    val amount: Long,
    val incoming: Boolean,
    val text: String,
    val pairedWith: String? = null,   // id của thông báo khớp cặp
    val pairWallet: String? = null    // ví bên kia của cặp
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id); o.put("time", time); o.put("pkg", pkg)
        o.put("appLabel", appLabel); o.put("wallet", wallet)
        o.put("amount", amount); o.put("incoming", incoming); o.put("text", text)
        if (pairedWith != null) o.put("pairedWith", pairedWith)
        if (pairWallet != null) o.put("pairWallet", pairWallet)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Pending = Pending(
            o.optString("id", System.nanoTime().toString()),
            o.optLong("time", 0L),
            o.optString("pkg", ""),
            o.optString("appLabel", ""),
            o.optString("wallet", "nh"),
            o.optLong("amount", 0L),
            o.optBoolean("incoming", false),
            o.optString("text", ""),
            if (o.has("pairedWith")) o.optString("pairedWith") else null,
            if (o.has("pairWallet")) o.optString("pairWallet") else null
        )
    }
}

/**
 * Một app đã từng bắn thông báo CÓ SỐ TIỀN, để người dùng chọn có theo dõi hay không.
 * App nào thông báo không có số tiền thì không được ghi vào đây, nhờ vậy danh sách
 * không bị lẫn game với app nhắn tin.
 *
 * lastText/lastAmount/lastTime giữ lại thông báo có tiền gần nhất lúc app còn tắt,
 * để khi người dùng bật lên thì khoản đó được đưa vào hộp chờ thay vì mất trắng.
 */
class SeenApp(
    val pkg: String,
    val label: String,
    val wallet: String,
    val watch: Boolean,
    val seen: Int = 0,
    val lastText: String = "",
    val lastAmount: Long = 0L,
    val lastTime: Long = 0L,
    val lastIn: Boolean = false
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("pkg", pkg); o.put("label", label); o.put("wallet", wallet); o.put("watch", watch)
        o.put("seen", seen); o.put("lastText", lastText); o.put("lastAmount", lastAmount)
        o.put("lastTime", lastTime); o.put("lastIn", lastIn)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): SeenApp = SeenApp(
            o.optString("pkg", ""),
            o.optString("label", ""),
            o.optString("wallet", "nh"),
            o.optBoolean("watch", false),
            o.optInt("seen", 0),
            o.optString("lastText", ""),
            o.optLong("lastAmount", 0L),
            o.optLong("lastTime", 0L),
            o.optBoolean("lastIn", false)
        )
    }
}

class AppData(
    val cycleStart: Int = 1,
    val balances: Map<String, Long> = mapOf("cash" to 0L, "momo" to 0L, "nh" to 0L, "grab" to 0L),
    val txs: List<Tx> = emptyList(),
    val pending: List<Pending> = emptyList(),
    val apps: List<SeenApp> = emptyList()
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("cycleStart", cycleStart)
        val b = JSONObject()
        for ((k, v) in balances) b.put(k, v)
        o.put("balances", b)
        val t = JSONArray(); for (x in txs) t.put(x.toJson()); o.put("txs", t)
        val p = JSONArray(); for (x in pending) p.put(x.toJson()); o.put("pending", p)
        val a = JSONArray(); for (x in apps) a.put(x.toJson()); o.put("apps", a)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): AppData {
            val bal = HashMap<String, Long>()
            for (w in WALLETS) bal[w.id] = 0L
            val b = o.optJSONObject("balances")
            if (b != null) {
                val keys = b.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    bal[k] = b.optLong(k, 0L)
                }
            }
            val txs = ArrayList<Tx>()
            val ta = o.optJSONArray("txs")
            if (ta != null) for (i in 0 until ta.length()) {
                val it = ta.optJSONObject(i); if (it != null) txs.add(Tx.fromJson(it))
            }
            val pend = ArrayList<Pending>()
            val pa = o.optJSONArray("pending")
            if (pa != null) for (i in 0 until pa.length()) {
                val it = pa.optJSONObject(i); if (it != null) pend.add(Pending.fromJson(it))
            }
            val apps = ArrayList<SeenApp>()
            val aa = o.optJSONArray("apps")
            if (aa != null) for (i in 0 until aa.length()) {
                val it = aa.optJSONObject(i); if (it != null) apps.add(SeenApp.fromJson(it))
            }
            return AppData(o.optInt("cycleStart", 1), bal, txs, pend, apps)
        }
    }
}

// ---------- Ngày tháng và chu kỳ ----------

private val DAY_FMT = SimpleDateFormat("yyyy-MM-dd", Locale.US)

fun todayStr(): String = DAY_FMT.format(Date())

fun dayKey(d: Date): String = DAY_FMT.format(d)

fun parseDay(s: String): Date? = try {
    DAY_FMT.parse(s)
} catch (e: Exception) {
    null
}

class Cycle(val from: Date, val to: Date) {
    fun contains(dateStr: String): Boolean {
        val d = parseDay(dateStr) ?: return false
        return !d.before(from) && !d.after(to)
    }

    val totalDays: Int
        get() = ((to.time - from.time) / 86400000L).toInt() + 1

    val daysDone: Int
        get() {
            val n = ((Date().time - from.time) / 86400000L).toInt() + 1
            return if (n < 1) 1 else if (n > totalDays) totalDays else n
        }

    val daysLeft: Int
        get() {
            val n = totalDays - daysDone
            return if (n < 0) 0 else n
        }
}

fun cycleOf(startDay: Int): Cycle {
    val now = Calendar.getInstance()
    val c = Calendar.getInstance()
    c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
    c.set(Calendar.DAY_OF_MONTH, 1)
    if (now.get(Calendar.DAY_OF_MONTH) < startDay) c.add(Calendar.MONTH, -1)
    val maxStart = c.getActualMaximum(Calendar.DAY_OF_MONTH)
    c.set(Calendar.DAY_OF_MONTH, if (startDay > maxStart) maxStart else startDay)
    val from = c.time
    val e = Calendar.getInstance()
    e.time = from
    e.add(Calendar.MONTH, 1)
    e.add(Calendar.DAY_OF_MONTH, -1)
    e.set(Calendar.HOUR_OF_DAY, 23); e.set(Calendar.MINUTE, 59)
    e.set(Calendar.SECOND, 59); e.set(Calendar.MILLISECOND, 999)
    return Cycle(from, e.time)
}

fun shortDate(d: Date): String = SimpleDateFormat("dd/MM", Locale.US).format(d)

// ---------- Số tiền ----------

fun money(n: Long): String {
    val neg = n < 0
    val s = StringBuilder(Math.abs(n).toString())
    var i = s.length - 3
    while (i > 0) {
        s.insert(i, '.')
        i -= 3
    }
    return (if (neg) "−" else "") + s.toString()
}

fun moneyShort(n: Long): String {
    val neg = n < 0
    val v = Math.abs(n)
    val s: String = when {
        v >= 1_000_000L -> {
            val t = v / 1_000_000.0
            val str = if (t >= 10) String.format(Locale.US, "%.1f", t)
            else String.format(Locale.US, "%.2f", t)
            str.trimEnd('0').trimEnd('.').replace('.', ',') + "tr"
        }
        v >= 1_000L -> (Math.round(v / 1000.0)).toString() + "k"
        else -> v.toString()
    }
    return (if (neg) "−" else "") + s
}
