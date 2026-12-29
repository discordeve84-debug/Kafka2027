package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.settings.AppThemeMode

/**
 * 60-30-10 color tokens driven by the active [AppThemeMode]:
 * - 60% dominant: [dominantBg]
 * - 30% secondary: [secondaryGlass], [secondaryGlassStrong], [inputBg], [chipBg]
 * - 10% accent: [accent], [accentBright], [accentDeep], [accentText]
 *
 * Text colors are tuned for >= 4.5:1 contrast over dark glass surfaces.
 */
@Immutable
data class ThemeColorPalette(
    val dominantBg: Color,
    val secondaryGlass: Color,
    val secondaryGlassStrong: Color,
    val accent: Color,
    val accentBright: Color,
    val accentDeep: Color,
    val accentText: Color,
    val bannerBg: Color,
    val border: Color,
    val glassBorder: Color,
    val textPrimary: Color = Color(0xFFFFF5F9),
    val textMuted: Color = Color(0xFFD2C0CA),
    val inputBg: Color = Color(0x991C101C),
    val chipBg: Color = Color(0xB3281828),
)

private fun palette(
    bg: Long,
    glass: Long,
    accent: Long,
    accentBright: Long,
    accentDeep: Long,
    accentText: Long,
    banner: Long,
    border: Long,
    textPrimary: Long = 0xFFFFF5F9,
    textMuted: Long = 0xFFD4C2CE,
): ThemeColorPalette = ThemeColorPalette(
    dominantBg = Color(bg),
    secondaryGlass = Color((glass and 0x00FFFFFFL) or 0x54000000L),
    secondaryGlassStrong = Color((glass and 0x00FFFFFFL) or 0x8C000000L),
    accent = Color(accent),
    accentBright = Color(accentBright),
    accentDeep = Color(accentDeep),
    accentText = Color(accentText),
    bannerBg = Color(banner),
    border = Color(border),
    glassBorder = Color(0x47FFFFFF),
    textPrimary = Color(textPrimary),
    textMuted = Color(textMuted),
    inputBg = Color((bg and 0x00FFFFFFL) or 0x66000000L),
    chipBg = Color((banner and 0x00FFFFFFL) or 0x59000000L),
)

val DefaultThemePalette = palette(
    bg = 0xFF12060F,
    glass = 0x942A1121,
    accent = 0xFFFF5FB8,
    accentBright = 0xFFFF5FB8,
    accentDeep = 0xFFB82A7E,
    accentText = 0xFFFF88CE,
    banner = 0xFF2A1121,
    border = 0x2EFFFFFF,
    textPrimary = 0xFFFDEEF7,
    textMuted = 0xFFD9BCCD,
)

