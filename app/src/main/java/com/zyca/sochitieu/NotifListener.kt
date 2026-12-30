package com.zyca.sochitieu

import android.app.Notification
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat

/**
 * Đọc thông báo của các app ngân hàng và ví điện tử mà người dùng đã bật theo dõi,
 * bóc ra số tiền, rồi đẩy vào hộp chờ. App không tự ghi sổ: mọi khoản đều chờ duyệt.
 */
class NotifListener : NotificationListenerService() {

    private val main = Handler(Looper.getMainLooper())

    override fun onListenerConnected() {
        super.onListenerConnected()
        Store.init(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn ?: return
        if (n.packageName == packageName) return

        val notif = n.notification ?: return
        if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notif.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        val text = (title + " " + body).trim()
        if (text.isEmpty()) return

        main.post { handle(n.packageName, text, n.postTime) }
    }

    private fun handle(pkg: String, text: String, time: Long) {
        Store.init(applicationContext)

        // Không có số tiền thì bỏ hẳn: app nhắn tin và game không lọt vào danh sách.
        val parsed = parseMoney(text) ?: return
        val amount = parsed.first
        val incoming = parsed.second

        val d = Store.data
        var seen: SeenApp? = null
        for (a in d.apps) if (a.pkg == pkg) seen = a

        if (seen == null || !seen.watch) {
            // Chưa theo dõi: ghi nhận app, đếm, và giữ lại thông báo này phòng khi
            // người dùng bật app lên ngay sau đó.
            val label = seen?.label ?: appLabel(applicationContext, pkg)
            val wallet = seen?.wallet ?: guessWallet(pkg)
            val count = (seen?.seen ?: 0) + 1
            val fresh = SeenApp(pkg, label, wallet, false, count, text, amount, time, incoming)
            val list = ArrayList<SeenApp>()
            var found = false
            for (a in d.apps) {
                if (a.pkg == pkg) { list.add(fresh); found = true } else list.add(a)
            }
            if (!found) list.add(fresh)
            Store.data = AppData(d.cycleStart, d.balances, d.txs, d.pending, list)
            return
        }

        // Đang theo dõi: cộng bộ đếm rồi xử lý bình thường.
        val bumped = ArrayList<SeenApp>()
        for (a in d.apps) {
            if (a.pkg == pkg) bumped.add(SeenApp(a.pkg, a.label, a.wallet, true, a.seen + 1))
            else bumped.add(a)
        }
        Store.data = AppData(d.cycleStart, d.balances, d.txs, d.pending, bumped)

        val now = Store.data

        // Bỏ qua thông báo trùng: cùng app, cùng số tiền, trong vòng một phút.
        for (p in now.pending) {
            if (p.pkg == pkg && p.amount == amount && Math.abs(p.time - time) < 60_000L) return
        }

        val id = time.toString() + "-" + (Math.random() * 100000).toInt().toString()
        var fresh = Pending(id, time, pkg, seen.label, seen.wallet, amount, incoming, text)

        // Khớp cặp: cùng số tiền, ngược chiều, khác ví, trong vòng năm phút.
        var partner: Pending? = null
        for (p in now.pending) {
            if (p.pairedWith != null) continue
            if (p.amount != amount) continue
            if (p.incoming == incoming) continue
            if (p.wallet == seen.wallet) continue
            if (Math.abs(p.time - time) > 5 * 60_000L) continue
            partner = p
        }

        val list = ArrayList<Pending>()
        if (partner != null) {
            fresh = Pending(id, time, pkg, seen.label, seen.wallet, amount, incoming, text,
                partner.id, partner.wallet)
            for (p in now.pending) {
                if (p.id == partner.id) {
                    list.add(Pending(p.id, p.time, p.pkg, p.appLabel, p.wallet, p.amount,
                        p.incoming, p.text, id, seen.wallet))
                } else list.add(p)
            }
        } else {
            list.addAll(now.pending)
        }
        list.add(fresh)

        Store.data = AppData(now.cycleStart, now.balances, now.txs, list, now.apps)
    }

    companion object {

        fun isEnabled(ctx: Context): Boolean = try {
            NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        } catch (e: Exception) {
            false
        }

        fun appLabel(ctx: Context, pkg: String): String = try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }

        fun guessWallet(pkg: String): String {
            val p = pkg.lowercase()
            if (p.contains("momo")) return "momo"
            if (p.contains("zalopay")) return "momo"
            return "nh"
        }

        private val AMOUNT_RE = Regex(
            "([+\\-\u2212])?\\s*(\\d{1,3}(?:[.,]\\d{3})+|\\d{4,})\\s*(?:vn\u0111|vnd|\u0111|d)?",
            RegexOption.IGNORE_CASE
        )

        // Thông báo ngân hàng Việt Nam hay viết không dấu, nên mọi từ khoá đều để không dấu
        // và văn bản được bỏ dấu trước khi so.
        private val BAL = listOf("so du", "sd:", "sodu", "sd ", "available", "balance")
        private val ACC = listOf("tk", "stk", "tai khoan", "so tk", "the ", "acc", "card", "*")
        private val HINT = listOf("so tien", "gd:", "gd ", "giao dich", "phat sinh", "bien dong", "amount")
        private val IN_W = listOf("cong", "ghi co", "nhan", "tien vao", "vao", "tang",
            "credit", "nap", "hoan tien")
        private val OUT_W = listOf("tru", "ghi no", "thanh toan", "chuyen", "giam", "chi tieu",
            "mua", "debit", "rut", "tien ra")

        /**
         * Bỏ dấu tiếng Việt và hạ chữ thường, làm từng ký tự một để độ dài không đổi —
         * nhờ vậy vị trí tìm được trong chuỗi gốc vẫn tra đúng trên chuỗi đã bỏ dấu.
         */
        fun plain(s: String): String {
            val sb = StringBuilder(s.length)
            for (raw in s) {
                val ch = raw.lowercaseChar()
                if (ch == '\u0111') { sb.append('d'); continue }
                val d = java.text.Normalizer.normalize(ch.toString(), java.text.Normalizer.Form.NFD)
                sb.append(if (d.isNotEmpty()) d[0] else ch)
            }
            return sb.toString()
        }

        private fun hasAny(s: String, words: List<String>): Boolean {
            for (w in words) if (s.contains(w)) return true
            return false
        }

        /** Dấu cộng trừ ưu tiên nhất, rồi tới từ khoá nằm sát số tiền, cuối cùng mới xét cả câu. */
        private fun direction(low: String, start: Int, end: Int): Boolean {
            val a = if (start - 30 < 0) 0 else start - 30
            val b = if (end + 12 > low.length) low.length else end + 12
            val near = low.substring(a, start) + " " + low.substring(end, b)
            val hitIn = hasAny(near, IN_W)
            val hitOut = hasAny(near, OUT_W)
            if (hitIn != hitOut) return hitIn
            var score = 0
            for (w in IN_W) if (low.contains(w)) score += 1
            for (w in OUT_W) if (low.contains(w)) score -= 1
            return score > 0
        }

        /**
         * Trả về số tiền và chiều (true = tiền vào), hoặc null nếu thông báo không có tiền.
         *
         * Bỏ qua con số đứng sau "số dư" (số dư cuối kỳ, không phải khoản giao dịch) và sau
         * "tài khoản" hay "thẻ" (số tài khoản). Dãy số dài mà không có dấu phân cách nghìn
         * cũng bị loại, vì đó là số tài khoản chứ không ai viết tiền kiểu đó.
         */
        fun parseMoney(text: String): Pair<Long, Boolean>? {
            val low = plain(text)
            var bestScore = -1
            var bestV = 0L
            var bestSign = ""
            var bestStart = 0
            var bestEnd = 0

            for (m in AMOUNT_RE.findAll(text)) {
                val g = m.groups[2] ?: continue
                val start = g.range.first
                val end = g.range.last + 1
                val raw = g.value
                // Dấu hiệu "TK" phải nằm sát số thì mới coi là số tài khoản: MB viết
                // "TK 03xxx721|GD: -41,000VND", chữ TK cách số tiền tới mười mấy ký tự.
                val before = low.substring(if (start - 18 < 0) 0 else start - 18, start)
                val nearAcc = low.substring(if (start - 10 < 0) 0 else start - 10, start)
                val nearBal = low.substring(if (start - 12 < 0) 0 else start - 12, start)

                if (hasAny(nearBal, BAL)) continue
                if (hasAny(nearAcc, ACC)) continue

                val grouped = raw.contains('.') || raw.contains(',')
                if (!grouped && raw.length >= 9) continue

                val v = raw.replace(".", "").replace(",", "").toLongOrNull() ?: continue
                if (v < 1000L) continue

                val sign = m.groupValues[1]
                var score = 0
                if (hasAny(before, HINT)) score += 4
                if (sign.isNotEmpty()) score += 3
                if (grouped) score += 1

                if (score > bestScore) {
                    bestScore = score; bestV = v; bestSign = sign
                    bestStart = start; bestEnd = end
                }
            }

            if (bestScore < 0) return null
            if (bestSign == "+") return Pair(bestV, true)
            if (bestSign == "-" || bestSign == "\u2212") return Pair(bestV, false)
            return Pair(bestV, direction(low, bestStart, bestEnd))
        }
    }
}
