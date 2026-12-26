package com.example.data.settings

import android.content.Context
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.chat.ChatAnalysisProfile
import com.example.data.home.ZodiacSign
import com.example.data.network.NineRouterApiClient
import com.example.data.personality.PersonalityTrait
import com.example.data.personality.SpeechStyle
import com.example.data.roleplay.RoleplayWritingProfile
import com.example.data.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_saya_settings")

enum class HomeImageMode {
    DEFAULT,
    CHIBI,
    SHEET,
    CUSTOM,
}

enum class ApiKeyStorageAudit {
    EMPTY,
    ENCRYPTED_V1,
    PLAINTEXT,
}

enum class LocationMode(val id: String, val label: String) {
    OFF("off", "Mati"),
    APPROXIMATE("approximate", "Perkiraan"),
    PRECISE("precise", "Akurat"),
    ;

    companion object {
        fun fromId(raw: String?): LocationMode =
            entries.firstOrNull { it.id == raw } ?: OFF
    }
}

enum class AppThemeMode(val id: String, val label: String) {
    NORMAL("normal", "Normal"),
    BIKINI("bikini", "Bikini"),
    WITCH("witch", "Penyihir"),
    CHRISTMAS("christmas", "Natal"),
    DRAGON("dragon", "Naga"),
    COW("cow", "Sapi"),
    YUKATA("yukata", "Yukata"),
    WEDDING("wedding", "Nikah 1"),
    WEDDING_2("2", "Nikah 2"),
    APHRODITE("aphrodite", "Aphrodite"),
    MANAJER("manajer", "Manajer"),
    NUN("nun", "Nun"),
    POLISI("polisi", "Polisi"),
    QIPAO("qipao", "Qipao"),
    SUSTER("suster", "Suster"),
    TOMBOY("tomboy", "Tomboy"),
    AKADEMI("akademi", "Akademi"),
    ACHERON("acheron", "Acheron"),
    CYBERSOLDIER("cybersoldier", "Cyber Soldier"),
    HACHISAKU("hachisaku", "Hachisaku"),
    IMPERIAL("imperial", "Imperial Elegance"),
    KAFKA("kafka", "Kafka"),
    MAID("maid", "Maid"),
    MEDEA("medea", "Medea"),
    RAIDEN("raiden", "Raiden Shogun"),
    RAMIELLE("ramielle", "Ramielle"),
    ARLECHINO("arlechino", "Arlechino"),
    COLUMBINA("columbina", "Columbina"),
    PURE("pure", "Pure"),
    TACTICAL("tactical", "Tactical"),
    TSARITSA("tsaritsa", "Tsaritsa"),
    BLACKCRIMSON("blackcrimson", "Black Crimson"),
    GOTHICNUN("gothicnun", "Gothic Nun"),
    OFFICELADY("officelady", "Office Lady"),
    OFFICETEMP("officetemp", "Office Temptations"),
    WINTERQUEEN("winterqueen", "Winter Queen"),
    CRIMSON("crimson", "Crimson"),
    FATAL("fatal", "Fatal Command"),
    NOCTURNAL("nocturnal", "Nocturnal"),
    SEDUCTIVE("seductive", "Seductive"),
    SHADOW("shadow", "Shadow Operative"),
    BUNNYGIRL("bunnygirl", "Bunny Girl"),
    DARKDEVIL("darkdevil", "Dark Devil"),
    DARKFANTASY("darkfantasy", "Dark Fantasy"),
    DARKSORCERESS("darksorceress", "Dark Sorceress"),
    GYARU("gyaru", "Gyaru"),
    HEAVENLYANGEL("heavenlyangel", "Heavenly Angel"),
    MEDIEVALFANTASY("medievalfantasy", "Medieval Fantasy"),
    REMIELLEANGEL("remielleangel", "Remielle Angel"),
    ROYALQUEEN("royalqueen", "Royal Queen"),
    TAMAMO("tamamo", "Tamamo no Mae"),
    YUKIONNA("yukionna", "Yuki-onna"),
    ;

