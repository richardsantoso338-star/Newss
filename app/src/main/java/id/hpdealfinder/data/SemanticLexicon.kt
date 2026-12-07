package id.hpdealfinder.data

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class KategoriPromo(val label: String, val code: String) {
    FREEBIES("Freebies", "FREEBIES"),
    PROMO("Promo", "PROMO"),
    EVENT("Event", "EVENT"),
    GIVEAWAY("Giveaway", "GIVEAWAY"),
    AI("AI Terkini", "AI"),
    SOSIAL("Media Sosial", "SOSIAL");

    companion object {
        fun fromCode(code: String?): KategoriPromo =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.label.equals(code, ignoreCase = true) }
                ?: SOSIAL
    }
}

enum class EffortLevel(val label: String, val shortLabel: String, val code: String) {
    GRATIS_MURNI("Gratis Murni (Rp 0)", "Gratis Murni", "GRATIS_MURNI"),
    MODAL_REVIEW("Modal Review / Follow", "Modal Review", "MODAL_REVIEW"),
    SYARAT_BELANJA("Syarat Belanja / B1G1", "Syarat Belanja", "SYARAT_BELANJA");

    companion object {
        fun fromCode(code: String?): EffortLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MODAL_REVIEW
    }
}

enum class StockStatus(val label: String, val code: String) {
    TERSEDIA("TERSEDIA", "TERSEDIA"),
    HABIS("STOK HABIS", "HABIS"),
    BELUM_TERVERIFIKASI("BELUM TERVERIFIKASI", "BELUM_TERVERIFIKASI");

    companion object {
        fun fromCode(code: String?): StockStatus {
            val norm = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
            return when {
                norm == "TERSEDIA" -> TERSEDIA
                norm == "HABIS" || norm == "STOK HABIS" || norm == "STOK_HABIS" -> HABIS
                else -> BELUM_TERVERIFIKASI
            }
        }
    }
}

enum class PromoValidityStatus(val label: String, val code: String) {
    AKTIF("Promo Aktif", "AKTIF"),
    KEDALUWARSA("Kedaluwarsa", "KEDALUWARSA"),
    PERLU_VERIFIKASI("Perlu Verifikasi", "PERLU_VERIFIKASI");

    companion object {
        fun fromCode(code: String?): PromoValidityStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PERLU_VERIFIKASI
    }
}

enum class SortMode(val label: String, val shortLabel: String) {
    NEWEST("No.1 Paling Baru", "No.1 Terbaru"),
    MOST_ENGAGED("No.1 Like & Komen Terbanyak", "Like & Komen"),
    POPULAR_AND_NEWEST("Campuran (Baru + Populer)", "Campuran");

    companion object {
        fun fromName(raw: String?): SortMode {
            if (raw.isNullOrBlank()) return NEWEST
            if (raw.equals("MOST_LIKED", ignoreCase = true)) return MOST_ENGAGED
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEWEST
        }
    }
}

@Serializable
data class SourceLink(
    val title: String,
    val url: String
)

object MallHuntConstants {
    const val MILLIS_PER_SECOND = 1_000L
    const val MILLIS_PER_MINUTE = 60_000L
    const val MILLIS_PER_HOUR = 3_600_000L
    const val MILLIS_PER_DAY = 86_400_000L
    const val FEED_MAX_AGE_MILLIS = 7L * MILLIS_PER_DAY
    const val SAVED_TTL_MILLIS = 14L * MILLIS_PER_DAY

    val WIB_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Jakarta")

    val CITY_FILTERS = listOf(
        "Semua Kota",
        "Jakarta",
        "Tangerang & BSD",
        "Bekasi",
        "Depok",
        "Bogor",
        "Bandung",
        "Surabaya",
        "Medan",
        "Semarang",
        "Yogyakarta",
        "Bali",
        "Makassar"
    )

    val FREE_SLANG_SYNONYMS = listOf(
        "free", "freebie", "freebies", "gratis", "gratisan", "hibah", "dihibahkan",
        "bagi-bagi", "bagi bagi", "cuma-cuma", "cuma cuma", "tanpa bayar", "rp 0", "rp0",
        "0 rupiah", "sampel gratis", "sample gratis", "free sample", "tester", "voucher gratis",
        "tiket gratis", "kelebihan tiket", "no min spend", "tanpa minimum belanja",
        "b1g1", "buy 1 get 1", "beli 1 gratis 1", "tebus murah", "giveaway", "traktir"
    )

    private val AI_WORD_REGEX = Regex("\\b(ai|a\\.i\\.|llm|agi|gpt|gpt-4|gpt-5|gpt4|gpt5|sora|veo)\\b")

    val AI_BRAND_AND_TECH_TERMS = listOf(
        "artificial intelligence", "kecerdasan buatan", "gemini", "chatgpt", "openai",
        "claude", "anthropic", "deepseek", "grok", "perplexity", "midjourney",
        "copilot", "generative ai", "machine learning", "agent ai", "ai agent",
        "agen ai", "qwen", "mistral", "llama", "huggingface", "notebooklm",
        "cursor ai", "ai studio", "model ai", "fitur ai", "tools ai", "bot ai",
        "chatbot", "prompt", "stable diffusion", "runway", "elevenlabs"
    )

