package com.example

import com.example.data.settings.CustomThemeStore
import com.example.data.settings.CustomThemeStore.ImportResult
import com.example.data.settings.CustomThemeStore.NamedImageInput
import com.example.data.settings.CustomThemeStore.Slot
import com.example.data.settings.CustomThemeStore.StageResult
import com.example.data.settings.HomeThemeAssetResponder
import com.example.data.settings.ThemeGenreClassifier
import com.example.ui.components.DrawerDestination
import com.example.ui.components.DrawerLayoutConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CustomThemeStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun fakePngBytes(tag: Byte): ByteArray = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        0x00, 0x00, 0x00, 0x0D, 0x49, 0x48, 0x44, 0x52, tag,
    )

    private fun buildZipBytes(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, data) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun `zip import succeeds with all 6 valid pngs inside subfolder`() {
        val root = tempFolder.newFolder("custom_themes_ok")
        val entries = Slot.entries.mapIndexed { idx, slot ->
            "Tema Baru/${slot.expectedFileName}" to fakePngBytes((idx + 1).toByte())
        }
        val zipBytes = buildZipBytes(entries)

        val result = CustomThemeStore.importFromZip(
            root = root,
            displayName = "Tema Baru!",
            zipStream = ByteArrayInputStream(zipBytes),
        )

        assertTrue("Expected success, got $result", result is ImportResult.Success)
        val pack = (result as ImportResult.Success).pack
        assertEquals("tema_baru", pack.slug)
        assertEquals("Tema Baru!", pack.name)
        assertEquals(1, CustomThemeStore.listPacks(root).size)
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_BG_HOME))
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_DRAWER))
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_HERO_1))
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_HERO_2))
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_CARD_1))
        assertNotNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_CARD_2))
    }

    @Test
    fun `zip import rejects path traversal entries`() {
        val root = tempFolder.newFolder("custom_themes_traversal")
        val entries = Slot.entries.mapIndexed { idx, slot ->
            slot.expectedFileName to fakePngBytes((idx + 1).toByte())
        } + ("../../evil.png" to fakePngBytes(99))
        val zipBytes = buildZipBytes(entries)

        val result = CustomThemeStore.importFromZip(
            root = root,
            displayName = "EvilPack",
            zipStream = ByteArrayInputStream(zipBytes),
        )

        assertTrue(result is ImportResult.Failure)
        val failure = result as ImportResult.Failure
        assertTrue(failure.rejectedPaths.contains("../../evil.png"))
        assertTrue(CustomThemeStore.listPacks(root).isEmpty())
    }

    @Test
    fun `zip import rejects missing misnamed and corrupt files`() {
        val root = tempFolder.newFolder("custom_themes_invalid")
        val entries = listOf(
            Slot.ALL.expectedFileName to fakePngBytes(1),
            Slot.NAV.expectedFileName to "not an image at all".toByteArray(),
            "random_wrong_name.png" to fakePngBytes(2),
        )
        val zipBytes = buildZipBytes(entries)

        val result = CustomThemeStore.importFromZip(
            root = root,
            displayName = "BrokenPack",
            zipStream = ByteArrayInputStream(zipBytes),
        )

        assertTrue(result is ImportResult.Failure)
        val failure = result as ImportResult.Failure
        assertTrue(failure.missingFiles.contains(Slot.HERO_1.expectedFileName))
        assertTrue(failure.corruptFiles.contains(Slot.NAV.expectedFileName))
        assertTrue(failure.invalidFiles.contains("random_wrong_name.png"))
        assertTrue(CustomThemeStore.listPacks(root).isEmpty())
    }

    @Test
    fun `individual 6 image import succeeds and detects mime type`() {
        val root = tempFolder.newFolder("custom_themes_images")
        val sources = Slot.entries.mapIndexed { idx, slot ->
            NamedImageInput(
                fileName = slot.expectedFileName,
                openStream = { ByteArrayInputStream(fakePngBytes((idx + 10).toByte())) },
            )
        }

        val result = CustomThemeStore.importFromImages(root, "Koleksi 6", sources)
        assertTrue(result is ImportResult.Success)
        val pack = (result as ImportResult.Success).pack
        val bgFile = CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_BG_HOME)
        assertNotNull(bgFile)
        assertEquals("image/png", CustomThemeStore.detectMimeType(bgFile!!))
        assertNull(CustomThemeStore.resolveSlotFile(root, pack.slug, HomeThemeAssetResponder.SLOT_THEME_CARD))
    }

    @Test
    fun `slot matching normalizes case and extra whitespace`() {
        assertEquals(Slot.ALL, Slot.matchByFileName("folder/  semua   MENU.PNG "))
        assertEquals(Slot.HERO_2, Slot.matchByFileName("Kartu diatas hitung mundur 2.png"))
        assertEquals(Slot.ALL, Slot.bySlotKey("bg-security"))
        assertEquals(Slot.ALL, Slot.bySlotKey("bg-statistik"))
        assertEquals(Slot.ALL, Slot.bySlotKey("bg-roleplay"))
        assertEquals(Slot.ALL, Slot.bySlotKey("bg-github"))
        assertEquals(Slot.NAV, Slot.bySlotKey(HomeThemeAssetResponder.SLOT_DRAWER))
    }

    @Test
    fun `drawer destination maps themebuild to theme_build route`() {
        assertEquals(DrawerDestination.THEME_BUILD, DrawerDestination.fromMenuId("themebuild"))
        assertEquals(DrawerDestination.THEME_BUILD, DrawerDestination.fromMenuId("theme_build"))
        assertEquals(DrawerDestination.THEME_BUILD, DrawerDestination.fromMenuId("Theme Build"))
        assertEquals(Routes.THEME_BUILD, DrawerLayoutConfig.routeForDestination(DrawerDestination.THEME_BUILD))
        assertEquals(DrawerDestination.THEME_BUILD.key, DrawerDestination.activeMenuIdForRoute(Routes.THEME_BUILD))
    }

    @Test
    fun `navigation drawer html removes themebuild entry and keeps theme`() {
        val candidates = listOf(
            File("src/main/assets/menu/navigation_drawer.html"),
            File("app/src/main/assets/menu/navigation_drawer.html"),
        )
        val drawerFile = candidates.firstOrNull { it.isFile }
        assertNotNull("navigation_drawer.html not found", drawerFile)
        val html = drawerFile!!.readText(Charsets.UTF_8)
        assertTrue("Missing id:'theme' entry", html.contains("id:'theme'"))
        assertFalse("themebuild entry must be removed", html.contains("themebuild", ignoreCase = true))
        assertFalse("Theme Build label must be removed", html.contains("Theme Build", ignoreCase = true))
        assertFalse("theme_build.html target must be removed", html.contains("theme_build.html", ignoreCase = true))
        assertTrue("folder icon must be kept for other menus", html.contains("icon:'folder'"))
        assertFalse("Old minimal theme popup must not overwrite v2 drawer", html.contains("function showThemes()"))
    }

    @Test
    fun `custom mode id helpers validate slugs and reject traversal`() {
        assertTrue(CustomThemeStore.isCustomModeId("custom:tema_malam"))
        assertFalse(CustomThemeStore.isCustomModeId("normal"))
        assertEquals("tema_malam", CustomThemeStore.extractCustomSlug("custom:tema_malam"))
        assertEquals("tema-1", CustomThemeStore.extractCustomSlug("CUSTOM:Tema-1"))
        assertNull(CustomThemeStore.extractCustomSlug("custom:../evil"))
        assertNull(CustomThemeStore.extractCustomSlug("custom:a/b"))
        assertNull(CustomThemeStore.extractCustomSlug("custom:"))
        assertEquals("custom:tema_malam", CustomThemeStore.customModeIdFor("tema_malam"))
    }

    @Test
    fun `toThemeListJson encodes custom packs safely with escaped quotes`() {
        val root = tempFolder.newFolder("custom_themes_json")
        val entries = Slot.entries.mapIndexed { idx, slot ->
            slot.expectedFileName to fakePngBytes((idx + 20).toByte())
        }
        val result = CustomThemeStore.importFromZip(
            root = root,
            displayName = "Tema \"Spesial\"",
            zipStream = ByteArrayInputStream(buildZipBytes(entries)),
        )
        assertTrue(result is ImportResult.Success)
        val json = CustomThemeStore.toThemeListJson(root)
        assertTrue(json.contains("\"slug\":\"tema_spesial\""))
        assertTrue(json.contains("\"name\":\"Tema \\\"Spesial\\\"\""))
        assertTrue(json.contains("/home-theme/custom/tema_spesial/card?v="))
        assertTrue(json.contains("/home-theme/custom/tema_spesial/bg?v="))
        assertNull(CustomThemeStore.resolveSlotFile(root, "../tema_spesial", HomeThemeAssetResponder.SLOT_BG_HOME))
    }

    @Test
    fun `theme html uses 52 real themes with no Kustom genre`() {
        val candidates = listOf(
            File("src/main/assets/menu/theme.html"),
            File("app/src/main/assets/menu/theme.html"),
        )
        val themeFile = candidates.firstOrNull { it.isFile }
        assertNotNull("theme.html not found", themeFile)
        val html = themeFile!!.readText(Charsets.UTF_8)
        assertTrue(html.contains("Android.setThemeAndExit(m)"))
        assertTrue(html.contains("Android.onThemeSelected(m)"))
        assertTrue(html.contains("Android.openDrawer()"))
        assertTrue(html.contains("""id="jml""""))
        assertFalse("theme.html must not contain Kustom genre", html.contains("\"Kustom\""))
        assertFalse("theme.html must not contain data-g Kustom", html.contains("'Kustom'"))
    }

    @Test
    fun `genre classifier supports all 19 genres aliases and rejects Kustom`() {
        assertEquals(19, ThemeGenreClassifier.SUPPORTED_GENRES.size)
        assertFalse(ThemeGenreClassifier.SUPPORTED_GENRES.contains("Kustom"))
        ThemeGenreClassifier.SUPPORTED_GENRES.forEach { genre ->
            assertEquals(genre, ThemeGenreClassifier.normalizeGenre(genre))
            assertEquals(genre, ThemeGenreClassifier.normalizeGenre("  ${genre.lowercase()}  "))
        }
        assertNull(ThemeGenreClassifier.normalizeGenre("Kustom"))
        assertNull(ThemeGenreClassifier.normalizeGenre("custom"))
        assertNull(ThemeGenreClassifier.normalizeGenre(""))
        assertEquals("Romantis", ThemeGenreClassifier.normalizeGenre("wedding dress"))
        assertEquals("Tradisional", ThemeGenreClassifier.normalizeGenre("yukata"))
        assertEquals("Pantai", ThemeGenreClassifier.normalizeGenre("bikini"))
        assertEquals("Medis", ThemeGenreClassifier.normalizeGenre("nurse"))

        val fenced = """
            ```json
            {"genre":"Gothic","reason":"Nuansa hitam gelap dan ornamen salib."}
            ```
        """.trimIndent()
        val parsed = ThemeGenreClassifier.parseGenreResponse(fenced)
        assertNotNull(parsed)
        assertEquals("Gothic", parsed!!.genre)
        assertEquals("Nuansa hitam gelap dan ornamen salib.", parsed.reason)
        assertNull(ThemeGenreClassifier.parseGenreResponse("""{"genre":"Kustom","reason":"invalid"}"""))
    }

    @Test
    fun `stage and commit stores card sheet and real genre and clears preview stage`() {
        val root = tempFolder.newFolder("custom_themes_stage_commit")
        val entries = Slot.entries.mapIndexed { idx, slot ->
            slot.expectedFileName to fakePngBytes((idx + 30).toByte())
        }
        val stageResult = CustomThemeStore.stageFromZip(
            root = root,
            suggestedName = "Biarawati Malam",
            zipStream = ByteArrayInputStream(buildZipBytes(entries)),
        )
        assertTrue("Expected stage success, got $stageResult", stageResult is StageResult.Success)
        assertTrue("List must stay empty before commit", CustomThemeStore.listPacks(root).isEmpty())
        assertNotNull(CustomThemeStore.resolveStagedSlotFile(root, HomeThemeAssetResponder.SLOT_BG_HOME))
        assertNotNull(CustomThemeStore.resolveStagedSlotFile(root, HomeThemeAssetResponder.SLOT_DRAWER))

        val rejected = CustomThemeStore.commitStagedPack(
            root = root,
            displayName = "Biarawati Malam",
            genre = "Kustom",
            cardSheetStream = ByteArrayInputStream(fakePngBytes(99)),
        )
        assertTrue("Commit must reject Kustom genre", rejected is ImportResult.Failure)

        val committed = CustomThemeStore.commitStagedPack(
            root = root,
            displayName = "Biarawati Malam",
            genre = "Gothic",
            cardSheetStream = ByteArrayInputStream(fakePngBytes(99)),
        )
        assertTrue("Expected commit success, got $committed", committed is ImportResult.Success)
        val pack = (committed as ImportResult.Success).pack
        assertEquals("Gothic", pack.genre)
        assertEquals("Biarawati Malam", pack.name)
        assertTrue(pack.cardSheetFile.isFile && pack.cardSheetFile.name == "card_sheet.img")
        assertNull("Preview stage should be cleaned after commit", CustomThemeStore.resolveStagedSlotFile(root, HomeThemeAssetResponder.SLOT_BG_HOME))

        val json = CustomThemeStore.toThemeListJson(root)
        assertTrue(json.contains("\"genre\":\"Gothic\""))
        assertFalse(json.contains("\"Kustom\""))
    }

    @Test
    fun `theme build preview uses real html assets and no leftover kustom user copy`() {
        fun locate(rel: String): File {
            return File(rel).takeIf { it.isFile }
                ?: File("app/$rel").takeIf { it.isFile }
                ?: error("File not found: $rel")
        }

        val dialogs = locate("src/main/java/com/example/ui/screens/ThemeBuildDialogs.kt").readText(Charsets.UTF_8)
        assertTrue(dialogs.contains("file:///android_asset/menu/home.html?theme=normal"))
        assertTrue(dialogs.contains("file:///android_asset/menu/navigation_drawer.html?theme=normal&embed=1"))
        assertTrue(dialogs.contains("tryInterceptAsPreview"))

        val host = locate("src/main/java/com/example/ui/components/MenuWebViewHost.kt").readText(Charsets.UTF_8)
        assertFalse(host.contains("Tema kustom"))
        assertFalse(host.contains("tema kustom"))

        val drawer = locate("src/main/java/com/example/ui/components/NavigationDrawerSheet.kt").readText(Charsets.UTF_8)
        assertTrue(drawer.contains("CustomThemeStore.isCustomModeId(rawMode)"))
        assertFalse(drawer.contains("Tema kustom"))
        assertFalse(drawer.contains("tema kustom"))

        val screen = locate("src/main/java/com/example/ui/screens/ThemeBuildScreen.kt").readText(Charsets.UTF_8)
        assertFalse(screen.contains("Tema kustom"))

        val strings = locate("src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertFalse(strings.contains("Kustom"))
    }
}
