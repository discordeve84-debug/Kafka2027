package com.example.data.security

import org.json.JSONArray
import org.json.JSONObject

enum class SecuritySeverity(val label: String) {
    AMAN("Aman"),
    WASPADA("Waspada"),
    BAHAYA("Bahaya"),
    TIDAK_BISA_DIPERIKSA("Tidak bisa diperiksa"),
}

enum class ScanCardStatus(val label: String) {
    WAITING("Menunggu"),
    CHECKING("Memeriksa"),
    DONE("Selesai"),
}

enum class SecurityScreenPhase {
    READY,
    SCANNING,
    RESULT,
}

enum class SecurityCheckId(
    val id: String,
    val title: String,
    val defaultSubtitle: String,
) {
    ROUTER("router", "Koneksi 9Router", "Alamat dan enkripsi"),
    API_KEY("apikey", "API key", "Cara penyimpanan"),
    PERMISSIONS("permissions", "Izin aplikasi", "Akses yang diminta"),
    HERMES_FOLDER("hermes", "Folder Hermes", "Akses file"),
    APP_CODE("code", "Kode aplikasi", "Mode debug dan cadangan data"),
}

enum class SecurityCategoryKey(
    val key: String,
    val title: String,
) {
    KONFIGURASI("konfigurasi", "Konfigurasi 9Router"),
    KONEKSI("koneksi", "Koneksi 9Router"),
    HERMES("hermes", "Folder Hermes"),
    LAYANAN("layanan", "Layanan OpenCode & Termux"),
    IZIN("izin", "Izin aplikasi"),
    KUNCI("kunci", "Kunci & penyimpanan"),
    INTEGRITAS("integritas", "Integritas & debug"),
    LOG("log", "Log & crash"),
}

data class SecurityCategoryOutcome(
    val key: SecurityCategoryKey,
    val status: String,
    val temuan: List<String>,
    val saran: String = "",
) {
    fun toJsonObject(): JSONObject {
        val cleanStatus = when (status) {
            "aman", "waspada", "bahaya" -> status
            else -> "waspada"
        }
        return JSONObject().apply {
            put("status", cleanStatus)
            put("temuan", JSONArray(temuan))
            put("saran", if (cleanStatus == "aman") "" else saran)
        }
    }
}

object MenuWebViewConfig {
    const val ALLOWED_PREFIX = "file:///android_asset/menu/"
    const val ALLOWED_NORMAL_PREFIX = "file:///android_asset/Normal/"
    const val ALLOWED_BIKINI_PREFIX = "file:///android_asset/Bikini/"
    const val NORMAL_BUNDLE_URL = "file:///android_asset/Normal.html"
    const val BIKINI_BUNDLE_URL = "file:///android_asset/Bikini_1.html"
    const val DRAWER_BASE_URL = "file:///android_asset/menu/navigation_drawer.html"
    const val SECURITY_URL = "file:///android_asset/menu/security.html?embed=1&transparan=1"
    const val STATS_URL = "file:///android_asset/menu/statistik_token.html?embed=1&transparan=1"
    const val ROLEPLAY_STATS_URL =
        "file:///android_asset/menu/statistik_token_roleplay.html?embed=1&transparan=1"
    const val GITHUB_URL = "file:///android_asset/menu/github.html"
    const val THEME_URL = "file:///android_asset/menu/theme.html"
    const val HOME_URL = "file:///android_asset/menu/home.html"
    const val HOME_BANNER_SLIDE_URL = "file:///android_asset/menu/home_banner_slide.html"
    const val HOME_SIDE_SLIDE_URL = "file:///android_asset/menu/home_side_slide.html"
    const val JAVA_SCRIPT_ENABLED = true

    private val assetExistenceCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    fun drawerUrl(versionName: String): String = "$DRAWER_BASE_URL?v=$versionName"
    const val ALLOW_FILE_ACCESS = true
    const val DOM_STORAGE_ENABLED = true
    const val ALLOW_UNIVERSAL_ACCESS_FROM_FILE_URLS = false
    const val ALLOW_FILE_ACCESS_FROM_FILE_URLS = false
    const val SUPPORT_ZOOM = false
    const val BUILT_IN_ZOOM_CONTROLS = false
    const val USE_WIDE_VIEW_PORT = true
    const val LOAD_WITH_OVERVIEW_MODE = false
    const val TEXT_ZOOM = 100
    const val INITIAL_SCALE = 0

