package com.example.data.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

object ThemeStorage {
    const val PREFS_NAME = "aisaya"
    const val KEY_THEME = "aisaya_theme"
    const val MODE_NORMAL = "normal"
    const val MODE_BIKINI = "bikini"
    const val MODE_WITCH = "witch"
    const val MODE_CHRISTMAS = "christmas"
    const val MODE_DRAGON = "dragon"
    const val MODE_COW = "cow"
    const val MODE_YUKATA = "yukata"
    const val MODE_WEDDING = "wedding"
    const val MODE_WEDDING_2 = "2"
    const val MODE_APHRODITE = "aphrodite"
    const val MODE_MANAJER = "manajer"
    const val MODE_NUN = "nun"
    const val MODE_POLISI = "polisi"
    const val MODE_QIPAO = "qipao"
    const val MODE_SUSTER = "suster"
    const val MODE_TOMBOY = "tomboy"
    const val MODE_AKADEMI = "akademi"
    const val MODE_ACHERON = "acheron"
    const val MODE_CYBERSOLDIER = "cybersoldier"
    const val MODE_HACHISAKU = "hachisaku"
    const val MODE_IMPERIAL = "imperial"
    const val MODE_KAFKA = "kafka"
    const val MODE_MAID = "maid"
    const val MODE_MEDEA = "medea"
    const val MODE_RAIDEN = "raiden"
    const val MODE_RAMIELLE = "ramielle"
    const val MODE_ARLECHINO = "arlechino"
    const val MODE_COLUMBINA = "columbina"
    const val MODE_PURE = "pure"
    const val MODE_TACTICAL = "tactical"
    const val MODE_TSARITSA = "tsaritsa"
    const val MODE_BLACKCRIMSON = "blackcrimson"
    const val MODE_GOTHICNUN = "gothicnun"
    const val MODE_OFFICELADY = "officelady"
    const val MODE_OFFICETEMP = "officetemp"
    const val MODE_WINTERQUEEN = "winterqueen"
    const val MODE_CRIMSON = "crimson"
    const val MODE_FATAL = "fatal"
    const val MODE_NOCTURNAL = "nocturnal"
    const val MODE_SEDUCTIVE = "seductive"
    const val MODE_SHADOW = "shadow"
    const val MODE_BUNNYGIRL = "bunnygirl"
    const val MODE_DARKDEVIL = "darkdevil"
    const val MODE_DARKFANTASY = "darkfantasy"
    const val MODE_DARKSORCERESS = "darksorceress"
    const val MODE_GYARU = "gyaru"
    const val MODE_HEAVENLYANGEL = "heavenlyangel"
    const val MODE_MEDIEVALFANTASY = "medievalfantasy"
    const val MODE_REMIELLEANGEL = "remielleangel"
    const val MODE_ROYALQUEEN = "royalqueen"
    const val MODE_TAMAMO = "tamamo"
    const val MODE_YUKIONNA = "yukionna"

    internal const val LEGACY_PREFS_NAME = "ai_saya_theme_prefs"
    internal const val LEGACY_KEY_THEME = "app_theme_mode"

