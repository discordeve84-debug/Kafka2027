package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.settings.LastUsedMenu

val CrimsonTextFontFamily = FontFamily(
    Font(R.font.crimson_text, FontWeight.Normal),
    Font(R.font.crimson_text, FontWeight.Bold),
)

val DmSansFontFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
)

object HomeIcons {
    private val strokeBrush = SolidColor(Color.White)

    private fun strokeIcon(
        name: String,
        paths: List<String>,
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    stroke = strokeBrush,
                    strokeLineWidth = 1.9f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }

    val Chat: ImageVector by lazy {
        strokeIcon(
            "HomeChat",
            listOf(
                "M12 3.5c-5 0-9 3.4-9 7.8 0 2.3 1.1 4.3 3 5.7L5 21l4.6-2.1c.8.1 1.6.2 2.4.2 5 0 9-3.5 9-7.8S17 3.5 12 3.5Z",
                "M8 11.5h.01M12 11.5h.01M16 11.5h.01",
            ),
        )
    }

    val Personality: ImageVector by lazy {
        strokeIcon(
            "HomePersonality",
            listOf(
                "M12 20.5C4 15.5 2.5 11 4 7.5c2-4 6.5-3.5 8 0 1.5-3.5 6-4 8 0 1.5 3.5 0 8-8 13Z",
                "M9 10h.01M15 10h.01M9.5 13.5q2.5 2 5 0",
            ),
        )
    }

    val Roleplay: ImageVector by lazy {
        strokeIcon(
            "HomeRoleplay",
            listOf(
                "M4 5.5h16v6a8 8 0 0 1-16 0Z",
                "M8.5 10h.1M15.4 10h.1M9 13.8c1.8 1.6 4.2 1.6 6 0",
            ),
        )
    }

    val Statistik: ImageVector by lazy {
        strokeIcon(
            "HomeStatistik",
            listOf("M4 21V12h3.5v9M10.3 21V4h3.4v17M16.5 21V9H20v12"),
        )
    }

    val Security: ImageVector by lazy {
        strokeIcon(
            "HomeSecurity",
            listOf(
                "M12 2.5 20 5.5c0 8-3 13-8 16-5-3-8-8-8-16Z",
                "m8.5 11.5 2.5 2.5 4.5-5",
            ),
        )
    }

    val Folder: ImageVector by lazy {
        strokeIcon(
            "HomeFolder",
            listOf("M3 6.5a2 2 0 0 1 2-2h4.5l2 2.5H19a2 2 0 0 1 2 2v8.5a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"),
        )
    }

    val Dashboard: ImageVector by lazy {
        strokeIcon(
            "HomeDashboard",
            listOf(
                // 4 rounded rects: (3,3,8,10 rx=1.5), (13,3,8,6 rx=1.5), (13,11,8,10 rx=1.5), (3,15,8,6 rx=1.5)
                "M4.5 3h5A1.5 1.5 0 0 1 11 4.5v7A1.5 1.5 0 0 1 9.5 13h-5A1.5 1.5 0 0 1 3 11.5v-7A1.5 1.5 0 0 1 4.5 3Z",
                "M14.5 3h5A1.5 1.5 0 0 1 21 4.5v3A1.5 1.5 0 0 1 19.5 9h-5A1.5 1.5 0 0 1 13 7.5v-3A1.5 1.5 0 0 1 14.5 3Z",
                "M14.5 11h5A1.5 1.5 0 0 1 21 12.5v7A1.5 1.5 0 0 1 19.5 21h-5A1.5 1.5 0 0 1 13 19.5v-7A1.5 1.5 0 0 1 14.5 11Z",
                "M4.5 15h5A1.5 1.5 0 0 1 11 16.5v3A1.5 1.5 0 0 1 9.5 21h-5A1.5 1.5 0 0 1 3 19.5v-3A1.5 1.5 0 0 1 4.5 15Z",
            ),
        )
    }

    val Kode: ImageVector by lazy {
        strokeIcon(
            "HomeKode",
            listOf("m8 7-5 5 5 5M16 7l5 5-5 5M14 4l-4 16"),
        )
    }

    val Pengaturan: ImageVector by lazy {
        strokeIcon(
            "HomePengaturan",
            listOf(
                "M12 8.8a3.2 3.2 0 1 0 0 6.4 3.2 3.2 0 1 0 0-6.4Z",
                "M10.3 2.5h3.4l.5 2.7 2 .9 2.3-1.6 2.4 2.4-1.6 2.3.9 2 2.7.5v.6l-.1 2.8-2.7.5-.8 2 1.6 2.3-2.4 2.4-2.3-1.6-2 .8-.5 2.7h-3.4l-.5-2.7-2-.8-2.3 1.6-2.4-2.4 1.6-2.3-.9-2-2.7-.5v-3.4l2.7-.5.9-2-1.6-2.3 2.4-2.4 2.3 1.6 2-.9Z",
            ),
        )
    }

    val Ultah: ImageVector by lazy {
        strokeIcon(
            "HomeUltah",
            listOf(
                "M4 21v-8h16v8ZM3 21h18M4 16q2 2 4 0t4 0 4 0 4 0M8 13V9M12 13V9M16 13V9M8 5v1M12 5v1M16 5v1",
            ),
        )
    }

    val TahunBaru: ImageVector by lazy {
        strokeIcon(
            "HomeTahunBaru",
            listOf(
                "M12 3v5M12 16v5M3 12h5M16 12h5M5.5 5.5 9 9M15 15l3.5 3.5M18.5 5.5 15 9M9 15l-3.5 3.5",
            ),
        )
    }

    val Atur: ImageVector by lazy {
        strokeIcon(
            "HomeAtur",
            listOf("M4 20h4L19 9l-4-4L4 16ZM13.5 6.5l4 4"),
        )
    }

    val Panah: ImageVector by lazy {
        strokeIcon(
            "HomePanah",
            listOf("m9 5 7 7-7 7"),
        )
    }

    val Theme: ImageVector by lazy {
        strokeIcon(
            "HomeTheme",
            listOf(
                "M12 3a9 9 0 1 0 0 18c1.1 0 1.8-.8 1.8-1.7 0-.5-.2-.9-.5-1.2-.3-.3-.5-.7-.5-1.2 0-1 .8-1.7 1.8-1.7H16a5 5 0 0 0 5-5c0-4-4-7.2-9-7.2Z",
                "M7.5 11h.1M10 7.5h.1M14 7.5h.1",
            ),
        )
    }

    fun forMenu(menu: LastUsedMenu): ImageVector = when (menu) {
        LastUsedMenu.CHAT -> Chat
        LastUsedMenu.PERSONALITY -> Personality
        LastUsedMenu.ROLEPLAY -> Roleplay
        LastUsedMenu.STATS -> Statistik
        LastUsedMenu.ROLEPLAY_STATS -> Statistik
        LastUsedMenu.SECURITY -> Security
        LastUsedMenu.THEME -> Theme
        LastUsedMenu.HERMES -> Folder
        LastUsedMenu.DASHBOARD -> Dashboard
        LastUsedMenu.OPENCODE -> Kode
        LastUsedMenu.SETTINGS -> Pengaturan
    }
}