fun AppThemeMode.colorPalette(): ThemeColorPalette = when (this) {
    AppThemeMode.NORMAL -> DefaultThemePalette
    AppThemeMode.BIKINI -> palette(0xFF0E1622, 0x9418283A, 0xFFE6397A, 0xFFFF72A8, 0xFFA31D54, 0xFFFFA5C7, 0xFF1E3F5E, 0xFF3E6A8F)
    AppThemeMode.WITCH -> palette(0xFF120A1E, 0x94211338, 0xFF9B4DFF, 0xFFC78CFF, 0xFF6A23C2, 0xFFDAB5FF, 0xFF3A1A66, 0xFF664099)
    AppThemeMode.CHRISTMAS -> palette(0xFF180A0E, 0x942C141A, 0xFFD62839, 0xFFFF5E6C, 0xFF961420, 0xFFFFA3AB, 0xFF1E4030, 0xFF7D404B)
    AppThemeMode.DRAGON -> palette(0xFF160B0E, 0x942A161B, 0xFFD93829, 0xFFFF6D4D, 0xFF991D12, 0xFFFFAD99, 0xFF541C16, 0xFF823F33)
    AppThemeMode.COW -> palette(0xFF151018, 0x94261E2C, 0xFFE35D92, 0xFFFF8DB9, 0xFFA83564, 0xFFFFB5D3, 0xFF422940, 0xFF755270)
    AppThemeMode.YUKATA -> palette(0xFF140D1E, 0x94261A36, 0xFFD6458C, 0xFFFF7AB8, 0xFF99235E, 0xFFFFA8D2, 0xFF4A204E, 0xFF784A7D)
    AppThemeMode.WEDDING -> palette(0xFF16111A, 0x942A2030, 0xFFE06C9F, 0xFFFFA3C7, 0xFFA6406E, 0xFFFFC2DA, 0xFF472C42, 0xFF7A5A75)
    AppThemeMode.WEDDING_2 -> palette(0xFF14111D, 0x94262036, 0xFFC77DFF, 0xFFE0AAFF, 0xFF8B47C7, 0xFFEAC8FF, 0xFF3E2B57, 0xFF6F578C)
    AppThemeMode.APHRODITE -> palette(0xFF1A0B18, 0x9432162E, 0xFFE8A849, 0xFFFFCF7D, 0xFFB0721E, 0xFFFFDFA3, 0xFF5C2244, 0xFF9C6D50)
    AppThemeMode.MANAJER -> palette(0xFF12101A, 0x94231F30, 0xFFD63B74, 0xFFFF70A3, 0xFF941E4B, 0xFFFFA6C5, 0xFF3D213B, 0xFF6E4B6C)
    AppThemeMode.NUN -> palette(0xFF110C18, 0x94221830, 0xFFA66CFF, 0xFFCA9EFF, 0xFF6F38C7, 0xFFDEC4FF, 0xFF362252, 0xFF654E85)
    AppThemeMode.POLISI -> palette(0xFF0D1322, 0x941A243D, 0xFF3D8BFF, 0xFF78B2FF, 0xFF1E5EC2, 0xFFA6CCFF, 0xFF1D3566, 0xFF4464A1)
    AppThemeMode.QIPAO -> palette(0xFF1A0910, 0x9430121E, 0xFFE63956, 0xFFFF7087, 0xFFA61B33, 0xFFFFA3B2, 0xFF5C192A, 0xFF944054)
    AppThemeMode.SUSTER -> palette(0xFF18101A, 0x942C1E2E, 0xFFE85D8F, 0xFFFF91B8, 0xFFAD3160, 0xFFFFBAD2, 0xFF4E263D, 0xFF82526D)
    AppThemeMode.TOMBOY -> palette(0xFF10131C, 0x941E2434, 0xFF3BA8E8, 0xFF75C6FF, 0xFF1C75AD, 0xFFA3DAFF, 0xFF203852, 0xFF4B6B8A)
    AppThemeMode.AKADEMI -> palette(0xFF14111E, 0x94252036, 0xFF8E63FF, 0xFFBA9BFF, 0xFF5D34CC, 0xFFD4C2FF, 0xFF36285C, 0xFF645491)
    AppThemeMode.ACHERON -> palette(0xFF11091A, 0x94221330, 0xFFD9385A, 0xFFFF6D8A, 0xFF991A36, 0xFFFFA3B6, 0xFF451936, 0xFF7B3B63)
    AppThemeMode.CYBERSOLDIER -> palette(0xFF0B111E, 0x94162138, 0xFF26C6DA, 0xFF6CE8F7, 0xFF0E8EA0, 0xFF9BF0FA, 0xFF143C52, 0xFF3B7691)
    AppThemeMode.HACHISAKU -> palette(0xFF110F16, 0x94211D2B, 0xFFD44D7A, 0xFFFF82AB, 0xFF96244C, 0xFFFFB3CC, 0xFF3E2636, 0xFF705064)
    AppThemeMode.IMPERIAL -> palette(0xFF180C18, 0x942D182C, 0xFFD49A45, 0xFFFFC975, 0xFF99661E, 0xFFFFDCA3, 0xFF4F223E, 0xFF8D6050)
    AppThemeMode.KAFKA -> palette(0xFF12081F, 0x94281236, 0xFFE6399B, 0xFFFF6CC6, 0xFFA4196A, 0xFFFFA8DC, 0xFF4A1852, 0xFF843C8A)
    AppThemeMode.MAID -> palette(0xFF140E1A, 0x94251B30, 0xFFE0528E, 0xFFFF88BA, 0xFFA12A5C, 0xFFFFB5D4, 0xFF442442, 0xFF785175)
    AppThemeMode.MEDEA -> palette(0xFF130B20, 0x9424163A, 0xFFB04DFF, 0xFFD68FFF, 0xFF7724BD, 0xFFE5BAFF, 0xFF401B63, 0xFF73459E)
    AppThemeMode.RAIDEN -> palette(0xFF100922, 0x9420143D, 0xFF9C5CFF, 0xFFC596FF, 0xFF692CC7, 0xFFDCBFFF, 0xFF391D6E, 0xFF6B47A8)
    AppThemeMode.RAMIELLE -> palette(0xFF140F20, 0x94271F3A, 0xFFC185FF, 0xFFE0B8FF, 0xFF8547CC, 0xFFEDD6FF, 0xFF3D2A5E, 0xFF735B99)
    // 15 new Part 2 themes
    AppThemeMode.ARLECHINO -> palette(0xFF14070E, 0x942A0E18, 0xFFE63354, 0xFFFF6B85, 0xFFA11630, 0xFFFFA8B8, 0xFF4F1827, 0xFF8C3B4E)
    AppThemeMode.COLUMBINA -> palette(0xFF120C24, 0x9422183E, 0xFFA775F5, 0xFFCAA3FF, 0xFF6F3EC2, 0xFFDFC7FF, 0xFF38245E, 0xFF6B5394)
    AppThemeMode.PURE -> palette(0xFF181018, 0x942A1E2C, 0xFFD66A9E, 0xFFF5A3CA, 0xFF993E6A, 0xFFFFC7E2, 0xFF4A2B3F, 0xFF7F5872)
    AppThemeMode.TACTICAL -> palette(0xFF0F0E1C, 0x941C1830, 0xFFE04156, 0xFFFF7588, 0xFF9E1F30, 0xFFFFABB7, 0xFF36243D, 0xFF664B6B)
    AppThemeMode.TSARITSA -> palette(0xFF0A1228, 0x94142246, 0xFF4EA8FF, 0xFF85C8FF, 0xFF2170C4, 0xFFB0DCFF, 0xFF1E396E, 0xFF4D6EA8)
    AppThemeMode.BLACKCRIMSON -> palette(0xFF18070D, 0x942C0C18, 0xFFE02446, 0xFFFF5C78, 0xFF9E112B, 0xFFFFA1B2, 0xFF4F1222, 0xFF8A3248)
    AppThemeMode.GOTHICNUN -> palette(0xFF140A18, 0x9424122C, 0xFFB460E8, 0xFFD994FF, 0xFF7D2EB0, 0xFFE8BDFF, 0xFF3E1E4F, 0xFF724885)
    AppThemeMode.OFFICELADY -> palette(0xFF120E16, 0x94221A28, 0xFF9F84D6, 0xFFC5B0F2, 0xFF6D52A6, 0xFFDBCFFA, 0xFF382C47, 0xFF6B5A80)
    AppThemeMode.OFFICETEMP -> palette(0xFF181014, 0x942A1A20, 0xFFD95B82, 0xFFFF91B2, 0xFF993052, 0xFFFFBBD0, 0xFF4A2533, 0xFF825064)
    AppThemeMode.WINTERQUEEN -> palette(0xFF0E1526, 0x941C2844, 0xFF66B8F5, 0xFF9BD9FF, 0xFF327EB8, 0xFFC2E7FF, 0xFF243B63, 0xFF5573A1)
    AppThemeMode.CRIMSON -> palette(0xFF1C090F, 0x9430101A, 0xFFE63956, 0xFFFF7087, 0xFFA31830, 0xFFFFA6B5, 0xFF541826, 0xFF8F3E50)
    AppThemeMode.FATAL -> palette(0xFF1A080E, 0x942C0C16, 0xFFE0A938, 0xFFFFCC66, 0xFFA67314, 0xFFFFDF99, 0xFF4D1A22, 0xFF8F653D)
    AppThemeMode.NOCTURNAL -> palette(0xFF12091C, 0x94201030, 0xFFA84DFF, 0xFFCD8AFF, 0xFF7122C2, 0xFFE2B8FF, 0xFF3B1A54, 0xFF6D408F)
    AppThemeMode.SEDUCTIVE -> palette(0xFF180C12, 0x942C1620, 0xFFE6538A, 0xFFFF88B5, 0xFFA32959, 0xFFFFB5D1, 0xFF4D2134, 0xFF854B65)
    AppThemeMode.SHADOW -> palette(0xFF0F0814, 0x941C1024, 0xFF8F52E6, 0xFFB888FF, 0xFF5D26AD, 0xFFD4B5FF, 0xFF2E1A42, 0xFF5E417A)
    // 11 new Theme v4 tilt-in themes
    AppThemeMode.BUNNYGIRL -> palette(0xFF160814, 0x942A1228, 0xFFE6399B, 0xFFFF75BF, 0xFFA31D6B, 0xFFFFB0DA, 0xFF4F1738, 0xFF8C3B69)
    AppThemeMode.DARKDEVIL -> palette(0xFF18060B, 0x942C0E16, 0xFFE62646, 0xFFFF5C77, 0xFFA31229, 0xFFFFA3B2, 0xFF521222, 0xFF8C3246)
    AppThemeMode.DARKFANTASY -> palette(0xFF10091A, 0x94201230, 0xFF9C4DF5, 0xFFC88BFF, 0xFF6B24BD, 0xFFE0BFFF, 0xFF391C57, 0xFF6E4396)
    AppThemeMode.DARKSORCERESS -> palette(0xFF12081F, 0x94241038, 0xFFB34BFF, 0xFFD78FFF, 0xFF7A22BA, 0xFFE6BEFF, 0xFF3E185C, 0xFF734299)
    AppThemeMode.GYARU -> palette(0xFF1A0E16, 0x94301826, 0xFFFF4DA6, 0xFFFF88C2, 0xFFB82470, 0xFFFFC0DF, 0xFF592241, 0xFF944C73)
    AppThemeMode.HEAVENLYANGEL -> palette(0xFF121222, 0x9422223D, 0xFFE8BE5A, 0xFFFFDD88, 0xFFB0892A, 0xFFFFEAB0, 0xFF3F385E, 0xFF7D709E)
    AppThemeMode.MEDIEVALFANTASY -> palette(0xFF140E16, 0x94261B29, 0xFFD4933F, 0xFFFFC570, 0xFF99621C, 0xFFFFDCA3, 0xFF472C33, 0xFF855E4B)
    AppThemeMode.REMIELLEANGEL -> palette(0xFF140E22, 0x94261C3E, 0xFFC48AFF, 0xFFE2BEFF, 0xFF8749CC, 0xFFEFDAFF, 0xFF402A63, 0xFF785BA1)
    AppThemeMode.ROYALQUEEN -> palette(0xFF180A16, 0x942C1226, 0xFFE0A443, 0xFFFFCE7A, 0xFFA6701B, 0xFFFFE2AB, 0xFF4F1D3A, 0xFF8C5D4F)
    AppThemeMode.TAMAMO -> palette(0xFF1A0B10, 0x9430141C, 0xFFE6455E, 0xFFFF7A90, 0xFFA61E36, 0xFFFFB0BD, 0xFF571E2E, 0xFF944457)
    AppThemeMode.YUKIONNA -> palette(0xFF0C1526, 0x94182842, 0xFF66C2FF, 0xFF9EDAFF, 0xFF2B82BD, 0xFFC7EAFF, 0xFF203D63, 0xFF4E78A3)
}

val LocalAppPalette = staticCompositionLocalOf { DefaultThemePalette }
