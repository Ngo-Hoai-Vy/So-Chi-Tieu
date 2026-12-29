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
        val d = Store.data

        // Ghi nhận app, để người dùng thấy nó trong phần cài đặt và tự bật.
        var seen: SeenApp? = null
        for (a in d.apps) if (a.pkg == pkg) seen = a
        if (seen == null) {
            val label = appLabel(applicationContext, pkg)
            val fresh = SeenApp(pkg, label, guessWallet(pkg), false)
            Store.data = AppData(d.cycleStart, d.balances, d.txs, d.pending, d.apps + fresh)
            return
        }
        if (!seen.watch) return

        val parsed = parseMoney(text) ?: return
        val amount = parsed.first
        val incoming = parsed.second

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

        private val IN_WORDS = listOf("c\u1ed9ng", "ghi c\u00f3", "nh\u1eadn", "+", "ti\u1ec1n v\u00e0o", "t\u0103ng")
        private val OUT_WORDS = listOf(
            "tr\u1eeb", "ghi n\u1ee3", "thanh to\u00e1n", "chuy\u1ec3n", "gi\u1ea3m", "chi ti\u00eau", "mua"
        )

        /**
         * Trả về số tiền và chiều (true = tiền vào). Bỏ qua con số đứng sau chữ "số dư",
         * vì thông báo ngân hàng thường kèm số dư cuối và nó không phải khoản giao dịch.
         */
        fun parseMoney(text: String): Pair<Long, Boolean>? {
            val low = text.lowercase()
            var best: Long = 0
            var bestSign: String? = null
            var found = false

            for (m in AMOUNT_RE.findAll(text)) {
                val start = m.range.first
                val ctxFrom = if (start - 18 < 0) 0 else start - 18
                val before = low.substring(ctxFrom, start)
                if (before.contains("s\u1ed1 d\u01b0") || before.contains("so du") ||
                    before.contains("sd:") || before.contains("sodu") ||
                    before.contains("s\u1ed1d\u01b0")
                ) continue

                val raw = m.groupValues[2].replace(".", "").replace(",", "")
                val v = raw.toLongOrNull() ?: continue
                if (v < 1000L) continue

                val sign = m.groupValues[1]
                if (!found) {
                    found = true; best = v; bestSign = if (sign.isEmpty()) null else sign
                } else if (bestSign == null && sign.isNotEmpty()) {
                    best = v; bestSign = sign
                }
                if (bestSign != null) break
            }

            if (!found) return null

            val incoming: Boolean = when {
                bestSign == "+" -> true
                bestSign == "-" || bestSign == "\u2212" -> false
                else -> {
                    var score = 0
                    for (w in IN_WORDS) if (low.contains(w)) score += 1
                    for (w in OUT_WORDS) if (low.contains(w)) score -= 1
                    score > 0
                }
            }
            return Pair(best, incoming)
        }
    }
}