    companion object {
        fun fromId(raw: String?): AppThemeMode = when (raw?.trim()?.lowercase()) {
            "bikini" -> BIKINI
            "witch", "penyihir" -> WITCH
            "christmas", "natal" -> CHRISTMAS
            "dragon", "naga" -> DRAGON
            "cow", "sapi" -> COW
            "yukata" -> YUKATA
            "wedding", "nikah", "nikah 1", "nikah1" -> WEDDING
            "2", "nikah 2", "nikah2", "wedding2", "wedding_2" -> WEDDING_2
            "aphrodite" -> APHRODITE
            "manajer" -> MANAJER
            "nun" -> NUN
            "polisi" -> POLISI
            "qipao" -> QIPAO
            "suster" -> SUSTER
            "tomboy" -> TOMBOY
            "akademi" -> AKADEMI
            "acheron" -> ACHERON
            "cybersoldier", "cyber soldier", "cyber_soldier" -> CYBERSOLDIER
            "hachisaku" -> HACHISAKU
            "imperial", "imperial elegance", "imperial_elegance" -> IMPERIAL
            "kafka" -> KAFKA
            "maid" -> MAID
            "medea" -> MEDEA
            "raiden", "raiden shogun", "raiden_shogun" -> RAIDEN
            "ramielle" -> RAMIELLE
            "arlechino" -> ARLECHINO
            "columbina" -> COLUMBINA
            "pure" -> PURE
            "tactical" -> TACTICAL
            "tsaritsa" -> TSARITSA
            "blackcrimson", "black crimson", "black_crimson" -> BLACKCRIMSON
            "gothicnun", "gothic nun", "gothic_nun" -> GOTHICNUN
            "officelady", "office lady", "office_lady" -> OFFICELADY
            "officetemp", "office temptations", "office_temptations", "officetemptations" -> OFFICETEMP
            "winterqueen", "winter queen", "winter_queen" -> WINTERQUEEN
            "crimson" -> CRIMSON
            "fatal", "fatal command", "fatal_command" -> FATAL
            "nocturnal", "nocturnal obsession", "nocturnal obssesion", "nocturnal_obsession" -> NOCTURNAL
            "seductive" -> SEDUCTIVE
            "shadow", "shadow operative", "shadow_operative" -> SHADOW
            "bunnygirl", "bunny girl", "bunny_girl" -> BUNNYGIRL
            "darkdevil", "dark devil", "dark_devil" -> DARKDEVIL
            "darkfantasy", "dark fantasy", "dark_fantasy" -> DARKFANTASY
            "darksorceress", "dark sorceress", "dark_sorceress" -> DARKSORCERESS
            "gyaru" -> GYARU
            "heavenlyangel", "heavenly angel", "heavenly_angel" -> HEAVENLYANGEL
            "medievalfantasy", "medieval fantasy", "medieval_fantasy" -> MEDIEVALFANTASY
            "remielleangel", "remielle angel", "remielle_angel" -> REMIELLEANGEL
            "royalqueen", "royal queen", "royal_queen" -> ROYALQUEEN
            "tamamo", "tamamo no mae", "tamamo_no_mae" -> TAMAMO
            "yukionna", "yuki-onna", "yuki onna", "yuki_onna" -> YUKIONNA
            else -> NORMAL
        }
    }
}

enum class LastUsedMenu(
    val id: String,
    val displayName: String,
    @DrawableRes val iconRes: Int,
) {
    CHAT("chat", "Chat", R.drawable.tombol_chat),
    PERSONALITY("personality", "Persona", R.drawable.tombol_personality),
    ROLEPLAY("roleplay", "Roleplay", R.drawable.tombol_personality),
    STATS("stats", "Statistik token", R.drawable.tombol_statistik),
    ROLEPLAY_STATS("roleplay_stats", "Statistik token roleplay", R.drawable.tombol_statistik),
    SECURITY("security", "Security", R.drawable.tombol_security),
    THEME("theme", "Theme", R.drawable.tombol_pengaturan),
    HERMES("hermes", "File Hermes", R.drawable.tombol_folder),
    DASHBOARD("dashboard", "Dashboard 9Router", R.drawable.tombol_dashboard),
    OPENCODE("opencode", "OpenCode Web", R.drawable.tombol_kode),
    SETTINGS("settings", "Pengaturan", R.drawable.tombol_pengaturan),
    ;

    companion object {
        val DEFAULT_RECENT_MENUS: List<LastUsedMenu> = listOf(CHAT, PERSONALITY, SECURITY)

        fun fromId(raw: String?): LastUsedMenu =
            entries.firstOrNull { it.id == raw } ?: CHAT

        fun fromIdOrNull(raw: String?): LastUsedMenu? =
            entries.firstOrNull { it.id == raw }

        fun decodeRecentMenus(rawList: String?, legacySingleId: String? = null): List<LastUsedMenu> {
            val parsed = rawList
                ?.split(",")
                ?.mapNotNull { token -> fromIdOrNull(token.trim()) }
                .orEmpty()
                .distinct()

            if (parsed.isNotEmpty()) {
                return (parsed + DEFAULT_RECENT_MENUS).distinct().take(3)
            }

            val legacy = fromIdOrNull(legacySingleId?.trim())
            return if (legacy != null) {
                updateRecentMenus(DEFAULT_RECENT_MENUS, legacy)
            } else {
                DEFAULT_RECENT_MENUS
            }
        }

        fun encodeRecentMenus(menus: List<LastUsedMenu>): String =
            menus.distinct().take(3).joinToString(",") { it.id }

        fun updateRecentMenus(
            current: List<LastUsedMenu>,
            opened: LastUsedMenu,
        ): List<LastUsedMenu> {
            return (listOf(opened) + current.filter { it != opened } + DEFAULT_RECENT_MENUS)
                .distinct()
                .take(3)
        }
    }
}

data class CountdownItemConfig(
    val name: String,
    val year: Int = 2027,
    val month: Int,
    val day: Int,
    val hour: Int,
    val minute: Int,
    val repeatYearly: Boolean = true,
    val isCustomEdited: Boolean = false,
)

