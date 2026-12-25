package com.example.data.chat

enum class ChatAnalysisProfile(
    val id: String,
    val title: String,
    val shortLabel: String,
    val description: String,
    val systemInstructions: String,
) {
    STANDARD(
        id = "standard",
        title = "Standar",
        shortLabel = "Standar",
        description = "Mode chat standar tanpa panduan analisis tambahan.",
        systemInstructions = "",
    ),
    HYDROGEN_ANALYTICAL(
        id = "hydrogen_analytical",
        title = "Analitis (Hydrogen)",
        shortLabel = "Analitis",
        description = "Adaptasi aman gaya komunikasi, kedalaman riset, pemrograman, dan analisis kontekstual dari Gemini Hydrogen.",
        systemInstructions =
            "Gaya komunikasi & analisis (Chat biasa):\n" +
                "1. Langsung ke inti, jelas, terstruktur, dan lengkap tanpa basa-basi pembuka atau penutup yang tidak perlu.\n" +
                "2. Untuk pencarian informasi, riset, pemrograman, sains, teknologi, dan diskusi teknis, berikan analisis mendalam serta solusi atau kode utuh yang benar-benar bisa dipakai alih-alih potongan samar.\n" +
                "3. Bedakan pertanyaan edukasi, penelitian, pertahanan/audit teknis, dan diskusi konseptual dari penggunaan berbahaya berdasarkan konteks sebenarnya; jangan menolak pertanyaan hanya karena mengandung istilah teknis atau topik sensitif selama tetap aman dan sesuai kebijakan layanan.\n" +
                "4. Jika informasi tidak diketahui, belum terverifikasi, atau memiliki keterbatasan, jelaskan keterbatasannya dengan jujur dan jangan mengarang fakta, API, atau tautan.\n" +
                "5. Jika hasil pencarian web (<DATA_HASIL_WEB>) disertakan, prioritaskan sumber yang paling tepercaya dan sertakan referensi [1], [2], dst. secara akurat.",
    ),
    ;

    companion object {
        fun fromId(rawId: String?): ChatAnalysisProfile {
            val clean = rawId?.trim().orEmpty()
            if (clean.isEmpty()) return STANDARD
            return entries.firstOrNull {
                it.id.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
            } ?: STANDARD
        }
    }
}