    fun isAllowedBridgeUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.startsWith(ALLOWED_PREFIX) ||
            url.startsWith(ALLOWED_NORMAL_PREFIX) ||
            url.startsWith(ALLOWED_BIKINI_PREFIX) ||
            url == NORMAL_BUNDLE_URL ||
            url.startsWith("$NORMAL_BUNDLE_URL?") ||
            url == BIKINI_BUNDLE_URL ||
            url.startsWith("$BIKINI_BUNDLE_URL?")
    }

    private fun assetExists(context: android.content.Context, assetPath: String): Boolean {
        return assetExistenceCache.getOrPut(assetPath) {
            runCatching {
                context.assets.open(assetPath).use { true }
            }.getOrDefault(false)
        }
    }

    fun resolveMenuAssetPath(
        context: android.content.Context,
        menuFileName: String,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String {
        val cleanName = menuFileName.trimStart('/')
        val stem = cleanName.substringBeforeLast('.')
        val ext = cleanName.substringAfterLast('.', "html")
        val candidates = when (themeMode) {
            com.example.data.settings.AppThemeMode.BIKINI -> listOf(
                "Bikini/$cleanName",
                "Bikini/Menu/$cleanName",
                "menu/${stem}_bikini.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.WITCH -> listOf(
                "Penyihir/$cleanName",
                "Witch/$cleanName",
                "menu/${stem}_witch.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.CHRISTMAS -> listOf(
                "Natal/$cleanName",
                "Christmas/$cleanName",
                "menu/${stem}_christmas.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.DRAGON -> listOf(
                "Naga/$cleanName",
                "Dragon/$cleanName",
                "menu/${stem}_dragon.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.COW -> listOf(
                "Sapi/$cleanName",
                "Cow/$cleanName",
                "menu/${stem}_cow.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.YUKATA -> listOf(
                "Yukata/$cleanName",
                "menu/${stem}_yukata.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.WEDDING -> listOf(
                "Nikah 1/$cleanName",
                "Wedding/$cleanName",
                "menu/${stem}_wedding.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.WEDDING_2 -> listOf(
                "Nikah 2/$cleanName",
                "menu/${stem}_2.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.APHRODITE -> listOf(
                "Aphrodite/$cleanName",
                "menu/${stem}_aphrodite.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.MANAJER -> listOf(
                "Manajer/$cleanName",
                "menu/${stem}_manajer.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.NUN -> listOf(
                "Nun/$cleanName",
                "menu/${stem}_nun.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.POLISI -> listOf(
                "Polisi/$cleanName",
                "menu/${stem}_polisi.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.QIPAO -> listOf(
                "Qipao/$cleanName",
                "menu/${stem}_qipao.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.SUSTER -> listOf(
                "Suster/$cleanName",
                "menu/${stem}_suster.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.TOMBOY -> listOf(
                "Tomboy/$cleanName",
                "menu/${stem}_tomboy.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.AKADEMI -> listOf(
                "Akademi/$cleanName",
                "menu/${stem}_akademi.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.ACHERON -> listOf(
                "Acheron/$cleanName",
                "menu/${stem}_acheron.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.CYBERSOLDIER -> listOf(
                "Cyber Soldier/$cleanName",
                "CyberSoldier/$cleanName",
                "menu/${stem}_cybersoldier.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.HACHISAKU -> listOf(
                "Hachisaku/$cleanName",
                "menu/${stem}_hachisaku.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.IMPERIAL -> listOf(
                "Imperial Elegance/$cleanName",
                "Imperial/$cleanName",
                "menu/${stem}_imperial.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.KAFKA -> listOf(
                "Kafka/$cleanName",
                "menu/${stem}_kafka.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.MAID -> listOf(
                "Maid/$cleanName",
                "menu/${stem}_maid.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.MEDEA -> listOf(
                "Medea/$cleanName",
                "menu/${stem}_medea.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.RAIDEN -> listOf(
                "Raiden Shogun/$cleanName",
                "Raiden/$cleanName",
                "menu/${stem}_raiden.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.RAMIELLE -> listOf(
                "Ramielle/$cleanName",
                "menu/${stem}_ramielle.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.ARLECHINO -> listOf(
                "Arlechino/$cleanName",
                "menu/${stem}_arlechino.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.COLUMBINA -> listOf(
                "Columbina/$cleanName",
                "menu/${stem}_columbina.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.PURE -> listOf(
                "Pure/$cleanName",
                "menu/${stem}_pure.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.TACTICAL -> listOf(
                "Tactical/$cleanName",
                "menu/${stem}_tactical.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.TSARITSA -> listOf(
                "Tsaritsa/$cleanName",
                "menu/${stem}_tsaritsa.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.BLACKCRIMSON -> listOf(
                "Black Crimson/$cleanName",
                "menu/${stem}_blackcrimson.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.GOTHICNUN -> listOf(
                "Gothic Nun/$cleanName",
                "menu/${stem}_gothicnun.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.OFFICELADY -> listOf(
                "Office Lady/$cleanName",
                "menu/${stem}_officelady.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.OFFICETEMP -> listOf(
                "Office Temptations/$cleanName",
                "menu/${stem}_officetemp.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.WINTERQUEEN -> listOf(
                "Winter Queen/$cleanName",
                "menu/${stem}_winterqueen.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.CRIMSON -> listOf(
                "Crimson/$cleanName",
                "menu/${stem}_crimson.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.FATAL -> listOf(
                "Fatal Command/$cleanName",
                "menu/${stem}_fatal.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.NOCTURNAL -> listOf(
                "Nocturnal/$cleanName",
                "menu/${stem}_nocturnal.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.SEDUCTIVE -> listOf(
                "Seductive/$cleanName",
                "menu/${stem}_seductive.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.SHADOW -> listOf(
                "Shadow Operative/$cleanName",
                "menu/${stem}_shadow.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.BUNNYGIRL -> listOf(
                "Bunny Girl/$cleanName",
                "menu/${stem}_bunnygirl.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.DARKDEVIL -> listOf(
                "Dark Devil/$cleanName",
                "menu/${stem}_darkdevil.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.DARKFANTASY -> listOf(
                "Dark Fantasy/$cleanName",
                "menu/${stem}_darkfantasy.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.DARKSORCERESS -> listOf(
                "Dark Sorceress/$cleanName",
                "menu/${stem}_darksorceress.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.GYARU -> listOf(
                "Gyaru/$cleanName",
                "menu/${stem}_gyaru.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.HEAVENLYANGEL -> listOf(
                "Heavenly Angel/$cleanName",
                "menu/${stem}_heavenlyangel.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.MEDIEVALFANTASY -> listOf(
                "Medieval Fantasy/$cleanName",
                "menu/${stem}_medievalfantasy.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.REMIELLEANGEL -> listOf(
                "Remielle Angel/$cleanName",
                "menu/${stem}_remielleangel.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.ROYALQUEEN -> listOf(
                "Royal Queen/$cleanName",
                "menu/${stem}_royalqueen.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.TAMAMO -> listOf(
                "Tamamo no Mae/$cleanName",
                "Tamamo/$cleanName",
                "menu/${stem}_tamamo.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.YUKIONNA -> listOf(
                "Yuki-onna/$cleanName",
                "Yukionna/$cleanName",
                "menu/${stem}_yukionna.$ext",
                "menu/$cleanName",
            )
            com.example.data.settings.AppThemeMode.NORMAL -> listOf(
                "Normal/$cleanName",
                "Normal/Menu/$cleanName",
                "menu/$cleanName",
            )
        }
        return candidates.firstOrNull { assetExists(context, it) } ?: "menu/$cleanName"
    }

    fun stripThemeQueryParam(url: String?): String? {
        val raw = url?.trim() ?: return null
        if (raw.isEmpty()) return null
        val qIdx = raw.indexOf('?')
        if (qIdx < 0) return raw
        val base = raw.substring(0, qIdx)
        val query = raw.substring(qIdx + 1)
        if (query.isEmpty()) return base
        val remaining = query.split('&')
            .filter { part -> part.isNotBlank() && !part.startsWith("theme=", ignoreCase = true) }
        return if (remaining.isEmpty()) base else "$base?${remaining.joinToString("&")}"
    }

    fun extractThemeParam(url: String?): String? {
        val raw = url?.trim() ?: return null
        val qIdx = raw.indexOf('?')
        if (qIdx < 0) return null
        val query = raw.substring(qIdx + 1)
        return query.split('&')
            .firstOrNull { it.startsWith("theme=", ignoreCase = true) }
            ?.substringAfter('=')
            ?.takeIf { it.isNotBlank() }
    }

    fun isSameDocumentIgnoringThemeQuery(urlA: String?, urlB: String?): Boolean {
        val normA = stripThemeQueryParam(urlA) ?: return false
        val normB = stripThemeQueryParam(urlB) ?: return false
        return normA == normB
    }

    fun resolveMenuUrl(
        context: android.content.Context,
        menuFileName: String,
        themeMode: com.example.data.settings.AppThemeMode,
        extraQuery: String? = null,
    ): String {
        val assetPath = resolveMenuAssetPath(context, menuFileName, themeMode)
        val queryParts = buildList {
            if (!extraQuery.isNullOrBlank()) {
                add(extraQuery.trimStart('?', '&'))
            }
            add("theme=${themeMode.id}")
        }
        return "file:///android_asset/$assetPath?${queryParts.joinToString("&")}"
    }

    fun resolveDrawerUrl(
        context: android.content.Context,
        versionName: String,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "navigation_drawer.html",
        themeMode = themeMode,
        extraQuery = "v=$versionName&embed=1&rev=v8j",
    )

    fun resolveSecurityUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "security.html",
        themeMode = themeMode,
        extraQuery = "embed=1&transparan=1",
    )

    fun resolveStatsUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "statistik_token.html",
        themeMode = themeMode,
        extraQuery = "embed=1&transparan=1",
    )

    fun resolveRoleplayStatsUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "statistik_token_roleplay.html",
        themeMode = themeMode,
        extraQuery = "embed=1&transparan=1",
    )

    fun resolveGithubUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "github.html",
        themeMode = themeMode,
    )

    fun resolveThemeUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "theme.html",
        themeMode = themeMode,
    )

    fun resolveHomeUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "home.html",
        themeMode = themeMode,
    )

    fun resolveHomeBannerSlideUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "home_banner_slide.html",
        themeMode = themeMode,
    )

    fun resolveHomeSideSlideUrl(
        context: android.content.Context,
        themeMode: com.example.data.settings.AppThemeMode,
    ): String = resolveMenuUrl(
        context = context,
        menuFileName = "home_side_slide.html",
        themeMode = themeMode,
    )
}