    fun normalizeMode(raw: String?): String = when (raw?.trim()?.lowercase()) {
        MODE_BIKINI -> MODE_BIKINI
        MODE_WITCH, "penyihir" -> MODE_WITCH
        MODE_CHRISTMAS, "natal" -> MODE_CHRISTMAS
        MODE_DRAGON, "naga" -> MODE_DRAGON
        MODE_COW, "sapi" -> MODE_COW
        MODE_YUKATA -> MODE_YUKATA
        MODE_WEDDING, "nikah", "nikah 1", "nikah1" -> MODE_WEDDING
        MODE_WEDDING_2, "nikah 2", "nikah2", "wedding2", "wedding_2" -> MODE_WEDDING_2
        MODE_APHRODITE -> MODE_APHRODITE
        MODE_MANAJER -> MODE_MANAJER
        MODE_NUN -> MODE_NUN
        MODE_POLISI -> MODE_POLISI
        MODE_QIPAO -> MODE_QIPAO
        MODE_SUSTER -> MODE_SUSTER
        MODE_TOMBOY -> MODE_TOMBOY
        MODE_AKADEMI -> MODE_AKADEMI
        MODE_ACHERON -> MODE_ACHERON
        MODE_CYBERSOLDIER, "cyber soldier", "cyber_soldier" -> MODE_CYBERSOLDIER
        MODE_HACHISAKU -> MODE_HACHISAKU
        MODE_IMPERIAL, "imperial elegance", "imperial_elegance" -> MODE_IMPERIAL
        MODE_KAFKA -> MODE_KAFKA
        MODE_MAID -> MODE_MAID
        MODE_MEDEA -> MODE_MEDEA
        MODE_RAIDEN, "raiden shogun", "raiden_shogun" -> MODE_RAIDEN
        MODE_RAMIELLE -> MODE_RAMIELLE
        MODE_ARLECHINO -> MODE_ARLECHINO
        MODE_COLUMBINA -> MODE_COLUMBINA
        MODE_PURE -> MODE_PURE
        MODE_TACTICAL -> MODE_TACTICAL
        MODE_TSARITSA -> MODE_TSARITSA
        MODE_BLACKCRIMSON, "black crimson", "black_crimson" -> MODE_BLACKCRIMSON
        MODE_GOTHICNUN, "gothic nun", "gothic_nun" -> MODE_GOTHICNUN
        MODE_OFFICELADY, "office lady", "office_lady" -> MODE_OFFICELADY
        MODE_OFFICETEMP, "office temptations", "office_temptations", "officetemptations" -> MODE_OFFICETEMP
        MODE_WINTERQUEEN, "winter queen", "winter_queen" -> MODE_WINTERQUEEN
        MODE_CRIMSON -> MODE_CRIMSON
        MODE_FATAL, "fatal command", "fatal_command" -> MODE_FATAL
        MODE_NOCTURNAL, "nocturnal obsession", "nocturnal obssesion", "nocturnal_obsession" -> MODE_NOCTURNAL
        MODE_SEDUCTIVE -> MODE_SEDUCTIVE
        MODE_SHADOW, "shadow operative", "shadow_operative" -> MODE_SHADOW
        MODE_BUNNYGIRL, "bunny girl", "bunny_girl" -> MODE_BUNNYGIRL
        MODE_DARKDEVIL, "dark devil", "dark_devil" -> MODE_DARKDEVIL
        MODE_DARKFANTASY, "dark fantasy", "dark_fantasy" -> MODE_DARKFANTASY
        MODE_DARKSORCERESS, "dark sorceress", "dark_sorceress" -> MODE_DARKSORCERESS
        MODE_GYARU -> MODE_GYARU
        MODE_HEAVENLYANGEL, "heavenly angel", "heavenly_angel" -> MODE_HEAVENLYANGEL
        MODE_MEDIEVALFANTASY, "medieval fantasy", "medieval_fantasy" -> MODE_MEDIEVALFANTASY
        MODE_REMIELLEANGEL, "remielle angel", "remielle_angel" -> MODE_REMIELLEANGEL
        MODE_ROYALQUEEN, "royal queen", "royal_queen" -> MODE_ROYALQUEEN
        MODE_TAMAMO, "tamamo no mae", "tamamo_no_mae" -> MODE_TAMAMO
        MODE_YUKIONNA, "yuki-onna", "yuki onna", "yuki_onna" -> MODE_YUKIONNA
        else -> MODE_NORMAL
    }

    fun readStoredRaw(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val primary = prefs.getString(KEY_THEME, null)
        if (!primary.isNullOrBlank()) {
            return normalizeMode(primary)
        }
        val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(LEGACY_KEY_THEME, null)
        if (!legacy.isNullOrBlank()) {
            val clean = normalizeMode(legacy)
            prefs.edit().putString(KEY_THEME, clean).commit()
            return clean
        }
        return null
    }

    fun getTheme(context: Context): String =
        normalizeMode(readStoredRaw(context))

    fun getThemeMode(context: Context): AppThemeMode =
        AppThemeMode.fromId(getTheme(context))

    fun isKnownModeId(raw: String?): Boolean {
        val clean = raw?.trim()?.lowercase().orEmpty()
        if (clean.isEmpty()) return false
        return clean == MODE_NORMAL || normalizeMode(clean) != MODE_NORMAL
    }