    fun isAiTopicText(text: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return AI_WORD_REGEX.containsMatchIn(lower) ||
            AI_BRAND_AND_TECH_TERMS.any { lower.contains(it) }
    }

    private val semanticGroups = listOf(
        FREE_SLANG_SYNONYMS,
        listOf(
            "review", "gmap", "gmaps", "google maps", "ulasan", "follow", "repost", "ig story"
        ),
        listOf(
            "promo", "promosi", "diskon", "discount", "potongan", "cashback",
            "b1g1", "buy 1 get 1", "beli 1 gratis 1", "voucher", "kupon", "tebus murah", "flash sale"
        ),
        listOf(
            "event", "bazaar", "bazar", "pameran", "pop-up", "pop up", "popup",
            "grand opening", "soft opening", "opening", "festival", "meet and greet", "mall"
        ),
        listOf(
            "giveaway", "undian", "raffle", "lucky draw", "lucky dip", "spin wheel", "hadiah"
        ),
        listOf("ai", "gemini", "chatgpt", "openai", "claude", "deepseek", "grok", "llm", "chatbot")
    )

    fun expandLocalQuery(rawQuery: String): List<String> {
        val q = rawQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        val expanded = linkedSetOf(q)
        semanticGroups.forEach { group ->
            if (group.any { term -> q.contains(term) || term.contains(q) }) {
                expanded.addAll(group)
            }
        }
        return expanded.toList()
    }

    fun formatClockWib(timestampMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).apply {
            timeZone = WIB_TIME_ZONE
        }
        return fmt.format(Date(timestampMillis))
    }

    fun formatExactAppearanceWib(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val dateClock = SimpleDateFormat("dd MMM · HH:mm:ss", Locale("id", "ID")).apply {
            timeZone = WIB_TIME_ZONE
        }.format(Date(timestampMillis))
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val rel = when {
            diff < MILLIS_PER_MINUTE -> "${(diff / MILLIS_PER_SECOND).coerceAtLeast(1L)} dtk lalu"
            diff < MILLIS_PER_HOUR -> "${(diff / MILLIS_PER_MINUTE).coerceAtLeast(1L)} mnt lalu"
            diff < MILLIS_PER_DAY -> "${(diff / MILLIS_PER_HOUR).coerceAtLeast(1L)} jam lalu"
            else -> "${(diff / MILLIS_PER_DAY).coerceAtLeast(1L)} hr lalu"
        }
        return "Muncul $dateClock WIB ($rel)"
    }

    fun formatRelativeTimeWib(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val timeFmt = SimpleDateFormat("HH:mm", Locale("id", "ID")).apply {
            timeZone = WIB_TIME_ZONE
        }
        val secTimeFmt = SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).apply {
            timeZone = WIB_TIME_ZONE
        }
        val dateTimeFmt = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID")).apply {
            timeZone = WIB_TIME_ZONE
        }
        val clock = timeFmt.format(Date(timestampMillis))
        return when {
            diff < MILLIS_PER_MINUTE -> {
                val secs = (diff / MILLIS_PER_SECOND).coerceAtLeast(1L)
                val secClock = secTimeFmt.format(Date(timestampMillis))
                if (secs <= 5L) "Baru saja · $secClock WIB" else "$secs detik lalu · $secClock WIB"
            }
            diff < MILLIS_PER_HOUR -> {
                val mins = (diff / MILLIS_PER_MINUTE).coerceAtLeast(1L)
                "$mins menit lalu · $clock WIB"
            }
            diff < MILLIS_PER_DAY -> {
                val hrs = (diff / MILLIS_PER_HOUR).coerceAtLeast(1L)
                "$hrs jam lalu · $clock WIB"
            }
            else -> {
                val days = (diff / MILLIS_PER_DAY).coerceAtLeast(1L)
                "$days hari lalu · ${dateTimeFmt.format(Date(timestampMillis))}"
            }
        }
    }

    fun currentWibDateIso(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        fmt.timeZone = WIB_TIME_ZONE
        return fmt.format(Date(nowMillis))
    }

    fun wibDateIsoOffsetDays(daysOffset: Int, nowMillis: Long = System.currentTimeMillis()): String {
        return currentWibDateIso(nowMillis + daysOffset * MILLIS_PER_DAY)
    }

    fun parseIsoDateToWibStartMillis(isoDate: String?): Long? {
        if (isoDate.isNullOrBlank()) return null
        return try {
            val clean = isoDate.trim().take(10)
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.timeZone = WIB_TIME_ZONE
            fmt.isLenient = false
            fmt.parse(clean)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun remainingFeedDays(eventTimestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        val expiresAt = eventTimestampMillis + FEED_MAX_AGE_MILLIS
        val diff = (expiresAt - nowMillis).coerceAtLeast(0L)
        return ((diff + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt().coerceIn(0, 7)
    }

    fun remainingSavedDays(expiresAtMillis: Long?, nowMillis: Long = System.currentTimeMillis()): Int {
        if (expiresAtMillis == null) return 14
        val diff = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
        return ((diff + MILLIS_PER_DAY - 1) / MILLIS_PER_DAY).toInt().coerceIn(0, 14)
    }
}