data class AppSettings(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val apiKey: String = "",
    val modelName: String = DEFAULT_MODEL_NAME,
    val hermesTreeUri: String? = null,
    val hermesRootDocumentId: String? = null,
    val hermesFolderLabel: String = "",
    val homeImageMode: HomeImageMode = HomeImageMode.DEFAULT,
    val customHomeImagePath: String? = null,
    val kafkaExpressionId: String = "calm",
    val activeSessionId: Long = -1L,
    val dailyTokenLimit: Long = DEFAULT_DAILY_TOKEN_LIMIT,
    val roleplayDailyTokenLimit: Long = DEFAULT_DAILY_TOKEN_LIMIT,
    val autoStopOnClose: Boolean = false,
    val personalityTrait: PersonalityTrait = PersonalityTrait.NORMAL,
    val personalitySpeechStyle: SpeechStyle = SpeechStyle.MANUSIA,
    val activeAgentDocumentId: String? = null,
    val activeAgentName: String = "",
    val countdown1: CountdownItemConfig = DEFAULT_COUNTDOWN_1,
    val countdown2: CountdownItemConfig = DEFAULT_COUNTDOWN_2,
    val locationMode: LocationMode = LocationMode.OFF,
    val recentMenus: List<LastUsedMenu> = LastUsedMenu.DEFAULT_RECENT_MENUS,
    val lastUsedMenu: LastUsedMenu = recentMenus.firstOrNull() ?: LastUsedMenu.CHAT,
    val roleplayProfileEnabled: Boolean = false,
    val roleplayWritingProfile: RoleplayWritingProfile = RoleplayWritingProfile.HYDROGEN_NARRATIVE,
    val chatAnalysisProfile: ChatAnalysisProfile = ChatAnalysisProfile.HYDROGEN_ANALYTICAL,
    val selectedZodiacId: String? = null,
    val themeMode: AppThemeMode = AppThemeMode.NORMAL,
) {
    fun effectiveRoleplayProfile(): RoleplayWritingProfile =
        if (roleplayProfileEnabled) roleplayWritingProfile else RoleplayWritingProfile.STANDARD
    companion object {
        const val DEFAULT_SERVER_URL = "http://127.0.0.1:20128/v1"
        const val DEFAULT_MODEL_NAME = "gemini/gemini-4-hydrogen"
        const val OPENCODE_URL = "http://127.0.0.1:4096"
        const val DEFAULT_DAILY_TOKEN_LIMIT = 100_000L

        val DEFAULT_COUNTDOWN_1 = CountdownItemConfig(
            name = "Ulang tahun",
            year = 2027,
            month = 7,
            day = 9,
            hour = 0,
            minute = 0,
            repeatYearly = true,
            isCustomEdited = false,
        )

        val DEFAULT_COUNTDOWN_2 = CountdownItemConfig(
            name = "Tahun baru",
            year = 2027,
            month = 1,
            day = 1,
            hour = 0,
            minute = 0,
            repeatYearly = true,
            isCustomEdited = false,
        )
    }
}

