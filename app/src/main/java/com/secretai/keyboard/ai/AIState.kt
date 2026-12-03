package com.secretai.keyboard.ai

import java.util.UUID

/** Lifecycle of the mini AI panel. */
enum class PanelStatus { CLOSED, OPEN, LOADING, ERROR }

/**
 * One turn of conversation shown inside the panel.
 *
 * [id] is generated once per turn so asynchronous answers can be matched
 * reliably, even when the user asks the exact same question twice.
 */
data class ChatEntry(
    val question: String,
    val answer: String?,
    val isError: Boolean = false,
    val id: String = UUID.randomUUID().toString()
)

data class AIUiState(
    val status: PanelStatus = PanelStatus.CLOSED,
    val response: String? = null,
    val error: String? = null,
    val history: List<ChatEntry> = emptyList(),
    /** Whether AI is allowed for the current input field (false for password fields). */
    val allowed: Boolean = true
)

/**
 * One-tap helpers available in the floating panel. Each action turns a block of
 * text into a well-scoped Enrai request. Everything is a normal chat request —
 * no hidden provider and no extra network target.
 */
enum class QuickAction {
    SUMMARIZE,
    TRANSLATE,
    FIX_GRAMMAR;

    /**
     * Builds the user message for this action. [text] is what the user typed in
     * the panel or what currently sits in the clipboard (user-initiated only).
     */
    fun buildPrompt(text: String): String = when (this) {
        SUMMARIZE -> buildString {
            append("Ringkas teks berikut. Beri 3–5 poin utama yang padat, ")
            append("lalu satu kalimat kesimpulan. Jangan menambah fakta baru.\n\n")
            append(text)
        }
        TRANSLATE -> buildString {
            append("Terjemahkan teks berikut ke Bahasa Indonesia bila teks berbahasa asing, ")
            append("atau ke Bahasa Inggris bila teks sudah berbahasa Indonesia. ")
            append("Pertahankan nada dan istilah teknis. Tampilkan hanya hasil terjemahan.\n\n")
            append(text)
        }
        FIX_GRAMMAR -> buildString {
            append("Perbaiki ejaan, tata bahasa, dan tanda baca teks berikut tanpa mengubah makna. ")
            append("Tampilkan versi yang sudah diperbaiki saja, lalu satu baris catatan singkat ")
            append("tentang perubahan penting (bila ada).\n\n")
            append(text)
        }
    }
}
