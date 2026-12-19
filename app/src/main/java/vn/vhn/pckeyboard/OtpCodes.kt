package vn.vhn.pckeyboard

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.text.Normalizer

/**
 * The one-time code most recently seen in a notification, waiting to be typed.
 *
 * Held in memory only and only briefly: a code is useless minutes later, and anything
 * that outlives that is just a secret lying around. Taking or dismissing it clears it.
 */
object OtpCodes {
    class Code(val value: String, val source: String, val at: Long)

    private const val LIFETIME_MS = 3 * 60 * 1000L
    private val main = Handler(Looper.getMainLooper())
    private var pending: Code? = null

    /** Codes already offered, so a messaging app re-posting the same conversation
     *  doesn't bring back one that was used or dismissed. */
    private val seen = LinkedHashMap<String, Long>()

    /** Called on the main thread whenever [current] may have changed. */
    var onChanged: (() -> Unit)? = null

    val current: Code?
        get() = pending?.takeIf { SystemClock.elapsedRealtime() - it.at < LIFETIME_MS }

    /** Milliseconds until [current] expires, or null if there is none. */
    val remaining: Long?
        get() = current?.let { LIFETIME_MS - (SystemClock.elapsedRealtime() - it.at) }

    fun offer(value: String, source: String) = main.post {
        val now = SystemClock.elapsedRealtime()
        seen.entries.removeAll { now - it.value > 2 * LIFETIME_MS }
        if (value in seen) return@post
        seen[value] = now
        pending = Code(value, source, now)
        onChanged?.invoke()
    }

    fun clear() {
        if (pending == null) return
        pending = null
        onChanged?.invoke()
    }

    // --- extraction ------------------------------------------------------------------

    // Matched against lower-cased text with the diacritics stripped, so Vietnamese
    // "mã xác thực" and unaccented bank SMS ("Ma OTP") read the same.
    private val KEYWORDS = listOf(
        "otp", "code", "passcode", "pin", "verification", "verify", "one-time",
        "one time", "2fa", "security", "authenticat", "login", "log in", "sign-in",
        "sign in", "confirm", "ma xac thuc", "ma xac nhan", "ma dang nhap", "xac thuc",
        "xac minh", "xac nhan", "mat khau",
    )

    // A run of 4-8 digits, or two groups of three ("123 456", "123-456"), standing on
    // its own: not part of a word, a decimal or thousands-separated amount, a phone
    // number's later groups, a URL or a time. A letter prefix like Google's "G-" is fine.
    private val CANDIDATE = Regex(
        "(?<![\\w.,/:+#$€£¥])(?<!\\d-)(\\d{3}[ -]\\d{3}|\\d{4,8})" +
            "(?![\\w/:]|[.,]\\d|-\\d|\\s?(?:vnd|usd|%))"
    )

    /** Furthest a code may sit from the word that says it is one. */
    private const val MAX_DISTANCE = 120

    fun extract(raw: String): String? {
        val text = Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd')
        val keywords = KEYWORDS.flatMap { k ->
            Regex(Regex.escape(k)).findAll(text).map { it.range.first }.toList()
        }
        if (keywords.isEmpty()) return null
        return CANDIDATE.findAll(text)
            .map { m ->
                val at = m.range.first
                val dist = keywords.minOf { Math.abs(it - at) }
                Triple(m.groupValues[1].filter(Char::isDigit), dist, m)
            }
            .filter { it.second <= MAX_DISTANCE }
            // Nearest the keyword wins; between equals, six digits is the usual length.
            .minWithOrNull(compareBy({ it.second }, { Math.abs(it.first.length - 6) }))
            ?.first
    }
}