class SettingsRepository(
    private val context: Context,
    private val cryptoManager: CryptoManager = CryptoManager(),
) {
    fun readThemeModeSync(): AppThemeMode? {
        val raw = ThemeStorage.readStoredRaw(context) ?: return null
        return AppThemeMode.fromId(raw)
    }

    fun writeThemeModeSync(mode: AppThemeMode) {
        ThemeStorage.setThemeCommit(context, mode.id)
    }

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val HERMES_TREE_URI = stringPreferencesKey("hermes_tree_uri")
        val HERMES_ROOT_DOC_ID = stringPreferencesKey("hermes_root_doc_id")
        val HERMES_FOLDER_LABEL = stringPreferencesKey("hermes_folder_label")
        val HOME_IMAGE_MODE = stringPreferencesKey("home_image_mode")
        val CUSTOM_HOME_IMAGE_PATH = stringPreferencesKey("custom_home_image_path")
        val KAFKA_EXPRESSION_ID = stringPreferencesKey("kafka_expression_id")
        val ACTIVE_SESSION_ID = longPreferencesKey("active_session_id")
        val DAILY_TOKEN_LIMIT = longPreferencesKey("daily_token_limit")
        val ROLEPLAY_DAILY_TOKEN_LIMIT = longPreferencesKey("roleplay_daily_token_limit")
        val AUTO_STOP_ON_CLOSE = booleanPreferencesKey("auto_stop_on_close")
        val PERSONALITY_TRAIT = stringPreferencesKey("personality_trait")
        val PERSONALITY_SPEECH_STYLE = stringPreferencesKey("personality_speech_style")
        val ACTIVE_AGENT_DOC_ID = stringPreferencesKey("active_agent_doc_id")
        val ACTIVE_AGENT_NAME = stringPreferencesKey("active_agent_name")
        val COUNTDOWN1_NAME = stringPreferencesKey("countdown1_name")
        val COUNTDOWN1_YEAR = intPreferencesKey("countdown1_year")
        val COUNTDOWN1_MONTH = intPreferencesKey("countdown1_month")
        val COUNTDOWN1_DAY = intPreferencesKey("countdown1_day")
        val COUNTDOWN1_HOUR = intPreferencesKey("countdown1_hour")
        val COUNTDOWN1_MINUTE = intPreferencesKey("countdown1_minute")
        val COUNTDOWN1_REPEAT_YEARLY = booleanPreferencesKey("countdown1_repeat_yearly")
        val COUNTDOWN1_EDITED = booleanPreferencesKey("countdown1_edited")
        val COUNTDOWN2_NAME = stringPreferencesKey("countdown2_name")
        val COUNTDOWN2_YEAR = intPreferencesKey("countdown2_year")
        val COUNTDOWN2_MONTH = intPreferencesKey("countdown2_month")
        val COUNTDOWN2_DAY = intPreferencesKey("countdown2_day")
        val COUNTDOWN2_HOUR = intPreferencesKey("countdown2_hour")
        val COUNTDOWN2_MINUTE = intPreferencesKey("countdown2_minute")
        val COUNTDOWN2_REPEAT_YEARLY = booleanPreferencesKey("countdown2_repeat_yearly")
        val COUNTDOWN2_EDITED = booleanPreferencesKey("countdown2_edited")
        val COUNTDOWN_V19_MIGRATED = booleanPreferencesKey("countdown_v19_migrated")
        val COUNTDOWN_V20_MIGRATED = booleanPreferencesKey("countdown_v20_migrated")
        val COUNTDOWN_V21_MIGRATED = booleanPreferencesKey("countdown_v21_migrated")
        val LOCATION_MODE = stringPreferencesKey("location_mode")
        val LAST_USED_MENU = stringPreferencesKey("last_used_menu")
        val RECENT_MENUS = stringPreferencesKey("recent_menus")
        val ROLEPLAY_PROFILE_ENABLED = booleanPreferencesKey("roleplay_profile_enabled")
        val ROLEPLAY_WRITING_PROFILE = stringPreferencesKey("roleplay_writing_profile")
        val CHAT_ANALYSIS_PROFILE = stringPreferencesKey("chat_analysis_profile")
        val SELECTED_ZODIAC_ID = stringPreferencesKey("selected_zodiac_id")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val encryptedKey = prefs[Keys.ENCRYPTED_API_KEY].orEmpty()
        val decryptedKey = if (encryptedKey.isNotEmpty()) cryptoManager.decrypt(encryptedKey) else ""
        val modeStr = prefs[Keys.HOME_IMAGE_MODE].orEmpty()
        val mode = HomeImageMode.entries.firstOrNull { it.name == modeStr } ?: HomeImageMode.DEFAULT
        val storedLimit = prefs[Keys.DAILY_TOKEN_LIMIT]
            ?.takeIf { it > 0L }
            ?: AppSettings.DEFAULT_DAILY_TOKEN_LIMIT
        val storedRoleplayLimit = prefs[Keys.ROLEPLAY_DAILY_TOKEN_LIMIT]
            ?.takeIf { it > 0L }
            ?: AppSettings.DEFAULT_DAILY_TOKEN_LIMIT

        val v20Migrated = prefs[Keys.COUNTDOWN_V20_MIGRATED] == true
        val c1CustomEdited = prefs[Keys.COUNTDOWN1_EDITED] ?: false
        val countdown1 = if (!v20Migrated && !c1CustomEdited) {
            AppSettings.DEFAULT_COUNTDOWN_1
        } else {
            CountdownItemConfig(
                name = prefs[Keys.COUNTDOWN1_NAME]?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_COUNTDOWN_1.name,
                year = (prefs[Keys.COUNTDOWN1_YEAR] ?: AppSettings.DEFAULT_COUNTDOWN_1.year).coerceIn(1900, 2200),
                month = (prefs[Keys.COUNTDOWN1_MONTH] ?: AppSettings.DEFAULT_COUNTDOWN_1.month).coerceIn(1, 12),
                day = (prefs[Keys.COUNTDOWN1_DAY] ?: AppSettings.DEFAULT_COUNTDOWN_1.day).coerceIn(1, 31),
                hour = (prefs[Keys.COUNTDOWN1_HOUR] ?: AppSettings.DEFAULT_COUNTDOWN_1.hour).coerceIn(0, 23),
                minute = (prefs[Keys.COUNTDOWN1_MINUTE] ?: AppSettings.DEFAULT_COUNTDOWN_1.minute).coerceIn(0, 59),
                repeatYearly = prefs[Keys.COUNTDOWN1_REPEAT_YEARLY] ?: AppSettings.DEFAULT_COUNTDOWN_1.repeatYearly,
                isCustomEdited = c1CustomEdited,
            )
        }

        val migrated = prefs[Keys.COUNTDOWN_V19_MIGRATED] == true
        val rawC2Name = prefs[Keys.COUNTDOWN2_NAME]?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_COUNTDOWN_2.name
        val rawC2Month = prefs[Keys.COUNTDOWN2_MONTH]
        val c2CustomEdited = prefs[Keys.COUNTDOWN2_EDITED] ?: false
        val needsNewYearReset = !c2CustomEdited ||
            (!migrated && shouldResetCorruptedNewYear(rawC2Name, rawC2Month))

        val countdown2 = if (needsNewYearReset) {
            AppSettings.DEFAULT_COUNTDOWN_2
        } else {
            CountdownItemConfig(
                name = rawC2Name,
                year = (prefs[Keys.COUNTDOWN2_YEAR] ?: AppSettings.DEFAULT_COUNTDOWN_2.year).coerceIn(1900, 2200),
                month = (rawC2Month ?: AppSettings.DEFAULT_COUNTDOWN_2.month).coerceIn(1, 12),
                day = (prefs[Keys.COUNTDOWN2_DAY] ?: AppSettings.DEFAULT_COUNTDOWN_2.day).coerceIn(1, 31),
                hour = (prefs[Keys.COUNTDOWN2_HOUR] ?: AppSettings.DEFAULT_COUNTDOWN_2.hour).coerceIn(0, 23),
                minute = (prefs[Keys.COUNTDOWN2_MINUTE] ?: AppSettings.DEFAULT_COUNTDOWN_2.minute).coerceIn(0, 59),
                repeatYearly = prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] ?: AppSettings.DEFAULT_COUNTDOWN_2.repeatYearly,
                isCustomEdited = c2CustomEdited,
            )
        }

        val recent = LastUsedMenu.decodeRecentMenus(
            rawList = prefs[Keys.RECENT_MENUS],
            legacySingleId = prefs[Keys.LAST_USED_MENU],
        )

        val parsedRoleplayProfile = RoleplayWritingProfile.fromId(prefs[Keys.ROLEPLAY_WRITING_PROFILE])
            .takeIf { it != RoleplayWritingProfile.STANDARD }
            ?: RoleplayWritingProfile.HYDROGEN_NARRATIVE

        val rawChatProfile = prefs[Keys.CHAT_ANALYSIS_PROFILE]
        val parsedChatProfile = if (rawChatProfile == null) {
            ChatAnalysisProfile.HYDROGEN_ANALYTICAL
        } else {
            ChatAnalysisProfile.fromId(rawChatProfile)
        }

        val rawStoredUrl = prefs[Keys.SERVER_URL]?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_SERVER_URL
        val normalizedStoredUrl = NineRouterApiClient.parseAndNormalizeEndpoint(rawStoredUrl)?.endpoint ?: rawStoredUrl

        val syncTheme = readThemeModeSync()
        val rawStoredThemeMode = prefs[Keys.APP_THEME_MODE]
        val resolvedThemeMode = when {
            syncTheme != null -> syncTheme
            rawStoredThemeMode != null -> AppThemeMode.fromId(rawStoredThemeMode).also { mode ->
                writeThemeModeSync(mode)
            }
            else -> AppThemeMode.NORMAL
        }

        AppSettings(
            serverUrl = normalizedStoredUrl,
            apiKey = decryptedKey,
            modelName = prefs[Keys.MODEL_NAME]?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_MODEL_NAME,
            hermesTreeUri = prefs[Keys.HERMES_TREE_URI],
            hermesRootDocumentId = prefs[Keys.HERMES_ROOT_DOC_ID]?.takeIf { it.isNotBlank() },
            hermesFolderLabel = prefs[Keys.HERMES_FOLDER_LABEL].orEmpty(),
            homeImageMode = mode,
            customHomeImagePath = prefs[Keys.CUSTOM_HOME_IMAGE_PATH],
            kafkaExpressionId = prefs[Keys.KAFKA_EXPRESSION_ID]?.takeIf { it.isNotBlank() } ?: "calm",
            activeSessionId = prefs[Keys.ACTIVE_SESSION_ID] ?: -1L,
            dailyTokenLimit = storedLimit,
            roleplayDailyTokenLimit = storedRoleplayLimit,
            autoStopOnClose = prefs[Keys.AUTO_STOP_ON_CLOSE] ?: false,
            personalityTrait = PersonalityTrait.fromId(prefs[Keys.PERSONALITY_TRAIT]),
            personalitySpeechStyle = SpeechStyle.fromId(prefs[Keys.PERSONALITY_SPEECH_STYLE]),
            activeAgentDocumentId = prefs[Keys.ACTIVE_AGENT_DOC_ID]?.takeIf { it.isNotBlank() },
            activeAgentName = prefs[Keys.ACTIVE_AGENT_NAME].orEmpty(),
            countdown1 = countdown1,
            countdown2 = countdown2,
            locationMode = LocationMode.fromId(prefs[Keys.LOCATION_MODE]),
            recentMenus = recent,
            lastUsedMenu = recent.firstOrNull() ?: LastUsedMenu.CHAT,
            roleplayProfileEnabled = prefs[Keys.ROLEPLAY_PROFILE_ENABLED] ?: false,
            roleplayWritingProfile = parsedRoleplayProfile,
            chatAnalysisProfile = parsedChatProfile,
            selectedZodiacId = ZodiacSign.fromIdOrNull(prefs[Keys.SELECTED_ZODIAC_ID])?.id,
            themeMode = resolvedThemeMode,
        )
    }

    suspend fun inspectRawApiKeyStorageState(): ApiKeyStorageAudit {
        val rawStored = context.settingsDataStore.data.first()[Keys.ENCRYPTED_API_KEY].orEmpty()
        return classifyRawApiKey(rawStored)
    }

    suspend fun saveConnectionSettings(
        serverUrl: String,
        apiKey: String,
        modelName: String,
    ) {
        val trimmedUrl = serverUrl.trim().ifBlank { AppSettings.DEFAULT_SERVER_URL }
        val cleanUrl = NineRouterApiClient.parseAndNormalizeEndpoint(trimmedUrl)?.endpoint ?: trimmedUrl
        val cleanModel = modelName.trim().ifBlank { AppSettings.DEFAULT_MODEL_NAME }
        val encrypted = if (apiKey.isNotEmpty()) cryptoManager.encrypt(apiKey) else ""

        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = cleanUrl
            prefs[Keys.ENCRYPTED_API_KEY] = encrypted
            prefs[Keys.MODEL_NAME] = cleanModel
        }
    }

    suspend fun saveDailyTokenLimit(limit: Long) {
        val cleanLimit = limit.coerceAtLeast(1L)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DAILY_TOKEN_LIMIT] = cleanLimit
        }
    }

    suspend fun saveRoleplayDailyTokenLimit(limit: Long) {
        val cleanLimit = limit.coerceAtLeast(1L)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ROLEPLAY_DAILY_TOKEN_LIMIT] = cleanLimit
        }
    }

    suspend fun setAutoStopOnClose(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_STOP_ON_CLOSE] = enabled
        }
    }

    suspend fun saveServerUrl(serverUrl: String) {
        val trimmedUrl = serverUrl.trim().ifBlank { AppSettings.DEFAULT_SERVER_URL }
        val cleanUrl = NineRouterApiClient.parseAndNormalizeEndpoint(trimmedUrl)?.endpoint ?: trimmedUrl
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = cleanUrl
        }
    }

    suspend fun saveApiKey(apiKey: String) {
        val encrypted = if (apiKey.isNotEmpty()) cryptoManager.encrypt(apiKey) else ""
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_API_KEY] = encrypted
        }
    }

    suspend fun saveModelName(modelName: String) {
        val cleanModel = modelName.trim().ifBlank { AppSettings.DEFAULT_MODEL_NAME }
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MODEL_NAME] = cleanModel
        }
    }

    suspend fun saveLastUsedMenu(menu: LastUsedMenu) {
        context.settingsDataStore.edit { prefs ->
            val current = LastUsedMenu.decodeRecentMenus(
                rawList = prefs[Keys.RECENT_MENUS],
                legacySingleId = prefs[Keys.LAST_USED_MENU],
            )
            val updated = LastUsedMenu.updateRecentMenus(current, menu)
            prefs[Keys.RECENT_MENUS] = LastUsedMenu.encodeRecentMenus(updated)
            prefs[Keys.LAST_USED_MENU] = updated.first().id
        }
    }

    suspend fun saveHermesFolder(
        treeUri: String,
        label: String,
        rootDocumentId: String? = null,
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HERMES_TREE_URI] = treeUri
            prefs[Keys.HERMES_FOLDER_LABEL] = label
            if (rootDocumentId.isNullOrBlank()) {
                prefs.remove(Keys.HERMES_ROOT_DOC_ID)
            } else {
                prefs[Keys.HERMES_ROOT_DOC_ID] = rootDocumentId
            }
        }
    }

    suspend fun saveActiveSessionId(sessionId: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SESSION_ID] = sessionId
        }
    }

    suspend fun setHomeImagePreset(mode: HomeImageMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.HOME_IMAGE_MODE] = mode.name
        }
    }

    suspend fun setKafkaExpression(expressionId: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.KAFKA_EXPRESSION_ID] = expressionId
        }
    }

    suspend fun savePersonality(
        trait: PersonalityTrait,
        speechStyle: SpeechStyle,
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PERSONALITY_TRAIT] = trait.id
            prefs[Keys.PERSONALITY_SPEECH_STYLE] = speechStyle.id
        }
    }

    suspend fun saveRoleplayProfileConfig(
        enabled: Boolean,
        profile: RoleplayWritingProfile,
    ) {
        context.settingsDataStore.edit { prefs ->
            if (profile == RoleplayWritingProfile.STANDARD) {
                prefs[Keys.ROLEPLAY_PROFILE_ENABLED] = false
            } else {
                prefs[Keys.ROLEPLAY_PROFILE_ENABLED] = enabled
                prefs[Keys.ROLEPLAY_WRITING_PROFILE] = profile.id
            }
        }
    }

    suspend fun saveChatAnalysisProfile(profile: ChatAnalysisProfile) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CHAT_ANALYSIS_PROFILE] = profile.id
        }
    }

    suspend fun saveHoroscopeSign(signId: String) {
        val sign = ZodiacSign.fromIdOrNull(signId) ?: return
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_ZODIAC_ID] = sign.id
        }
    }

    suspend fun saveThemeMode(mode: AppThemeMode) {
        writeThemeModeSync(mode)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APP_THEME_MODE] = mode.id
        }
    }

    suspend fun saveActiveAgent(
        documentId: String?,
        name: String?,
    ) {
        context.settingsDataStore.edit { prefs ->
            if (documentId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_AGENT_DOC_ID)
                prefs.remove(Keys.ACTIVE_AGENT_NAME)
            } else {
                prefs[Keys.ACTIVE_AGENT_DOC_ID] = documentId
                prefs[Keys.ACTIVE_AGENT_NAME] = name.orEmpty()
            }
        }
    }

    suspend fun saveCountdown(
        cardIndex: Int,
        name: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        repeatYearly: Boolean,
    ) {
        val defaultConfig = if (cardIndex == 0) {
            AppSettings.DEFAULT_COUNTDOWN_1
        } else {
            AppSettings.DEFAULT_COUNTDOWN_2
        }
        val cleanName = name.trim().take(24).ifBlank { defaultConfig.name }
        val cleanYear = year.coerceIn(1900, 2200)
        val cleanMonth = month.coerceIn(1, 12)
        val cleanDay = day.coerceIn(1, 31)
        val cleanHour = hour.coerceIn(0, 23)
        val cleanMinute = minute.coerceIn(0, 59)

        context.settingsDataStore.edit { prefs ->
            if (cardIndex == 0) {
                prefs[Keys.COUNTDOWN1_NAME] = cleanName
                prefs[Keys.COUNTDOWN1_YEAR] = cleanYear
                prefs[Keys.COUNTDOWN1_MONTH] = cleanMonth
                prefs[Keys.COUNTDOWN1_DAY] = cleanDay
                prefs[Keys.COUNTDOWN1_HOUR] = cleanHour
                prefs[Keys.COUNTDOWN1_MINUTE] = cleanMinute
                prefs[Keys.COUNTDOWN1_REPEAT_YEARLY] = repeatYearly
                prefs[Keys.COUNTDOWN1_EDITED] = true
            } else {
                prefs[Keys.COUNTDOWN2_NAME] = cleanName
                prefs[Keys.COUNTDOWN2_YEAR] = cleanYear
                prefs[Keys.COUNTDOWN2_MONTH] = cleanMonth
                prefs[Keys.COUNTDOWN2_DAY] = cleanDay
                prefs[Keys.COUNTDOWN2_HOUR] = cleanHour
                prefs[Keys.COUNTDOWN2_MINUTE] = cleanMinute
                prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] = repeatYearly
                prefs[Keys.COUNTDOWN2_EDITED] = true
            }
            prefs[Keys.COUNTDOWN_V19_MIGRATED] = true
            prefs[Keys.COUNTDOWN_V20_MIGRATED] = true
            prefs[Keys.COUNTDOWN_V21_MIGRATED] = true
        }
    }

    suspend fun migrateCountdownsOnceIfNeeded() {
        context.settingsDataStore.edit { prefs ->
            if (prefs[Keys.COUNTDOWN_V19_MIGRATED] != true) {
                val rawC2Name = prefs[Keys.COUNTDOWN2_NAME]
                val rawC2Month = prefs[Keys.COUNTDOWN2_MONTH]
                if (shouldResetCorruptedNewYear(rawC2Name, rawC2Month)) {
                    prefs[Keys.COUNTDOWN2_NAME] = AppSettings.DEFAULT_COUNTDOWN_2.name
                    prefs[Keys.COUNTDOWN2_YEAR] = AppSettings.DEFAULT_COUNTDOWN_2.year
                    prefs[Keys.COUNTDOWN2_MONTH] = AppSettings.DEFAULT_COUNTDOWN_2.month
                    prefs[Keys.COUNTDOWN2_DAY] = AppSettings.DEFAULT_COUNTDOWN_2.day
                    prefs[Keys.COUNTDOWN2_HOUR] = AppSettings.DEFAULT_COUNTDOWN_2.hour
                    prefs[Keys.COUNTDOWN2_MINUTE] = AppSettings.DEFAULT_COUNTDOWN_2.minute
                    prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_2.repeatYearly
                    prefs[Keys.COUNTDOWN2_EDITED] = AppSettings.DEFAULT_COUNTDOWN_2.isCustomEdited
                }

                val rawC1Month = prefs[Keys.COUNTDOWN1_MONTH]
                if (rawC1Month != null && rawC1Month !in 1..12) {
                    prefs[Keys.COUNTDOWN1_MONTH] = rawC1Month.coerceIn(1, 12)
                }

                prefs[Keys.COUNTDOWN_V19_MIGRATED] = true
            }

            if (prefs[Keys.COUNTDOWN_V20_MIGRATED] != true) {
                if (prefs[Keys.COUNTDOWN1_EDITED] != true) {
                    prefs[Keys.COUNTDOWN1_NAME] = AppSettings.DEFAULT_COUNTDOWN_1.name
                    prefs[Keys.COUNTDOWN1_YEAR] = AppSettings.DEFAULT_COUNTDOWN_1.year
                    prefs[Keys.COUNTDOWN1_MONTH] = AppSettings.DEFAULT_COUNTDOWN_1.month
                    prefs[Keys.COUNTDOWN1_DAY] = AppSettings.DEFAULT_COUNTDOWN_1.day
                    prefs[Keys.COUNTDOWN1_HOUR] = AppSettings.DEFAULT_COUNTDOWN_1.hour
                    prefs[Keys.COUNTDOWN1_MINUTE] = AppSettings.DEFAULT_COUNTDOWN_1.minute
                    prefs[Keys.COUNTDOWN1_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_1.repeatYearly
                    prefs[Keys.COUNTDOWN1_EDITED] = AppSettings.DEFAULT_COUNTDOWN_1.isCustomEdited
                }
                prefs[Keys.COUNTDOWN_V20_MIGRATED] = true
            }

            if (prefs[Keys.COUNTDOWN_V21_MIGRATED] != true) {
                if (prefs[Keys.COUNTDOWN1_YEAR] == null) {
                    prefs[Keys.COUNTDOWN1_YEAR] = AppSettings.DEFAULT_COUNTDOWN_1.year
                }
                if (prefs[Keys.COUNTDOWN1_REPEAT_YEARLY] == null) {
                    prefs[Keys.COUNTDOWN1_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_1.repeatYearly
                }
                if (prefs[Keys.COUNTDOWN2_YEAR] == null) {
                    prefs[Keys.COUNTDOWN2_YEAR] = AppSettings.DEFAULT_COUNTDOWN_2.year
                }
                if (prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] == null) {
                    prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_2.repeatYearly
                }
                if (prefs[Keys.COUNTDOWN2_EDITED] != true) {
                    prefs[Keys.COUNTDOWN2_NAME] = AppSettings.DEFAULT_COUNTDOWN_2.name
                    prefs[Keys.COUNTDOWN2_YEAR] = AppSettings.DEFAULT_COUNTDOWN_2.year
                    prefs[Keys.COUNTDOWN2_MONTH] = AppSettings.DEFAULT_COUNTDOWN_2.month
                    prefs[Keys.COUNTDOWN2_DAY] = AppSettings.DEFAULT_COUNTDOWN_2.day
                    prefs[Keys.COUNTDOWN2_HOUR] = AppSettings.DEFAULT_COUNTDOWN_2.hour
                    prefs[Keys.COUNTDOWN2_MINUTE] = AppSettings.DEFAULT_COUNTDOWN_2.minute
                    prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_2.repeatYearly
                    prefs[Keys.COUNTDOWN2_EDITED] = AppSettings.DEFAULT_COUNTDOWN_2.isCustomEdited
                }
                prefs[Keys.COUNTDOWN_V21_MIGRATED] = true
            }

            if (prefs[Keys.COUNTDOWN2_EDITED] != true &&
                shouldResetCorruptedNewYear(prefs[Keys.COUNTDOWN2_NAME], prefs[Keys.COUNTDOWN2_MONTH])
            ) {
                prefs[Keys.COUNTDOWN2_NAME] = AppSettings.DEFAULT_COUNTDOWN_2.name
                prefs[Keys.COUNTDOWN2_YEAR] = AppSettings.DEFAULT_COUNTDOWN_2.year
                prefs[Keys.COUNTDOWN2_MONTH] = AppSettings.DEFAULT_COUNTDOWN_2.month
                prefs[Keys.COUNTDOWN2_DAY] = AppSettings.DEFAULT_COUNTDOWN_2.day
                prefs[Keys.COUNTDOWN2_HOUR] = AppSettings.DEFAULT_COUNTDOWN_2.hour
                prefs[Keys.COUNTDOWN2_MINUTE] = AppSettings.DEFAULT_COUNTDOWN_2.minute
                prefs[Keys.COUNTDOWN2_REPEAT_YEARLY] = AppSettings.DEFAULT_COUNTDOWN_2.repeatYearly
                prefs[Keys.COUNTDOWN2_EDITED] = AppSettings.DEFAULT_COUNTDOWN_2.isCustomEdited
            }
        }
    }

    suspend fun saveLocationMode(mode: LocationMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LOCATION_MODE] = mode.id
        }
    }

    suspend fun saveCustomHomeImageFromUri(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val destFile = File(context.filesDir, "custom_home_model.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val path = destFile.absolutePath
            context.settingsDataStore.edit { prefs ->
                prefs[Keys.CUSTOM_HOME_IMAGE_PATH] = path
                prefs[Keys.HOME_IMAGE_MODE] = HomeImageMode.CUSTOM.name
            }
            path
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val THEME_SYNC_PREFS_NAME = "ai_saya_theme_prefs"
        private const val KEY_THEME_MODE_SYNC = "app_theme_mode"

        fun shouldResetCorruptedNewYear(name: String?, month: Int?): Boolean {
            if (month == null) return false
            val cleanName = name?.trim().orEmpty()
            val isNewYearTitle = cleanName.isEmpty() || cleanName.equals("Tahun baru", ignoreCase = true)
            return isNewYearTitle && month != AppSettings.DEFAULT_COUNTDOWN_2.month
        }

        fun classifyRawApiKey(rawStored: String): ApiKeyStorageAudit {
            return when {
                rawStored.isBlank() -> ApiKeyStorageAudit.EMPTY
                rawStored.startsWith("v1:") -> ApiKeyStorageAudit.ENCRYPTED_V1
                else -> ApiKeyStorageAudit.PLAINTEXT
            }
        }
    }
}