    fun hasValidThemeAssets(context: Context, mode: AppThemeMode): Boolean {
        val resId = wallpaperOrDefault(mode, com.example.R.drawable.latar_halaman)
        val drawableOk = runCatching {
            context.resources.openRawResource(resId).use { it.read() >= 0 }
        }.getOrDefault(false)
        if (!drawableOk) return false
        val cardOk = runCatching {
            context.assets.open("menu/theme_cards/${mode.id}.jpg").use { it.read() >= 0 }
        }.getOrDefault(false)
        if (cardOk) return true
        return mode in EMBEDDED_ONLY_MODES
    }

    private val EMBEDDED_ONLY_MODES = setOf(
        AppThemeMode.BUNNYGIRL,
        AppThemeMode.DARKDEVIL,
        AppThemeMode.DARKFANTASY,
        AppThemeMode.DARKSORCERESS,
        AppThemeMode.GYARU,
        AppThemeMode.HEAVENLYANGEL,
        AppThemeMode.MEDIEVALFANTASY,
        AppThemeMode.REMIELLEANGEL,
        AppThemeMode.ROYALQUEEN,
        AppThemeMode.TAMAMO,
        AppThemeMode.YUKIONNA,
    )

    fun setThemeCommitStrict(context: Context, rawMode: String?): Pair<String, Boolean> {
        val clean = normalizeMode(rawMode)
        val primaryOk = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, clean)
                .commit()
        }.getOrDefault(false)
        val legacyOk = runCatching {
            context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(LEGACY_KEY_THEME, clean)
                .commit()
        }.getOrDefault(false)
        return clean to (primaryOk && legacyOk)
    }

    fun setThemeCommit(context: Context, rawMode: String?): String =
        setThemeCommitStrict(context, rawMode).first
    fun wallpaperOrDefault(mode: AppThemeMode, @androidx.annotation.DrawableRes defaultRes: Int): Int = when (mode) {
        AppThemeMode.BIKINI -> com.example.R.drawable.latar_bikini
        AppThemeMode.WITCH -> com.example.R.drawable.latar_witch
        AppThemeMode.CHRISTMAS -> com.example.R.drawable.latar_christmas
        AppThemeMode.DRAGON -> com.example.R.drawable.latar_dragon
        AppThemeMode.COW -> com.example.R.drawable.latar_cow
        AppThemeMode.YUKATA -> com.example.R.drawable.latar_yukata
        AppThemeMode.WEDDING -> com.example.R.drawable.latar_wedding
        AppThemeMode.WEDDING_2 -> com.example.R.drawable.latar_wedding_2
        AppThemeMode.APHRODITE -> com.example.R.drawable.latar_aphrodite
        AppThemeMode.MANAJER -> com.example.R.drawable.latar_manajer
        AppThemeMode.NUN -> com.example.R.drawable.latar_nun
        AppThemeMode.POLISI -> com.example.R.drawable.latar_polisi
        AppThemeMode.QIPAO -> com.example.R.drawable.latar_qipao
        AppThemeMode.SUSTER -> com.example.R.drawable.latar_suster
        AppThemeMode.TOMBOY -> com.example.R.drawable.latar_tomboy
        AppThemeMode.AKADEMI -> com.example.R.drawable.latar_akademi
        AppThemeMode.ACHERON -> com.example.R.drawable.latar_acheron
        AppThemeMode.CYBERSOLDIER -> com.example.R.drawable.latar_cybersoldier
        AppThemeMode.HACHISAKU -> com.example.R.drawable.latar_hachisaku
        AppThemeMode.IMPERIAL -> com.example.R.drawable.latar_imperial
        AppThemeMode.KAFKA -> com.example.R.drawable.latar_kafka
        AppThemeMode.MAID -> com.example.R.drawable.latar_maid
        AppThemeMode.MEDEA -> com.example.R.drawable.latar_medea
        AppThemeMode.RAIDEN -> com.example.R.drawable.latar_raiden
        AppThemeMode.RAMIELLE -> com.example.R.drawable.latar_ramielle
        AppThemeMode.ARLECHINO -> com.example.R.drawable.latar_arlechino
        AppThemeMode.COLUMBINA -> com.example.R.drawable.latar_columbina
        AppThemeMode.PURE -> com.example.R.drawable.latar_pure
        AppThemeMode.TACTICAL -> com.example.R.drawable.latar_tactical
        AppThemeMode.TSARITSA -> com.example.R.drawable.latar_tsaritsa
        AppThemeMode.BLACKCRIMSON -> com.example.R.drawable.latar_blackcrimson
        AppThemeMode.GOTHICNUN -> com.example.R.drawable.latar_gothicnun
        AppThemeMode.OFFICELADY -> com.example.R.drawable.latar_officelady
        AppThemeMode.OFFICETEMP -> com.example.R.drawable.latar_officetemp
        AppThemeMode.WINTERQUEEN -> com.example.R.drawable.latar_winterqueen
        AppThemeMode.CRIMSON -> com.example.R.drawable.latar_crimson
        AppThemeMode.FATAL -> com.example.R.drawable.latar_fatal
        AppThemeMode.NOCTURNAL -> com.example.R.drawable.latar_nocturnal
        AppThemeMode.SEDUCTIVE -> com.example.R.drawable.latar_seductive
        AppThemeMode.SHADOW -> com.example.R.drawable.latar_shadow
        AppThemeMode.BUNNYGIRL -> com.example.R.drawable.latar_bunnygirl
        AppThemeMode.DARKDEVIL -> com.example.R.drawable.latar_darkdevil
        AppThemeMode.DARKFANTASY -> com.example.R.drawable.latar_darkfantasy
        AppThemeMode.DARKSORCERESS -> com.example.R.drawable.latar_darksorceress
        AppThemeMode.GYARU -> com.example.R.drawable.latar_gyaru
        AppThemeMode.HEAVENLYANGEL -> com.example.R.drawable.latar_heavenlyangel
        AppThemeMode.MEDIEVALFANTASY -> com.example.R.drawable.latar_medievalfantasy
        AppThemeMode.REMIELLEANGEL -> com.example.R.drawable.latar_remielleangel
        AppThemeMode.ROYALQUEEN -> com.example.R.drawable.latar_royalqueen
        AppThemeMode.TAMAMO -> com.example.R.drawable.latar_tamamo
        AppThemeMode.YUKIONNA -> com.example.R.drawable.latar_yukionna
        AppThemeMode.NORMAL -> defaultRes
    }

    fun themedWallpaperOrNull(mode: AppThemeMode): Int? = when (mode) {
        AppThemeMode.BIKINI -> com.example.R.drawable.latar_bikini
        AppThemeMode.WITCH -> com.example.R.drawable.latar_witch
        AppThemeMode.CHRISTMAS -> com.example.R.drawable.latar_christmas
        AppThemeMode.DRAGON -> com.example.R.drawable.latar_dragon
        AppThemeMode.COW -> com.example.R.drawable.latar_cow
        AppThemeMode.YUKATA -> com.example.R.drawable.latar_yukata
        AppThemeMode.WEDDING -> com.example.R.drawable.latar_wedding
        AppThemeMode.WEDDING_2 -> com.example.R.drawable.latar_wedding_2
        AppThemeMode.APHRODITE -> com.example.R.drawable.latar_aphrodite
        AppThemeMode.MANAJER -> com.example.R.drawable.latar_manajer
        AppThemeMode.NUN -> com.example.R.drawable.latar_nun
        AppThemeMode.POLISI -> com.example.R.drawable.latar_polisi
        AppThemeMode.QIPAO -> com.example.R.drawable.latar_qipao
        AppThemeMode.SUSTER -> com.example.R.drawable.latar_suster
        AppThemeMode.TOMBOY -> com.example.R.drawable.latar_tomboy
        AppThemeMode.AKADEMI -> com.example.R.drawable.latar_akademi
        AppThemeMode.ACHERON -> com.example.R.drawable.latar_acheron
        AppThemeMode.CYBERSOLDIER -> com.example.R.drawable.latar_cybersoldier
        AppThemeMode.HACHISAKU -> com.example.R.drawable.latar_hachisaku
        AppThemeMode.IMPERIAL -> com.example.R.drawable.latar_imperial
        AppThemeMode.KAFKA -> com.example.R.drawable.latar_kafka
        AppThemeMode.MAID -> com.example.R.drawable.latar_maid
        AppThemeMode.MEDEA -> com.example.R.drawable.latar_medea
        AppThemeMode.RAIDEN -> com.example.R.drawable.latar_raiden
        AppThemeMode.RAMIELLE -> com.example.R.drawable.latar_ramielle
        AppThemeMode.ARLECHINO -> com.example.R.drawable.latar_arlechino
        AppThemeMode.COLUMBINA -> com.example.R.drawable.latar_columbina
        AppThemeMode.PURE -> com.example.R.drawable.latar_pure
        AppThemeMode.TACTICAL -> com.example.R.drawable.latar_tactical
        AppThemeMode.TSARITSA -> com.example.R.drawable.latar_tsaritsa
        AppThemeMode.BLACKCRIMSON -> com.example.R.drawable.latar_blackcrimson
        AppThemeMode.GOTHICNUN -> com.example.R.drawable.latar_gothicnun
        AppThemeMode.OFFICELADY -> com.example.R.drawable.latar_officelady
        AppThemeMode.OFFICETEMP -> com.example.R.drawable.latar_officetemp
        AppThemeMode.WINTERQUEEN -> com.example.R.drawable.latar_winterqueen
        AppThemeMode.CRIMSON -> com.example.R.drawable.latar_crimson
        AppThemeMode.FATAL -> com.example.R.drawable.latar_fatal
        AppThemeMode.NOCTURNAL -> com.example.R.drawable.latar_nocturnal
        AppThemeMode.SEDUCTIVE -> com.example.R.drawable.latar_seductive
        AppThemeMode.SHADOW -> com.example.R.drawable.latar_shadow
        AppThemeMode.BUNNYGIRL -> com.example.R.drawable.latar_bunnygirl
        AppThemeMode.DARKDEVIL -> com.example.R.drawable.latar_darkdevil
        AppThemeMode.DARKFANTASY -> com.example.R.drawable.latar_darkfantasy
        AppThemeMode.DARKSORCERESS -> com.example.R.drawable.latar_darksorceress
        AppThemeMode.GYARU -> com.example.R.drawable.latar_gyaru
        AppThemeMode.HEAVENLYANGEL -> com.example.R.drawable.latar_heavenlyangel
        AppThemeMode.MEDIEVALFANTASY -> com.example.R.drawable.latar_medievalfantasy
        AppThemeMode.REMIELLEANGEL -> com.example.R.drawable.latar_remielleangel
        AppThemeMode.ROYALQUEEN -> com.example.R.drawable.latar_royalqueen
        AppThemeMode.TAMAMO -> com.example.R.drawable.latar_tamamo
        AppThemeMode.YUKIONNA -> com.example.R.drawable.latar_yukionna
        AppThemeMode.NORMAL -> null
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object AppExitHelper {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val isExiting = java.util.concurrent.atomic.AtomicBoolean(false)

    fun closeAppCleanly(
        context: Context,
        activity: Activity? = null,
        onBeforeExit: () -> Unit = {},
    ) {
        if (!isExiting.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val runClose = Runnable {
            runCatching { onBeforeExit() }
            val targetActivity = activity ?: context.findActivity()
            synchronized(LoadingStorage.writeLock) {
                if (targetActivity != null && !targetActivity.isFinishing && !targetActivity.isDestroyed) {
                    runCatching { targetActivity.finishAndRemoveTask() }
                }
            }
            mainHandler.postDelayed({
                runCatching {
                    com.example.service.TermuxAiService.stopServiceForAppExit(appContext)
                }
            }, 180L)
            mainHandler.postDelayed({
                synchronized(LoadingStorage.writeLock) {
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
            }, 280L)
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            runClose.run()
        } else {
            mainHandler.post(runClose)
        }
    }

    fun finishForThemeApply(
        context: Context,
        activity: Activity? = null,
        onBeforeExit: () -> Unit = {},
    ) {
        val runFinish = Runnable {
            runCatching { onBeforeExit() }
            val targetActivity = activity ?: context.findActivity()
            if (targetActivity != null && !targetActivity.isFinishing && !targetActivity.isDestroyed) {
                runCatching { targetActivity.finishAndRemoveTask() }
            }
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            runFinish.run()
        } else {
            mainHandler.post(runFinish)
        }
    }
}
