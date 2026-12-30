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

    // ---------- Hoàn tác ----------
    // Chụp lại nguyên trạng sổ trước mỗi thao tác. Dữ liệu nhỏ nên chụp cả cũng rẻ,
    // mà đổi lại hoàn tác được mọi thao tác chứ không phải viết riêng cho từng cái.
    private var undoSnap: String? = null

    val canUndo: Boolean
        get() = undoSnap != null

    private fun snap() {
        undoSnap = try { state.value.toJson().toString() } catch (e: Exception) { null }
    }

    fun undo(): Boolean {
        val s = undoSnap ?: return false
        return try {
            undoSnap = null
            data = AppData.fromJson(JSONObject(s))
            true
        } catch (e: Exception) {
            false
        }
    }

    fun addChi(amount: Long, cat: String, wallet: String) {
        snap()
        val d = data
        val tx = Tx(newId(), todayStr(), "chi", amount, cat, wallet)
        data = AppData(d.cycleStart, bal(d, wallet, -amount), d.txs + tx, d.pending, d.apps)
    }

    /** Xoá một khoản đã ghi và trả số dư ví về như cũ. */
    fun deleteTx(id: String) {
        snap()
        val d = data
        var t: Tx? = null
        for (x in d.txs) if (x.id == id) t = x
        val tx = t ?: return
        val m = HashMap(d.balances)
        when (tx.type) {
            "chi" -> m[tx.wallet] = (m[tx.wallet] ?: 0L) + tx.amount
            "thu" -> m[tx.wallet] = (m[tx.wallet] ?: 0L) - tx.amount
            "chuyen" -> {
                m[tx.wallet] = (m[tx.wallet] ?: 0L) - tx.amount
                m[tx.from] = (m[tx.from] ?: 0L) + tx.amount
            }
        }
        val keep = ArrayList<Tx>()
        for (x in d.txs) if (x.id != id) keep.add(x)
        data = AppData(d.cycleStart, m, keep, d.pending, d.apps)
    }

    /** Xoá sạch: giữ lại kiểu chu kỳ và danh sách app theo dõi, bỏ hết phần còn lại. */
    fun wipe() {
        snap()
        val d = data
        val zero = HashMap<String, Long>()
        for (w in WALLETS) zero[w.id] = 0L
        data = AppData(d.cycleStart, zero, emptyList(), emptyList(), d.apps)
    }

    fun addThu(amount: Long, srcId: String) {
        snap()
        val d = data
        val src = srcOf(srcId)
        val wallet = src?.wallet ?: "cash"
        val cat = src?.cat ?: "khacthu"
        val tx = Tx(newId(), todayStr(), "thu", amount, cat, wallet)
        data = AppData(d.cycleStart, bal(d, wallet, amount), d.txs + tx, d.pending, d.apps)
    }

    fun move(amount: Long, from: String, to: String) {
        snap()
        val d = data
        val m = HashMap(d.balances)
        m[from] = (m[from] ?: 0L) - amount
        m[to] = (m[to] ?: 0L) + amount
        val tx = Tx(newId(), todayStr(), "chuyen", amount, "chuyen", to, from)
        data = AppData(d.cycleStart, m, d.txs + tx, d.pending, d.apps)
    }

    fun setCycleStart(day: Int) {
        val d = data
        data = AppData(day, d.balances, d.txs, d.pending, d.apps)
    }

    /**
     * Bật hoặc tắt theo dõi một app. Khi bật lên mà app đó vừa có một thông báo chứa
     * số tiền trong vòng một ngày, khoản ấy được đưa luôn vào hộp chờ — nếu không thì
     * giao dịch đầu tiên của mỗi app sẽ luôn bị mất, vì lúc nó tới app chưa được bật.
     */
    fun setWatch(pkg: String, watch: Boolean, wallet: String) {
        val d = data
        var target: SeenApp? = null
        val list = ArrayList<SeenApp>()
        for (a in d.apps) {
            if (a.pkg == pkg) {
                target = a
                list.add(SeenApp(a.pkg, a.label, wallet, watch, a.seen))
            } else list.add(a)
        }
        val t = target
        var pend = d.pending
        if (watch && t != null && t.lastAmount > 0L &&
            System.currentTimeMillis() - t.lastTime < 24L * 60L * 60L * 1000L
        ) {
            var dup = false
            for (p in pend) if (p.pkg == pkg && p.amount == t.lastAmount) dup = true
            if (!dup) {
                val id = t.lastTime.toString() + "-back"
                pend = pend + Pending(id, t.lastTime, pkg, t.label, wallet,
                    t.lastAmount, t.lastIn, t.lastText)
            }
        }
        data = AppData(d.cycleStart, d.balances, d.txs, pend, list)
    }

    private fun dropPending(d: AppData, id: String): List<Pending> {
        val list = ArrayList<Pending>()
        for (p in d.pending) if (p.id != id && p.pairedWith != id) list.add(p)
        return list
    }

    fun pendingToChi(id: String, cat: String) {
        snap()
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val tx = Tx(newId(), todayStr(), "chi", p.amount, cat, p.wallet)
        data = AppData(d.cycleStart, bal(d, p.wallet, -p.amount), d.txs + tx, dropPending(d, id), d.apps)
    }

    fun pendingToThu(id: String, srcId: String) {
        snap()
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
        snap()
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val m = HashMap(d.balances)
        m["grab"] = (m["grab"] ?: 0L) - p.amount
        m[p.wallet] = (m[p.wallet] ?: 0L) + p.amount
        val tx = Tx(newId(), todayStr(), "chuyen", p.amount, "chuyen", p.wallet, "grab")
        data = AppData(d.cycleStart, m, d.txs + tx, dropPending(d, id), d.apps)
    }

    /** Gộp một cặp thông báo thành một lần chuyển ví. */
    fun mergePair(id: String) {
        snap()
        val d = data
        var target: Pending? = null
        for (p in d.pending) if (p.id == id) target = p
        val p = target ?: return
        val other = p.pairWallet ?: return
        val m = HashMap(d.balances)
        val fromW: String
        val toW: String
        if (p.incoming) { fromW = other; toW = p.wallet } else { fromW = p.wallet; toW = other }
        m[fromW] = (m[fromW] ?: 0L) - p.amount
        m[toW] = (m[toW] ?: 0L) + p.amount
        val keep = ArrayList<Pending>()
        for (q in d.pending) if (q.id != p.id && q.id != p.pairedWith) keep.add(q)
        val tx = Tx(newId(), todayStr(), "chuyen", p.amount, "chuyen", toW, fromW)
        data = AppData(d.cycleStart, m, d.txs + tx, keep, d.apps)
    }

    /** Tách cặp ra, để người dùng xử lý từng cái. */
    fun unpair(id: String) {
        snap()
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
        snap()
        val d = data
        val list = ArrayList<Pending>()
        for (p in d.pending) if (p.id != id) list.add(p)
        data = AppData(d.cycleStart, d.balances, d.txs, list, d.apps)
    }

    fun setBalance(wallet: String, value: Long) {
        snap()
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

    /** Mười hai khoản mới nhất, mới nhất lên đầu. */
    fun recent(): List<Tx> {
        val n = data.txs.size
        val from = if (n > 12) n - 12 else 0
        return data.txs.subList(from, n).reversed()
    }

    fun csv(): String {
        val sb = StringBuilder("Ngày;Loại;Số tiền;Danh mục;Ví\n")
        val sorted = data.txs.sortedBy { it.date }
        for (t in sorted) {
            val loai = when (t.type) {
                "thu" -> "Thu"
                "chuyen" -> "Chuyển ví"
                else -> "Chi"
            }
            val muc = if (t.type == "chuyen")
                walletOf(t.from).label + " → " + walletOf(t.wallet).label
            else catOf(t.cat).label
            sb.append('"').append(t.date).append("\";\"")
                .append(loai).append("\";")
                .append(t.amount).append(";\"")
                .append(muc).append("\";\"")
                .append(walletOf(t.wallet).label).append("\"\n")
        }
        return sb.toString()
    }
}
