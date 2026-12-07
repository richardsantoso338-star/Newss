package id.hpdealfinder.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import id.hpdealfinder.data.MallHuntConstants
import id.hpdealfinder.data.local.PromoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AiChatbotRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class ApkChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val modelUsed: String? = null,
    val isStreaming: Boolean = false
)

sealed interface ChatbotUiState {
    data object Idle : ChatbotUiState
    data object Loading : ChatbotUiState
    data object Streaming : ChatbotUiState
    data class Error(val message: String, val lastUserPrompt: String? = null) : ChatbotUiState
}

/**
 * Genuine Firebase AI Logic chatbot strictly scoped to summarizing and answering
 * questions about the live items currently loaded inside the MallHunt AI APK.
 */
class AiChatbotRepository {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(systemPrompt)
            }
        )
    }

    suspend fun streamApkSummaryReply(
        userPrompt: String,
        history: List<ApkChatMessage>,
        allFeedItems: List<PromoItem>,
        savedItems: List<PromoItem>,
        onChunk: (accumulatedText: String, modelName: String) -> Unit
    ): Pair<String, String> {
        val systemPrompt = buildApkScopedSystemInstruction(allFeedItems, savedItems)
        val sdkHistory: List<Content> = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        return runWithFallback(systemPrompt) { model, activeModelName ->
            val chat = model.startChat(history = sdkHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val part = chunk.text
                if (!part.isNullOrEmpty()) {
                    sb.append(part)
                    onChunk(sb.toString(), activeModelName)
                }
            }
            val finalText = sb.toString().trim()
            if (finalText.isEmpty()) {
                throw IllegalStateException("Respons model AI kosong. Silakan coba kirim ulang.")
            }
            finalText to activeModelName
        }
    }

    private suspend fun <T> runWithFallback(
        systemPrompt: String,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        val primary = buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primary, PRIMARY_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient Firebase AI error on $PRIMARY_MODEL", e)
                throw e
            }
            Log.w(TAG, "Transient Firebase AI error on $PRIMARY_MODEL; failing over to $FALLBACK_MODEL", e)
        }

        val fallback = buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallback, FALLBACK_MODEL)
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildApkScopedSystemInstruction(
        feedItems: List<PromoItem>,
        savedItems: List<PromoItem>
    ): String {
        val now = System.currentTimeMillis()
        val nowWib = MallHuntConstants.formatClockWib(now)

        val aiItems = feedItems.filter { it.cachedSection == "AI" }
        val mallItems = feedItems.filter { it.cachedSection == "MALL" }
        val promoItems = feedItems.filter { it.cachedSection == "PROMO" }
        val gratisItems = feedItems.filter { it.cachedSection == "GRATISAN" }
        val sosialItems = feedItems.filter { it.cachedSection == "SOSIAL" }

        val contextSlice = (
            aiItems.take(10) +
                promoItems.take(10) +
                mallItems.take(10) +
                gratisItems.take(10) +
                sosialItems.take(10) +
                savedItems.take(6)
            ).distinctBy { it.id }.take(45)

        val serializedItems = if (contextSlice.isEmpty()) {
            "(Belum ada data hasil di APK. Sarankan pengguna menekan Sync untuk mengambil postingan media sosial & AI terbaru.)"
        } else {
            buildString {
                contextSlice.forEachIndexed { idx, item ->
                    val waktu = MallHuntConstants.formatExactAppearanceWib(item.eventTimestampMillis, now)
                    val srcUrl = item.sourceLinks.firstOrNull()?.url.orEmpty()
                    appendLine(
                        "${idx + 1}. [${item.cachedSection} | ${item.kategori.label}] ${item.authorHandle} · $waktu"
                    )
                    appendLine("   Judul: ${item.namaEvent}")
                    appendLine("   Inti/Benefit: ${item.freeItem}")
                    appendLine("   Ringkasan: ${item.ringkasan.take(220)}")
                    appendLine("   Lokasi/Platform: ${item.namaMall} (${item.kotaLokasi}) · Like ${item.likeCount}, Balasan ${item.replyCount}, Stok: ${item.statusStok.label}")
                    if (srcUrl.isNotBlank()) {
                        appendLine("   Tautan: $srcUrl")
                    }
                }
            }
        }

        return """
            Kamu adalah Asisten Chatbot resmi di dalam APK MallHunt AI.
            ATURAN WAJIB:
            1. Tugas utamamu adalah MERINGKAS dan MENJAWAB PERTANYAAN HANYA tentang data hasil yang sedang ada di APK ini saja.
            2. Gunakan Bahasa Indonesia yang ringkas, jelas, terstruktur (poin/bullet rapi), dan sebutkan @author, waktu muncul WIB, lokasi/platform, serta manfaat/topik inti saat meringkas.
            3. JANGAN mengarang promo, event, berita AI, atau tautan di luar DATA HASIL APK di bawah ini. Jika tidak ada dalam data APK, katakan jujur bahwa item tersebut belum ada di hasil APK saat ini dan sarankan menekan tombol Sync atau cari kata kunci di kolom pencarian APK.
            4. Waktu saat ini: $nowWib WIB.
            5. Statistik APK saat ini: Total Feed=${feedItems.size} item (AI Terkini=${aiItems.size}, Mall=${mallItems.size}, Promo=${promoItems.size}, Gratisan=${gratisItems.size}, Media Sosial Umum=${sosialItems.size}, Tersimpan=${savedItems.size}).

            DATA HASIL APK SAAT INI:
            $serializedItems
        """.trimIndent()
    }
}
