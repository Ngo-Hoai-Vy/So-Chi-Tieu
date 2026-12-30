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
    val type: String,      // "thu" | "chi"
    val amount: Long,
    val cat: String,
    val wallet: String
) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("id", id); o.put("date", date); o.put("type", type)
        o.put("amount", amount); o.put("cat", cat); o.put("wallet", wallet)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): Tx = Tx(
            o.optString("id", System.nanoTime().toString()),
            o.optString("date", ""),
            o.optString("type", "chi"),
            o.optLong("amount", 0L),
            o.optString("cat", "khac"),
            o.optString("wallet", "cash")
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

/** Một app đã từng bắn thông báo, để người dùng chọn có theo dõi hay không. */
class SeenApp(val pkg: String, val label: String, val wallet: String, val watch: Boolean) {
    fun toJson(): JSONObject {
        val o = JSONObject()
        o.put("pkg", pkg); o.put("label", label); o.put("wallet", wallet); o.put("watch", watch)
        return o
    }

    companion object {
        fun fromJson(o: JSONObject): SeenApp = SeenApp(
            o.optString("pkg", ""),
            o.optString("label", ""),
            o.optString("wallet", "nh"),
            o.optBoolean("watch", false)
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