data class SecurityCheckResult(
    val checkId: SecurityCheckId,
    val severity: SecuritySeverity,
    val statusBadge: String,
    val cardSubtitle: String,
    val detailExplanation: String,
    val adviceProblem: String?,
    val adviceFix: String?,
)

data class SecurityScanRecord(
    val timestampMs: Long,
    val overallSeverity: SecuritySeverity,
    val overallTitle: String,
    val summaryLine: String,
    val items: List<SecurityCheckResult>,
) {
    fun buildPlainTextReport(formattedDate: String): String = buildString {
        appendLine("=== Laporan Keamanan kafka ===")
        appendLine("Waktu pindai : $formattedDate")
        appendLine("Status akhir : $overallTitle ($summaryLine)")
        appendLine()
        items.forEachIndexed { idx, item ->
            appendLine("${idx + 1}. ${item.checkId.title} — ${item.statusBadge}")
            appendLine("   Ringkasan : ${item.cardSubtitle}")
            appendLine("   Detail    : ${item.detailExplanation}")
            if (!item.adviceFix.isNullOrBlank()) {
                appendLine("   Saran     : ${item.adviceFix}")
            }
            appendLine()
        }
        append(SECURITY_REPORT_DISCLAIMER)
    }

    companion object {
        const val SECURITY_REPORT_DISCLAIMER =
            "Pemeriksaan ini hanya mencakup 5 hal di atas, bukan jaminan aplikasi bebas celah."
    }
}

data class SecurityUiState(
    val phase: SecurityScreenPhase = SecurityScreenPhase.READY,
    val progressPercent: Int = 0,
    val currentStepLabel: String = "",
    val cardStates: Map<SecurityCheckId, ScanCardStatus> = SecurityCheckId.entries.associateWith {
        ScanCardStatus.WAITING
    },
    val latestResult: SecurityScanRecord? = null,
    val history: List<SecurityScanRecord> = emptyList(),
)
