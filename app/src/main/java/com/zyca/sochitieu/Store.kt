package com.zyca.sochitieu

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject
import java.io.File

/**
 * Toàn bộ trạng thái của app nằm ở đây, lưu thành một file JSON trong vùng riêng
 * của app. Dữ liệu nhỏ nên đọc ghi cả file một lần là đủ, chưa cần cơ sở dữ liệu.
 */
object Store {

    private const val FILE_NAME = "so-chi-tieu.json"
    private var dir: File? = null

    val state = mutableStateOf(AppData())

    var data: AppData
        get() = state.value
        set(v) {
            state.value = v
            persist()
        }

    fun init(ctx: Context) {
        if (dir != null) return
        dir = ctx.filesDir
        load()
    }

    private fun file(): File? {
        val d = dir ?: return null
        return File(d, FILE_NAME)
    }

    private fun load() {
        val f = file() ?: return
        if (!f.exists()) return
        try {
            val raw = f.readText(Charsets.UTF_8)
            if (raw.isBlank()) return
            state.value = AppData.fromJson(JSONObject(raw))
        } catch (e: Exception) {
            // file hỏng thì bỏ qua, giữ dữ liệu rỗng còn hơn làm app chết
        }
    }

    private fun persist() {
        val f = file() ?: return
        try {
            val tmp = File(f.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(state.value.toJson().toString(), Charsets.UTF_8)
            if (f.exists()) f.delete()
            tmp.renameTo(f)
        } catch (e: Exception) {
            // ignore
        }
    }

    /** Dịch vụ đọc thông báo chạy ở tiến trình khác lúc app đang đóng. */
    fun reloadFromDisk() {
        load()
    }

    fun exportJson(): String = state.value.toJson().toString()

    fun importJson(raw: String): Boolean {
        return try {
            val d = AppData.fromJson(JSONObject(raw))
            data = d
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- Thay đổi ----------

    private fun newId(): String = System.currentTimeMillis().toString() + "-" +
        (Math.random() * 100000).toInt().toString()

    private fun bal(d: AppData, wallet: String, delta: Long): Map<String, Long> {
        val m = HashMap(d.balances)
        m[wallet] = (m[wallet] ?: 0L) + delta
        return m
    }

    fun addChi(amount: Long, cat: String, wallet: String) {
        val d = data
        val tx = Tx(newId(), todayStr(), "chi", amount, cat, wallet)
        data = AppData(d.cycleStart, bal(d, wallet, -amount), d.txs + tx, d.pending, d.apps)
    }

    fun addThu(amount: Long, srcId: String) {
        val d = data
        val src = srcOf(srcId)
        val wallet = src?.wallet ?: "cash"
        val cat = src?.cat ?: "khacthu"
        val tx = Tx(newId(), todayStr(), "thu", amount, cat, wallet)
        data = AppData(d.cycleStart, bal(d, wallet, amount), d.txs + tx, d.pending, d.apps)
    }

    fun move(amount: Long, from: String, to: String) {
        val d = data
        val m = HashMap(d.balances)
        m[from] = (m[from] ?: 0L) - amount
        m[to] = (m[to] ?: 0L) + amount
        data = AppData(d.cycleStart, m, d.txs, d.pending, d.apps)
    }

    fun setCycleStart(day: Int) {
        val d = data
        data = AppData(day, d.balances, d.txs, d.pending, d.apps)
    }

    fun setWatch(pkg: String, watch: Boolean, wallet: String) {
        val d = data
        val list = ArrayList<SeenApp>()
        for (a in d.apps) {
            if (a.pkg == pkg) list.add(SeenApp(a.pkg, a.label, wallet, watch)) else list.add(a)
        }
        data = AppData(d.cycleStart, d.balances, d.txs, d.pending, list)
    }

    private fun dropPending(d: AppData, id: String): List<Pending> {
        val list = ArrayList<Pending>()
        for (p in d.pending) if (p.id != id && p.pairedWith != id) list.add(p)
        return list
    }

    fun pendingToChi(id: String, cat: String) {
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val tx = Tx(newId(), todayStr(), "chi", p.amount, cat, p.wallet)
        data = AppData(d.cycleStart, bal(d, p.wallet, -p.amount), d.txs + tx, dropPending(d, id), d.apps)
    }

    fun pendingToThu(id: String, srcId: String) {
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val cat = srcOf(srcId)?.cat ?: srcId
        val tx = Tx(newId(), todayStr(), "thu", p.amount, cat, p.wallet)
        data = AppData(d.cycleStart, bal(d, p.wallet, p.amount), d.txs + tx, dropPending(d, id), d.apps)
    }

    /** Tiền từ ví Grab chảy về ví này: chuyển ví, không tính thu chi. */
    fun pendingFromGrab(id: String) {
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val m = HashMap(d.balances)
        m["grab"] = (m["grab"] ?: 0L) - p.amount
        m[p.wallet] = (m[p.wallet] ?: 0L) + p.amount
        data = AppData(d.cycleStart, m, d.txs, dropPending(d, id), d.apps)
    }

    /** Gộp một cặp thông báo thành một lần chuyển ví. */
    fun mergePair(id: String) {
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val other = p.pairWallet ?: return
        val m = HashMap(d.balances)
        if (p.incoming) {
            m[other] = (m[other] ?: 0L) - p.amount
            m[p.wallet] = (m[p.wallet] ?: 0L) + p.amount
        } else {
            m[p.wallet] = (m[p.wallet] ?: 0L) - p.amount
            m[other] = (m[other] ?: 0L) + p.amount
        }
        val keep = ArrayList<Pending>()
        for (q in d.pending) if (q.id != p.id && q.id != p.pairedWith) keep.add(q)
        data = AppData(d.cycleStart, m, d.txs, keep, d.apps)
    }

    /** Tách cặp ra, để người dùng xử lý từng cái. */
    fun unpair(id: String) {
        val d = data
        val list = ArrayList<Pending>()
        for (p in d.pending) {
            if (p.id == id || p.pairedWith == id) {
                list.add(Pending(p.id, p.time, p.pkg, p.appLabel, p.wallet, p.amount, p.incoming, p.text))
            } else list.add(p)
        }
        data = AppData(d.cycleStart, d.balances, d.txs, list, d.apps)
    }

    fun dismissPending(id: String) {
        val d = data
        val list = ArrayList<Pending>()
        for (p in d.pending) if (p.id != id) list.add(p)
        data = AppData(d.cycleStart, d.balances, d.txs, list, d.apps)
    }

    fun setBalance(wallet: String, value: Long) {
        val d = data
        val m = HashMap(d.balances)
        m[wallet] = value
        data = AppData(d.cycleStart, m, d.txs, d.pending, d.apps)
    }

    // ---------- Thống kê ----------

    fun cycle(): Cycle = cycleOf(data.cycleStart)

    fun totals(): Triple<Long, Long, Long> {
        val c = cycle()
        var thu = 0L
        var chi = 0L
        for (t in data.txs) {
            if (!c.contains(t.date)) continue
            if (t.type == "thu") thu += t.amount else chi += t.amount
        }
        return Triple(thu, chi, thu - chi)
    }

    fun byCategory(): List<Pair<String, Long>> {
        val c = cycle()
        val m = LinkedHashMap<String, Long>()
        for (t in data.txs) {
            if (t.type != "chi" || !c.contains(t.date)) continue
            m[t.cat] = (m[t.cat] ?: 0L) + t.amount
        }
        return m.entries.map { Pair(it.key, it.value) }.sortedByDescending { it.second }
    }

    fun bySource(): List<Pair<String, Long>> {
        val c = cycle()
        val m = LinkedHashMap<String, Long>()
        for (t in data.txs) {
            if (t.type != "thu" || !c.contains(t.date)) continue
            m[t.cat] = (m[t.cat] ?: 0L) + t.amount
        }
        return m.entries.map { Pair(it.key, it.value) }.sortedByDescending { it.second }
    }

    fun totalBalance(): Long {
        var s = 0L
        for (w in WALLETS) s += data.balances[w.id] ?: 0L
        return s
    }

    fun csv(): String {
        val sb = StringBuilder("Ngày;Loại;Số tiền;Danh mục;Ví\n")
        val sorted = data.txs.sortedBy { it.date }
        for (t in sorted) {
            sb.append('"').append(t.date).append("\";\"")
                .append(if (t.type == "thu") "Thu" else "Chi").append("\";")
                .append(t.amount).append(";\"")
                .append(catOf(t.cat).label).append("\";\"")
                .append(walletOf(t.wallet).label).append("\"\n")
        }
        return sb.toString()
    }
}
