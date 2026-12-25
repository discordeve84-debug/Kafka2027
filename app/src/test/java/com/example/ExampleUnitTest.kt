package com.example

import com.example.data.files.HermesFileCategory
import com.example.data.files.HermesFileRepository
import com.example.data.network.NineRouterApiClient
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun classifyHermesFilesCorrectly() {
        assertEquals(HermesFileCategory.TEXT, HermesFileRepository.classifyFile("laporan.txt", "text/plain", false))
        assertEquals(HermesFileCategory.TEXT, HermesFileRepository.classifyFile("script.py", "", false))
        assertEquals(HermesFileCategory.TEXT, HermesFileRepository.classifyFile("Main.kt", "", false))
        assertEquals(HermesFileCategory.IMAGE, HermesFileRepository.classifyFile("foto.png", "image/png", false))
        assertEquals(HermesFileCategory.IMAGE, HermesFileRepository.classifyFile("gambar.webp", "", false))
        assertEquals(HermesFileCategory.PDF, HermesFileRepository.classifyFile("dokumen.pdf", "application/pdf", false))
        assertEquals(HermesFileCategory.UNSUPPORTED, HermesFileRepository.classifyFile("arsip.zip", "application/zip", false))
        assertEquals(HermesFileCategory.UNSUPPORTED, HermesFileRepository.classifyFile("tabel.xlsx", "", false))
        assertEquals(HermesFileCategory.FOLDER, HermesFileRepository.classifyFile("Subfolder", "", true))
    }

    @Test
    fun normalizeBaseUrlTrimsTrailingSlash() {
        assertEquals(
            "http://127.0.0.1:20128/v1",
            NineRouterApiClient.normalizeBaseUrl("  http://127.0.0.1:20128/v1/ "),
        )
        assertEquals(
            "http://127.0.0.1:20128/v1",
            NineRouterApiClient.normalizeBaseUrl("localhost:20128"),
        )
        assertEquals(
            "http://127.0.0.1:20128/v1",
            NineRouterApiClient.normalizeBaseUrl("http://localhost:20128/v1/"),
        )
    }

    @Test
    fun parseAndNormalizeEndpointAndDashboardUrlFollowsV382Rules() {
        val fromLocalhost = NineRouterApiClient.parseAndNormalizeEndpoint("  localhost:20128 ")
        assertEquals("http://127.0.0.1:20128/v1", fromLocalhost?.endpoint)
        assertEquals("http://127.0.0.1:20128/dashboard", fromLocalhost?.dashboardUrl)

        val fromHostNoV1 = NineRouterApiClient.parseAndNormalizeEndpoint("http://127.0.0.1:20128/")
        assertEquals("http://127.0.0.1:20128/v1", fromHostNoV1?.endpoint)
        assertEquals("http://127.0.0.1:20128/dashboard", fromHostNoV1?.dashboardUrl)

        val fromHttpsCustomPath = NineRouterApiClient.parseAndNormalizeEndpoint("https://ai.example.com/proxy/v1/")
        assertEquals("https://ai.example.com/proxy/v1", fromHttpsCustomPath?.endpoint)
        assertEquals("https://ai.example.com/proxy/dashboard", fromHttpsCustomPath?.dashboardUrl)

        assertEquals(null, NineRouterApiClient.parseAndNormalizeEndpoint(""))
        assertEquals(null, NineRouterApiClient.parseAndNormalizeEndpoint("ftp://127.0.0.1:20128/v1"))
        assertEquals(null, NineRouterApiClient.parseAndNormalizeEndpoint("javascript:alert(1)"))
        assertEquals(null, NineRouterApiClient.parseAndNormalizeEndpoint("http://user:pass@127.0.0.1:20128/v1"))
    }

    @Test
    fun probeEndpointForDashboardHandles200And401And500AndUnreachable() {
        val client = NineRouterApiClient()
        kotlinx.coroutines.runBlocking {
            // 200 OK
            java.net.ServerSocket(0).use { server ->
                val port = server.localPort
                val thread = Thread {
                    server.accept().use { sock ->
                        val reader = sock.getInputStream().bufferedReader()
                        var authHeader = ""
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            if (line.startsWith("Authorization:", ignoreCase = true)) {
                                authHeader = line
                            }
                        }
                        val body = """{"data":[{"id":"m1"}]}"""
                        val resp = "HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
                        sock.getOutputStream().write(resp.toByteArray())
                        sock.getOutputStream().flush()
                        assertEquals(true, authHeader.contains("Bearer secret-key"))
                    }
                }
                thread.start()
                val res = client.probeEndpointForDashboard("http://127.0.0.1:$port/v1", "secret-key", timeoutMs = 2000L)
                thread.join(2000L)
                assertEquals(com.example.data.network.DashboardEndpointProbeResult.Ok, res)
            }

            // 401 Unauthorized
            java.net.ServerSocket(0).use { server ->
                val port = server.localPort
                val thread = Thread {
                    server.accept().use { sock ->
                        val reader = sock.getInputStream().bufferedReader()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val resp = "HTTP/1.1 401 Unauthorized\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        sock.getOutputStream().write(resp.toByteArray())
                        sock.getOutputStream().flush()
                    }
                }
                thread.start()
                val res = client.probeEndpointForDashboard("http://127.0.0.1:$port/v1", "bad-key", timeoutMs = 2000L)
                thread.join(2000L)
                assertEquals(com.example.data.network.DashboardEndpointProbeResult.Unauthorized(401), res)
            }

            // 404 Wrong endpoint
            java.net.ServerSocket(0).use { server ->
                val port = server.localPort
                val thread = Thread {
                    server.accept().use { sock ->
                        val reader = sock.getInputStream().bufferedReader()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                        }
                        val resp = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                        sock.getOutputStream().write(resp.toByteArray())
                        sock.getOutputStream().flush()
                    }
                }
                thread.start()
                val res = client.probeEndpointForDashboard("http://127.0.0.1:$port/v1", "", timeoutMs = 2000L)
                thread.join(2000L)
                assertEquals(com.example.data.network.DashboardEndpointProbeResult.WrongEndpoint(404), res)
            }

            // Unreachable closed port
            val closedPort = java.net.ServerSocket(0).use { it.localPort }
            val unreachable = client.probeEndpointForDashboard("http://127.0.0.1:$closedPort/v1", "", timeoutMs = 1500L)
            assertEquals(com.example.data.network.DashboardEndpointProbeResult.Unreachable, unreachable)
        }
    }

    @Test
    fun formatFileSizeReadable() {
        assertEquals("512 B", HermesFileRepository.formatFileSize(512L))
        assertEquals("2.0 KB", HermesFileRepository.formatFileSize(2048L))
    }

    @Test
    fun kafkaModelSheetAssetsMapped() {
        assertEquals(6, com.example.data.model.KafkaModelSheet.expressions.size)
        assertEquals(4, com.example.data.model.KafkaModelSheet.poses.size)
        assertEquals(
            com.example.data.model.KafkaModelSheet.expressions.first().drawableRes,
            com.example.data.model.KafkaModelSheet.expressionDrawable("calm"),
        )
    }

    @Test
    fun termuxAndBrowserConstantsMatchSpec() {
        assertEquals("com.termux", com.example.termux.TermuxController.TERMUX_PACKAGE)
        assertEquals("com.termux.app.RunCommandService", com.example.termux.TermuxController.TERMUX_RUN_COMMAND_SERVICE)
        assertEquals("com.termux.RUN_COMMAND", com.example.termux.TermuxController.ACTION_RUN_COMMAND)
        assertEquals("/data/data/com.termux/files/usr/bin/ai", com.example.termux.TermuxController.AI_COMMAND_PATH)
        assertEquals("/data/data/com.termux/files/home", com.example.termux.TermuxController.TERMUX_WORKDIR)
        assertEquals("2", com.example.termux.TermuxController.ARG_START)
        assertEquals("3", com.example.termux.TermuxController.ARG_STOP)
        assertEquals("com.android.chrome", com.example.util.BrowserLauncher.CHROME_PACKAGE)
        assertEquals(
            "http://127.0.0.1:20128/dashboard",
            NineRouterApiClient.parseAndNormalizeEndpoint(com.example.data.settings.AppSettings.DEFAULT_SERVER_URL)?.dashboardUrl,
        )
        assertEquals("http://127.0.0.1:4096", com.example.data.settings.AppSettings.OPENCODE_URL)
    }

    @Test
    fun termuxLoggerRecordsAndClearsEntries() {
        com.example.termux.TermuxLogger.clear()
        com.example.termux.TermuxLogger.info("Termux", "Mengirim perintah 2")
        com.example.termux.TermuxLogger.error("Watchdog", "Server terputus")
        val logs = com.example.termux.TermuxLogger.logs.value
        assertEquals(2, logs.size)
        assertEquals(com.example.termux.TermuxLogLevel.INFO, logs[0].level)
        assertEquals(com.example.termux.TermuxLogLevel.ERROR, logs[1].level)
        com.example.termux.TermuxLogger.clear()
        assertEquals(0, com.example.termux.TermuxLogger.logs.value.size)
    }

    @Test
    fun estimateUsageFromCharsCalculatesQuarterLength() {
        val est = NineRouterApiClient.estimateUsageFromChars(promptChars = 16, completionChars = 8)
        assertEquals(4, est.promptTokens)
        assertEquals(2, est.completionTokens)
        assertEquals(6, est.totalTokens)
        assertEquals(true, est.isEstimated)
    }

    @Test
    fun tokenLimitBarClipRatioMatchesSpec() {
        assertEquals(1.0f, com.example.ui.components.TokenBarMath.computeRemainingRatio(0L, 100_000L), 0.0001f)
        assertEquals(0.5f, com.example.ui.components.TokenBarMath.computeRemainingRatio(50_000L, 100_000L), 0.0001f)
        assertEquals(0.0f, com.example.ui.components.TokenBarMath.computeRemainingRatio(120_000L, 100_000L), 0.0001f)

        assertEquals(1069f / 1200f, com.example.ui.components.TokenBarMath.computeVisibleRightRatio(1.0f), 0.0001f)
        assertEquals((251f + 409f) / 1200f, com.example.ui.components.TokenBarMath.computeVisibleRightRatio(0.5f), 0.0001f)
        assertEquals(251f / 1200f, com.example.ui.components.TokenBarMath.computeVisibleRightRatio(0.0f), 0.0001f)
        assertEquals(80, com.example.ui.components.TokenBarMath.computeUsedPercent(80_000L, 100_000L))
    }

    @Test
    fun statsCalculatorAggregatesHarianMingguanBulanan() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Jakarta")
        val cal = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.NOVEMBER, 29, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nov29_10am = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 29, 21, 30, 0)
        val nov29_2130 = cal.timeInMillis
        cal.set(2026, java.util.Calendar.NOVEMBER, 4, 14, 0, 0)
        val nov04_1400 = cal.timeInMillis

        val entries = listOf(
            com.example.data.local.TokenUsageEntity(1L, nov29_10am, "m1", 400, 400, 800, false),
            com.example.data.local.TokenUsageEntity(2L, nov29_2130, "m1", 1000, 600, 1600, false),
            com.example.data.local.TokenUsageEntity(3L, nov04_1400, "m1", 2000, 2000, 4000, true),
        )

        val dailyRange = com.example.data.local.TokenStatsCalculator.computePeriodRange(
            com.example.data.local.StatsPeriodTab.HARIAN,
            offset = 0,
            nowMs = nov29_10am,
            timeZone = tz,
        )
        val daily = com.example.data.local.TokenStatsCalculator.calculateStats(
            com.example.data.local.StatsPeriodTab.HARIAN,
            entries,
            dailyRange,
            tz,
        )
        assertEquals(8, daily.buckets.size)
        assertEquals(2400L, daily.totalTokens)
        assertEquals(300L, daily.averageTokens)
        assertEquals(1600L, daily.highestTokens)
        assertEquals("21.00", daily.highestLabel)

        val weeklyRange = com.example.data.local.TokenStatsCalculator.computePeriodRange(
            com.example.data.local.StatsPeriodTab.MINGGUAN,
            offset = 0,
            nowMs = nov29_10am,
            timeZone = tz,
        )
        val weekly = com.example.data.local.TokenStatsCalculator.calculateStats(
            com.example.data.local.StatsPeriodTab.MINGGUAN,
            entries,
            weeklyRange,
            tz,
        )
        assertEquals(7, weekly.buckets.size)
        assertEquals(2400L, weekly.totalTokens)
        assertEquals("Min", weekly.highestLabel)

        val monthlyRange = com.example.data.local.TokenStatsCalculator.computePeriodRange(
            com.example.data.local.StatsPeriodTab.BULANAN,
            offset = 0,
            nowMs = nov29_10am,
            timeZone = tz,
        )
        val monthly = com.example.data.local.TokenStatsCalculator.calculateStats(
            com.example.data.local.StatsPeriodTab.BULANAN,
            entries,
            monthlyRange,
            tz,
        )
        assertEquals(30, monthly.buckets.size)
        assertEquals(6400L, monthly.totalTokens)
        assertEquals(4000L, monthly.highestTokens)
        assertEquals("tgl 4", monthly.highestLabel)

        val emptyMonthly = com.example.data.local.TokenStatsCalculator.calculateStats(
            com.example.data.local.StatsPeriodTab.BULANAN,
            emptyList(),
            monthlyRange,
            tz,
        )
        assertEquals(false, emptyMonthly.hasAnyUsage)
        assertEquals(0L, emptyMonthly.totalTokens)
    }

    @Test
    fun termuxDocumentLabelsAndNotificationStatusFormatCorrectly() {
        assertEquals(
            "/data/data/com.termux/files/home/hermes",
            HermesFileRepository.formatDocumentIdLabel("/data/data/com.termux/files/home/hermes"),
        )
        assertEquals(
            "Documents/Notes",
            HermesFileRepository.formatDocumentIdLabel("primary:Documents/Notes"),
        )
        assertEquals(
            true,
            HermesFileRepository.isTermuxTreeUri("content://com.termux.documents/tree/%2Fdata%2Fdata%2Fcom.termux%2Ffiles%2Fhome"),
        )
        assertEquals(
            false,
            HermesFileRepository.isTermuxTreeUri("content://com.android.externalstorage.documents/tree/primary%3ADocuments"),
        )

        val (connTitle, connSub) = com.example.service.TermuxAiService.formatNotificationStatusText(
            com.example.service.BackgroundRouterStatus.Connected(4),
        )
        assertEquals("9Router terhubung • 4 model tersedia", connTitle)
        assertEquals("Terhubung", connSub)

        val (startTitle, startSub) = com.example.service.TermuxAiService.formatNotificationStatusText(
            com.example.service.BackgroundRouterStatus.Starting,
        )
        assertEquals("Menyalakan 9Router… menunggu koneksi", startTitle)
        assertEquals("Menyalakan", startSub)

        val (discTitle, discSub) = com.example.service.TermuxAiService.formatNotificationStatusText(
            com.example.service.BackgroundRouterStatus.Disconnected("timeout"),
        )
        assertEquals("9Router tidak terhubung • mencoba ulang", discTitle)
        assertEquals("Terputus", discSub)
    }

    @Test
    fun securityRulesAndReportWorkWithoutFakeAman() {
        val local = com.example.data.security.SecurityScanner.evaluateServerUrl("http://127.0.0.1:20128/v1")
        assertEquals(com.example.data.security.SecuritySeverity.AMAN, local.severity)
        val httpsRemote = com.example.data.security.SecurityScanner.evaluateServerUrl("https://api.contoh.id/v1")
        assertEquals(com.example.data.security.SecuritySeverity.WASPADA, httpsRemote.severity)
        val httpRemote = com.example.data.security.SecurityScanner.evaluateServerUrl("http://192.168.1.10:20128/v1")
        assertEquals(com.example.data.security.SecuritySeverity.BAHAYA, httpRemote.severity)

        assertEquals(
            com.example.data.settings.ApiKeyStorageAudit.EMPTY,
            com.example.data.settings.SettingsRepository.classifyRawApiKey(""),
        )
        assertEquals(
            com.example.data.settings.ApiKeyStorageAudit.ENCRYPTED_V1,
            com.example.data.settings.SettingsRepository.classifyRawApiKey("v1:abc123"),
        )
        assertEquals(
            com.example.data.settings.ApiKeyStorageAudit.PLAINTEXT,
            com.example.data.settings.SettingsRepository.classifyRawApiKey("sk-plaintext"),
        )

        val permAudit = com.example.data.security.SecurityScanner.evaluatePermissionsList(
            packageName = "com.aistudio.aisaya.kfkx9r",
            requestedPermissions = listOf(
                "android.permission.INTERNET",
                "com.aistudio.aisaya.kfkx9r.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
                "android.permission.CAMERA",
            ),
        )
        assertEquals(listOf("android.permission.CAMERA"), permAudit.unexpectedPermissions)

        val uncheckableResult = com.example.data.security.SecurityCheckResult(
            checkId = com.example.data.security.SecurityCheckId.ROUTER,
            severity = com.example.data.security.SecuritySeverity.TIDAK_BISA_DIPERIKSA,
            statusBadge = "Tidak bisa diperiksa",
            cardSubtitle = "Server mati",
            detailExplanation = "Server lokal mati",
            adviceProblem = "Server mati",
            adviceFix = "Nyalakan server",
        )
        val amanResult = com.example.data.security.SecurityCheckResult(
            checkId = com.example.data.security.SecurityCheckId.API_KEY,
            severity = com.example.data.security.SecuritySeverity.AMAN,
            statusBadge = "Aman",
            cardSubtitle = "Terenkripsi",
            detailExplanation = "Terenkripsi v1",
            adviceProblem = null,
            adviceFix = null,
        )
        val summary = com.example.data.security.SecurityScanner.summarizeScan(
            timestampMs = 1700000000000L,
            items = listOf(uncheckableResult, amanResult),
        )
        assertEquals(false, summary.overallTitle == "Aman")
        assertEquals(com.example.data.security.SecuritySeverity.TIDAK_BISA_DIPERIKSA, summary.overallSeverity)

        val report = summary.buildPlainTextReport("30 Nov 2026, 10:00")
        assertEquals(
            true,
            report.endsWith("Pemeriksaan ini hanya mencakup 5 hal di atas, bukan jaminan aplikasi bebas celah."),
        )
    }

    @Test
    fun browserLauncherAllowsOnlyHttpAndHttps() {
        assertEquals(true, com.example.util.BrowserLauncher.isSafeWebUrl("https://example.com/a"))
        assertEquals(true, com.example.util.BrowserLauncher.isSafeWebUrl("http://127.0.0.1:20128/dashboard"))
        assertEquals(false, com.example.util.BrowserLauncher.isSafeWebUrl("javascript:alert(1)"))
        assertEquals(false, com.example.util.BrowserLauncher.isSafeWebUrl("file:///etc/passwd"))
        assertEquals(false, com.example.util.BrowserLauncher.isSafeWebUrl(""))
    }

    @Test
    fun personalityPromptBuilderPlacesSingleSystemMessageFirstAndRespectsNormal() {
        val sampleConversation = listOf(
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Halo Kafka"),
            com.example.data.network.OutgoingChatMessage(role = "assistant", text = "Halo!"),
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Bantu aku cek kode ini"),
        )

        // Normal emits no persona prompt, and applyToMessages appends only Chat format rules
        assertEquals(
            null,
            com.example.data.personality.PersonalityPromptBuilder.buildSystemPrompt(
                com.example.data.personality.PersonalityTrait.NORMAL,
                com.example.data.personality.SpeechStyle.MANUSIA,
            ),
        )
        val normalOut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            com.example.data.personality.PersonalityTrait.NORMAL,
            com.example.data.personality.SpeechStyle.MANUSIA,
            sampleConversation,
        )
        assertEquals(4, normalOut.size)
        assertEquals(1, normalOut.count { it.role == "system" })
        assertEquals("system", normalOut[0].role)
        assertEquals(false, normalOut[0].text.contains("Kamu adalah Kafka"))
        assertEquals(
            true,
            normalOut[0].text.endsWith(
                com.example.data.personality.PersonalityPromptBuilder.PROMPT_CHAT_FORMAT_RULES,
            ),
        )

        // Selected trait puts ONE system message at index 0 with updated character instructions
        val tsundereHuman = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            com.example.data.personality.PersonalityTrait.TSUNDERE,
            com.example.data.personality.SpeechStyle.MANUSIA,
            sampleConversation,
        )
        assertEquals(4, tsundereHuman.size)
        assertEquals("system", tsundereHuman[0].role)
        assertEquals(1, tsundereHuman.count { it.role == "system" })
        assertEquals("user", tsundereHuman[1].role)

        val sysText = tsundereHuman[0].text
        assertEquals(true, sysText.contains("Sifatmu: Tsundere"))
        assertEquals(true, sysText.contains("Gaya bicara: bahasa Indonesia santai dan alami."))
        assertEquals(true, sysText.contains("Yandere boleh sangat obsesif, posesif, cemburu, dan dramatis."))
        assertEquals(true, sysText.contains("Sadodere boleh mengejek dan menggoda dengan tajam."))
        assertEquals(true, sysText.contains("Jangan membuat konten seksual eksplisit."))
        assertEquals(true, sysText.contains("Jika pengguna sedang sedih berat, dalam bahaya, atau membahas hal serius"))
        assertEquals(false, sysText.contains("Jangan mengancam"))
        assertEquals(false, sysText.contains("memeras perasaan"))

        // Changing trait or speech style changes the system message
        val tsundereRobot = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            com.example.data.personality.PersonalityTrait.TSUNDERE,
            com.example.data.personality.SpeechStyle.ROBOT,
            sampleConversation,
        )
        val deredereImut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            com.example.data.personality.PersonalityTrait.DEREDERE,
            com.example.data.personality.SpeechStyle.IMUT,
            sampleConversation,
        )
        assertEquals(false, tsundereHuman[0].text == tsundereRobot[0].text)
        assertEquals(false, tsundereRobot[0].text == deredereImut[0].text)

        // Pre-existing system context (e.g. Web Search) merges into the single index-0 system message
        val withWebContext = sampleConversation + com.example.data.network.OutgoingChatMessage(
            role = "system",
            text = "<DATA_HASIL_WEB index=\"1\">Contoh</DATA_HASIL_WEB>",
        )
        val mergedOut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            com.example.data.personality.PersonalityTrait.KUUDERE,
            com.example.data.personality.SpeechStyle.ROBOT,
            withWebContext,
        )
        assertEquals("system", mergedOut[0].role)
        assertEquals(1, mergedOut.count { it.role == "system" })
        assertEquals(true, mergedOut[0].text.contains("Sifatmu: Kuudere"))
        assertEquals(true, mergedOut[0].text.contains("<DATA_HASIL_WEB index=\"1\">"))

        // Token character count includes the injected system message
        val normalChars = NineRouterApiClient.countPromptCharacters(normalOut)
        val personalityChars = NineRouterApiClient.countPromptCharacters(tsundereHuman)
        assertEquals(true, personalityChars > normalChars)
    }

    @Test
    fun personalityTraitsHaveExpectedCountOrderDefaultsAndPreviews() {
        val traits = com.example.data.personality.PersonalityTrait.selectableTraits
        assertEquals(8, traits.size)
        assertEquals(
            listOf(
                com.example.data.personality.PersonalityTrait.DEREDERE,
                com.example.data.personality.PersonalityTrait.TSUNDERE,
                com.example.data.personality.PersonalityTrait.YANDERE,
                com.example.data.personality.PersonalityTrait.KUUDERE,
                com.example.data.personality.PersonalityTrait.DANDERE,
                com.example.data.personality.PersonalityTrait.HIMEDERE,
                com.example.data.personality.PersonalityTrait.KAMIDERE,
                com.example.data.personality.PersonalityTrait.SADODERE,
            ),
            traits,
        )
        assertEquals(
            com.example.data.personality.SpeechStyle.IMUT,
            com.example.data.personality.PersonalityTrait.DEREDERE.defaultSpeechStyle,
        )
        assertEquals(
            com.example.data.personality.SpeechStyle.ROBOT,
            com.example.data.personality.PersonalityTrait.KUUDERE.defaultSpeechStyle,
        )
        assertEquals(
            com.example.data.personality.SpeechStyle.ROBOT,
            com.example.data.personality.PersonalityTrait.KAMIDERE.defaultSpeechStyle,
        )
        assertEquals(
            com.example.data.personality.SpeechStyle.MANUSIA,
            com.example.data.personality.PersonalityTrait.SADODERE.defaultSpeechStyle,
        )
        traits.forEach { trait ->
            com.example.data.personality.SpeechStyle.entries.forEach { style ->
                assertEquals(true, trait.previewExample(style).isNotBlank())
            }
        }
    }

    @Test
    fun agentMarkdownParserExtractsFrontmatterAndHandlesFallbacks() {
        assertEquals(61_440L, com.example.data.agent.AgentMarkdownParser.MAX_AGENT_FILE_BYTES)

        val quotedFrontmatter = """
            ---
            name: "Frontend Architect"
            description: 'Spesialis UI & Compose modern'
            color: cyan
            ---

            # Peran
            Selalu buat komponen modular.
        """.trimIndent()

        val parsed = com.example.data.agent.AgentMarkdownParser.parse(
            fileName = "frontend-architect.md",
            rawMarkdown = quotedFrontmatter,
            documentId = "doc-1",
            sizeBytes = 512L,
        )
        assertEquals("Frontend Architect", parsed.name)
        assertEquals("Spesialis UI & Compose modern", parsed.description)
        assertEquals("# Peran\nSelalu buat komponen modular.", parsed.instructions)
        assertEquals("doc-1", parsed.documentId)

        val plainMd = "\uFEFFBantu pengguna merancang arsitektur bersih.\r\nGunakan bahasa yang jelas."
        val noFrontmatter = com.example.data.agent.AgentMarkdownParser.parse(
            fileName = "catatan-agent.md",
            rawMarkdown = plainMd,
            documentId = "doc-2",
            sizeBytes = 128L,
        )
        assertEquals("catatan-agent.md", noFrontmatter.name)
        assertEquals("", noFrontmatter.description)
        assertEquals("Bantu pengguna merancang arsitektur bersih.\nGunakan bahasa yang jelas.", noFrontmatter.instructions)
    }

    @Test
    fun personalityPromptBuilderCombinesAgentPersonaAndWebInExactOrder() {
        val convo = listOf(
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Buatkan layout"),
            com.example.data.network.OutgoingChatMessage(
                role = "system",
                text = "<DATA_HASIL_WEB index=\"1\">Info web</DATA_HASIL_WEB>",
            ),
        )

        // Agent only (Persona Normal)
        val agentOnly = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            trait = com.example.data.personality.PersonalityTrait.NORMAL,
            speechStyle = com.example.data.personality.SpeechStyle.MANUSIA,
            messages = listOf(com.example.data.network.OutgoingChatMessage(role = "user", text = "Halo")),
            agentInstructions = "INSTRUKSI_AGENT_KHUSUS",
        )
        assertEquals(2, agentOnly.size)
        assertEquals("system", agentOnly[0].role)
        assertEquals(true, agentOnly[0].text.contains("INSTRUKSI_AGENT_KHUSUS"))
        assertEquals(
            true,
            agentOnly[0].text.contains(com.example.data.personality.PersonalityPromptBuilder.PROMPT_AGENT_CAPABILITY_CONSTRAINT),
        )
        assertEquals(false, agentOnly[0].text.contains("Kamu adalah Kafka"))

        // Agent + Persona + Web context -> strictly 1 system message in exact order
        val combined = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            trait = com.example.data.personality.PersonalityTrait.TSUNDERE,
            speechStyle = com.example.data.personality.SpeechStyle.MANUSIA,
            messages = convo,
            agentInstructions = "INSTRUKSI_AGENT_KHUSUS",
        )
        assertEquals(2, combined.size)
        assertEquals(1, combined.count { it.role == "system" })
        assertEquals("system", combined[0].role)
        assertEquals("user", combined[1].role)

        val sys = combined[0].text
        val idxAgent = sys.indexOf("INSTRUKSI_AGENT_KHUSUS")
        val idxPersona = sys.indexOf("Kamu adalah Kafka")
        val idxConstraint = sys.indexOf(
            com.example.data.personality.PersonalityPromptBuilder.PROMPT_AGENT_CAPABILITY_CONSTRAINT,
        )
        val idxWeb = sys.indexOf("<DATA_HASIL_WEB index=\"1\">")
        assertEquals(true, idxAgent >= 0)
        assertEquals(true, idxPersona > idxAgent)
        assertEquals(true, idxConstraint > idxPersona)
        assertEquals(true, idxWeb > idxConstraint)
    }

    @Test
    fun countdownCalculatorAndGreetingWorkCorrectly() {
        assertEquals("Selamat malam", com.example.data.home.CountdownCalculator.greetingForHour(2))
        assertEquals("Selamat pagi", com.example.data.home.CountdownCalculator.greetingForHour(4))
        assertEquals("Selamat pagi", com.example.data.home.CountdownCalculator.greetingForHour(7))
        assertEquals("Selamat siang", com.example.data.home.CountdownCalculator.greetingForHour(13))
        assertEquals("Selamat sore", com.example.data.home.CountdownCalculator.greetingForHour(16))
        assertEquals("Selamat malam", com.example.data.home.CountdownCalculator.greetingForHour(21))

        // Uji selisih hari kalender (v2.3/v2.4): 2 Desember 2026 -> Ulang tahun 219 hari, Tahun baru 30 hari
        val dec2Morning = java.time.LocalDateTime.of(2026, 12, 2, 10, 0, 0)
        val birthdayDec2 = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = com.example.data.settings.AppSettings.DEFAULT_COUNTDOWN_1,
            now = dec2Morning,
        )
        assertEquals(2027, birthdayDec2.targetYear)
        assertEquals(7, birthdayDec2.targetMonth)
        assertEquals(9, birthdayDec2.targetDay)
        assertEquals(219L, birthdayDec2.days)
        assertEquals(219L, birthdayDec2.signedDays)
        assertEquals(false, birthdayDec2.isReached)
        assertEquals(false, birthdayDec2.isPast)
        assertEquals("14 jam 00 menit 00 detik", com.example.data.home.CountdownCalculator.formatRemainingWords(birthdayDec2))
        assertEquals("9 Juli 2027", com.example.data.home.CountdownCalculator.formatTargetDate(birthdayDec2))

        val newYearDec2 = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = com.example.data.settings.AppSettings.DEFAULT_COUNTDOWN_2,
            now = dec2Morning,
        )
        assertEquals(2027, newYearDec2.targetYear)
        assertEquals(30L, newYearDec2.days)
        assertEquals(30L, newYearDec2.signedDays)
        assertEquals(false, newYearDec2.isReached)
        assertEquals(false, newYearDec2.isPast)
        assertEquals("14 jam 00 menit 00 detik", com.example.data.home.CountdownCalculator.formatRemainingWords(newYearDec2))
        assertEquals("1 Januari 2027", com.example.data.home.CountdownCalculator.formatTargetDate(newYearDec2))

        // Uji 1 Desember 2026 23:14:36 -> selisih hari kalender 31 hari, sisa jam 00:45:24
        val dec1Night = java.time.LocalDateTime.of(2026, 12, 1, 23, 14, 36)
        val newYearDec1 = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = com.example.data.settings.AppSettings.DEFAULT_COUNTDOWN_2,
            now = dec1Night,
        )
        assertEquals(31L, newYearDec1.days)
        assertEquals("0 jam 45 menit 24 detik", com.example.data.home.CountdownCalculator.formatRemainingWords(newYearDec1))

        // Uji jam bukan 00:00 menambahkan ", HH:mm" pada tanggal target
        val customWithTime = com.example.data.settings.CountdownItemConfig(
            name = "Ulang tahun",
            year = 2027,
            month = 7,
            day = 9,
            hour = 8,
            minute = 30,
            repeatYearly = true,
            isCustomEdited = true,
        )
        val customRes = com.example.data.home.CountdownCalculator.calculateRemaining(customWithTime, dec2Morning)
        assertEquals("9 Juli 2027, 08:30", com.example.data.home.CountdownCalculator.formatTargetDate(customRes))

        // Hari-H -> isReached = true, isPast = false ("Hari ini"), hari berikutnya + repeatYearly = true -> loncat ke tahun berikutnya
        val jan1Exact = java.time.LocalDateTime.of(2027, 1, 1, 0, 0, 0)
        val newYearJan1 = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = com.example.data.settings.AppSettings.DEFAULT_COUNTDOWN_2,
            now = jan1Exact,
        )
        assertEquals(2027, newYearJan1.targetYear)
        assertEquals(0L, newYearJan1.days)
        assertEquals(0L, newYearJan1.signedDays)
        assertEquals(true, newYearJan1.isReached)
        assertEquals(false, newYearJan1.isPast)

        val jan2 = java.time.LocalDateTime.of(2027, 1, 2, 10, 0, 0)
        val newYearJan2 = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = com.example.data.settings.AppSettings.DEFAULT_COUNTDOWN_2,
            now = jan2,
        )
        assertEquals(2028, newYearJan2.targetYear)
        assertEquals(364L, newYearJan2.days)
        assertEquals(false, newYearJan2.isReached)
        assertEquals("1 Januari 2028", com.example.data.home.CountdownCalculator.formatTargetDate(newYearJan2))

        // Target lewat + repeatYearly = false -> isReached = true, isPast = true ("Sudah lewat")
        val oneTimePast = com.example.data.settings.CountdownItemConfig(
            name = "Acara",
            year = 2026,
            month = 12,
            day = 1,
            hour = 0,
            minute = 0,
            repeatYearly = false,
            isCustomEdited = true,
        )
        val reachedRes = com.example.data.home.CountdownCalculator.calculateRemaining(oneTimePast, dec2Morning)
        assertEquals(true, reachedRes.isReached)
        assertEquals(true, reachedRes.isPast)
        assertEquals(0L, reachedRes.days)
        assertEquals(-1L, reachedRes.signedDays)

        // Aturan 29 Februari pada tahun bukan kabisat -> 28 Februari
        val leapBirthday = com.example.data.settings.CountdownItemConfig(
            name = "Kabisat",
            year = 2027,
            month = 2,
            day = 29,
            hour = 0,
            minute = 0,
            repeatYearly = true,
            isCustomEdited = true,
        )
        val leapResNonLeapYear = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = leapBirthday,
            now = dec1Night,
        )
        assertEquals(2027, leapResNonLeapYear.targetYear)
        assertEquals(2, leapResNonLeapYear.targetMonth)
        assertEquals(28, leapResNonLeapYear.targetDay)
        assertEquals("28 Februari 2027", com.example.data.home.CountdownCalculator.formatTargetDate(leapResNonLeapYear))

        val leapResLeapYear = com.example.data.home.CountdownCalculator.calculateRemaining(
            config = leapBirthday,
            now = java.time.LocalDateTime.of(2027, 3, 1, 0, 0, 0),
        )
        assertEquals(2028, leapResLeapYear.targetYear)
        assertEquals(29, leapResLeapYear.targetDay)

        // Migrasi data lama Tahun baru yang tersimpan bulan salah (Desember = 12)
        assertEquals(true, com.example.data.settings.SettingsRepository.shouldResetCorruptedNewYear("Tahun baru", 12))
        assertEquals(false, com.example.data.settings.SettingsRepository.shouldResetCorruptedNewYear("Tahun baru", 1))
        assertEquals(false, com.example.data.settings.SettingsRepository.shouldResetCorruptedNewYear("Liburan", 12))

        // 3 Menu terakhir dibuka (default Chat, Persona, Security) & pergeseran tanpa duplikat
        assertEquals(
            listOf(
                com.example.data.settings.LastUsedMenu.CHAT,
                com.example.data.settings.LastUsedMenu.PERSONALITY,
                com.example.data.settings.LastUsedMenu.SECURITY,
            ),
            com.example.data.settings.LastUsedMenu.DEFAULT_RECENT_MENUS,
        )
        val afterOpenStats = com.example.data.settings.LastUsedMenu.updateRecentMenus(
            current = com.example.data.settings.LastUsedMenu.DEFAULT_RECENT_MENUS,
            opened = com.example.data.settings.LastUsedMenu.STATS,
        )
        assertEquals(
            listOf(
                com.example.data.settings.LastUsedMenu.STATS,
                com.example.data.settings.LastUsedMenu.CHAT,
                com.example.data.settings.LastUsedMenu.PERSONALITY,
            ),
            afterOpenStats,
        )
        val afterOpenChatAgain = com.example.data.settings.LastUsedMenu.updateRecentMenus(
            current = afterOpenStats,
            opened = com.example.data.settings.LastUsedMenu.CHAT,
        )
        assertEquals(
            listOf(
                com.example.data.settings.LastUsedMenu.CHAT,
                com.example.data.settings.LastUsedMenu.STATS,
                com.example.data.settings.LastUsedMenu.PERSONALITY,
            ),
            afterOpenChatAgain,
        )
        val encoded = com.example.data.settings.LastUsedMenu.encodeRecentMenus(afterOpenChatAgain)
        assertEquals(afterOpenChatAgain, com.example.data.settings.LastUsedMenu.decodeRecentMenus(encoded))
        assertEquals("Statistik token", com.example.data.settings.LastUsedMenu.STATS.displayName)
        assertEquals("Dashboard 9Router", com.example.data.settings.LastUsedMenu.DASHBOARD.displayName)
        assertEquals("OpenCode Web", com.example.data.settings.LastUsedMenu.OPENCODE.displayName)
    }

    @Test
    fun locationHelperAndSecurityPermissionsFollowPrivacySpec() {
        assertEquals(com.example.data.settings.LocationMode.OFF, com.example.data.settings.LocationMode.fromId(null))
        assertEquals("Mati", com.example.data.settings.LocationMode.OFF.label)
        assertEquals("Perkiraan", com.example.data.settings.LocationMode.APPROXIMATE.label)
        assertEquals("Akurat", com.example.data.settings.LocationMode.PRECISE.label)

        // Permissions requested per mode
        assertEquals(0, com.example.data.location.LocationHelper.requiredPermissionsFor(com.example.data.settings.LocationMode.OFF).size)
        assertEquals(
            listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION),
            com.example.data.location.LocationHelper.requiredPermissionsFor(com.example.data.settings.LocationMode.APPROXIMATE).toList(),
        )
        assertEquals(
            listOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
            com.example.data.location.LocationHelper.requiredPermissionsFor(com.example.data.settings.LocationMode.PRECISE).toList(),
        )

        // Permission resolution including Android 12+ coarse-only grant and denial fallback to OFF
        assertEquals(
            com.example.data.settings.LocationMode.APPROXIMATE,
            com.example.data.location.LocationHelper.resolveEffectiveModeAfterPermissionResult(
                requestedMode = com.example.data.settings.LocationMode.APPROXIMATE,
                coarseGranted = true,
                fineGranted = false,
            ),
        )
        assertEquals(
            com.example.data.settings.LocationMode.PRECISE,
            com.example.data.location.LocationHelper.resolveEffectiveModeAfterPermissionResult(
                requestedMode = com.example.data.settings.LocationMode.PRECISE,
                coarseGranted = true,
                fineGranted = true,
            ),
        )
        assertEquals(
            com.example.data.settings.LocationMode.APPROXIMATE,
            com.example.data.location.LocationHelper.resolveEffectiveModeAfterPermissionResult(
                requestedMode = com.example.data.settings.LocationMode.PRECISE,
                coarseGranted = true,
                fineGranted = false,
            ),
        )
        assertEquals(
            null,
            com.example.data.location.LocationHelper.resolveEffectiveModeAfterPermissionResult(
                requestedMode = com.example.data.settings.LocationMode.PRECISE,
                coarseGranted = false,
                fineGranted = false,
            ),
        )

        // Coordinate rounding fallback (2 decimals for Perkiraan, 5 decimals for Akurat)
        assertEquals(
            "-6.21, 106.85",
            com.example.data.location.LocationHelper.formatCoordinates(
                -6.2087634,
                106.8455990,
                com.example.data.settings.LocationMode.APPROXIMATE,
            ),
        )
        assertEquals(
            "-6.20876, 106.84560",
            com.example.data.location.LocationHelper.formatCoordinates(
                -6.2087634,
                106.8455990,
                com.example.data.settings.LocationMode.PRECISE,
            ),
        )

        // Security expected permissions include coarse & fine only, never background location
        assertEquals(true, com.example.data.security.SecurityScanner.EXPECTED_PERMISSIONS.contains("android.permission.ACCESS_COARSE_LOCATION"))
        assertEquals(true, com.example.data.security.SecurityScanner.EXPECTED_PERMISSIONS.contains("android.permission.ACCESS_FINE_LOCATION"))
        assertEquals(false, com.example.data.security.SecurityScanner.EXPECTED_PERMISSIONS.contains("android.permission.ACCESS_BACKGROUND_LOCATION"))
        assertEquals(
            "Lokasi: Mati",
            com.example.data.security.SecurityScanner.formatLocationPermissionStatusLine(com.example.data.settings.LocationMode.OFF),
        )
        assertEquals(
            "Lokasi: Perkiraan",
            com.example.data.security.SecurityScanner.formatLocationPermissionStatusLine(com.example.data.settings.LocationMode.APPROXIMATE),
        )
        assertEquals(
            "Lokasi: Akurat",
            com.example.data.security.SecurityScanner.formatLocationPermissionStatusLine(com.example.data.settings.LocationMode.PRECISE),
        )
    }

    @Test
    fun loadingProgressMathFollowsKeyframeInterpolationAndBoundarySpec() {
        val math = com.example.ui.components.LoadingProgressMath

        // Exact keyframe points (detik -> progres)
        assertEquals(0.00f, math.computeProgressFromSeconds(0.0f), 0.0001f)
        assertEquals(0.10f, math.computeProgressFromSeconds(0.6f), 0.0001f)
        assertEquals(0.34f, math.computeProgressFromSeconds(2.2f), 0.0001f)
        assertEquals(0.52f, math.computeProgressFromSeconds(3.6f), 0.0001f)
        assertEquals(0.70f, math.computeProgressFromSeconds(5.2f), 0.0001f)
        assertEquals(0.86f, math.computeProgressFromSeconds(6.6f), 0.0001f)
        assertEquals(0.97f, math.computeProgressFromSeconds(7.6f), 0.0001f)
        assertEquals(1.00f, math.computeProgressFromSeconds(8.2f), 0.0001f)
        assertEquals(1.00f, math.computeProgressFromSeconds(10.1f), 0.0001f)

        // Linear interpolation midpoints
        assertEquals(0.05f, math.computeProgressFromSeconds(0.3f), 0.0001f)
        assertEquals(0.22f, math.computeProgressFromSeconds(1.4f), 0.0001f)
        assertEquals(0.78f, math.computeProgressFromSeconds(5.9f), 0.0001f)

        // Completion flag forces 100% regardless of timestamp
        assertEquals(1.00f, math.computeProgressFromMillis(positionMs = 1500L, isCompleted = true), 0.0001f)
        assertEquals(100, math.computePercent(1.00f))
        assertEquals(0, math.computePercent(0.00f))

        // Real video position / duration progress stays < 1.0 until STATE_ENDED (isCompleted = true)
        assertEquals(0.00f, math.computeProgressFromVideoPosition(0L, 10_144L, isCompleted = false), 0.0001f)
        assertEquals(0.50f, math.computeProgressFromVideoPosition(5_072L, 10_144L, isCompleted = false), 0.0001f)
        assertEquals(0.998f, math.computeProgressFromVideoPosition(10_144L, 10_144L, isCompleted = false), 0.0001f)
        assertEquals(1.00f, math.computeProgressFromVideoPosition(10_144L, 10_144L, isCompleted = true), 0.0001f)

        // Bar horizontal visible fill coordinates on 1200x300 viewbox (x = 256 + 806 * p)
        assertEquals(256f, math.computeFillBoundaryX(0.0f), 0.0001f)
        assertEquals(256f + 806f * 0.5f, math.computeFillBoundaryX(0.5f), 0.0001f)
        assertEquals(1062f, math.computeFillBoundaryX(1.0f), 0.0001f)
    }

    @Test
    fun settingsTokenBarMathAndFormattingFollowSpec() {
        val math = com.example.ui.screens.SettingsTokenBarMath

        // Remaining ratio & tokens: (limit - terpakai) / limit
        assertEquals(37_600L, math.computeRemainingTokens(62_400L, 100_000L))
        assertEquals(0.376f, math.computeRemainingRatio(62_400L, 100_000L), 0.0001f)
        assertEquals(38, math.computeRemainingPercent(0.376f))
        assertEquals(false, math.isEmptyBar(0.376f))

        // Threshold <= 0.004 hides fill and uses kosong frame
        assertEquals(true, math.isEmptyBar(0.004f))
        assertEquals(true, math.isEmptyBar(0.0f))
        assertEquals(false, math.isEmptyBar(0.005f))

        // Clip formula: (250 + 820 * sisa) / 1200
        assertEquals(250f / 1200f, math.computeVisibleRightRatio(0f), 0.0001f)
        assertEquals((250f + 820f * 0.5f) / 1200f, math.computeVisibleRightRatio(0.5f), 0.0001f)
        assertEquals(1070f / 1200f, math.computeVisibleRightRatio(1f), 0.0001f)

        // Limit <= 0 safely returns 0 without division by zero
        assertEquals(0L, math.computeRemainingTokens(62_400L, 0L))
        assertEquals(0f, math.computeRemainingRatio(62_400L, 0L), 0.0001f)
        assertEquals(0, math.computeRemainingPercent(0f))

        // Digits filter (numeric only, max 12 digits) & Indonesian dot formatting
        assertEquals("123456789012", math.filterLimitDigits("123.456a789-012345"))
        assertEquals("37.600", math.formatWithDotThousands(37_600L))
        assertEquals("100.000", math.formatWithDotThousands(100_000L))
        assertEquals("0", math.formatWithDotThousands(0L))

        val vt = com.example.ui.screens.IndonesianThousandsVisualTransformation()
        val transformed = vt.filter(androidx.compose.ui.text.AnnotatedString("100000"))
        assertEquals("100.000", transformed.text.text)
        assertEquals(0, transformed.offsetMapping.originalToTransformed(0))
        assertEquals(4, transformed.offsetMapping.originalToTransformed(3))
        assertEquals(7, transformed.offsetMapping.originalToTransformed(6))
        assertEquals(6, transformed.offsetMapping.transformedToOriginal(7))
    }

    @Test
    fun drawerWebViewConfigAndLayoutPreservesRoutesWidthAndVersion() {
        val cfg = com.example.ui.components.DrawerLayoutConfig

        // Version 4.8.0 (debug)
        assertEquals(51, BuildConfig.VERSION_CODE)
        assertEquals("4.8.0-debug", BuildConfig.VERSION_NAME)

        // Drawer URL includes version query param and passes bridge whitelist
        val drawerUrl = com.example.data.security.MenuWebViewConfig.drawerUrl(BuildConfig.VERSION_NAME)
        assertEquals("file:///android_asset/menu/navigation_drawer.html?v=4.8.0-debug", drawerUrl)
        assertEquals(true, com.example.data.security.MenuWebViewConfig.isAllowedBridgeUrl(drawerUrl))

        // Width follows min(84vw, 360dp)
        assertEquals(0.84f, cfg.DRAWER_WIDTH_FRACTION, 0.0001f)
        assertEquals(360f, cfg.DRAWER_MAX_WIDTH_DP, 0.0001f)
        assertEquals(302.4f, cfg.computeDrawerWidthDp(360f), 0.01f)
        assertEquals(360f, cfg.computeDrawerWidthDp(800f), 0.01f)

        // Menu ID mapping covers exact HTML IDs and legacy aliases
        assertEquals(com.example.ui.components.DrawerDestination.HOME, com.example.ui.components.DrawerDestination.fromMenuId("home"))
        assertEquals(com.example.ui.components.DrawerDestination.CHAT, com.example.ui.components.DrawerDestination.fromMenuId("chat"))
        assertEquals(com.example.ui.components.DrawerDestination.PERSONALITY, com.example.ui.components.DrawerDestination.fromMenuId("persona"))
        assertEquals(com.example.ui.components.DrawerDestination.STATS, com.example.ui.components.DrawerDestination.fromMenuId("stat"))
        assertEquals(com.example.ui.components.DrawerDestination.STATS, com.example.ui.components.DrawerDestination.fromMenuId("statistik"))
        assertEquals(com.example.ui.components.DrawerDestination.ROLEPLAY_STATS, com.example.ui.components.DrawerDestination.fromMenuId("statrp"))
        assertEquals(com.example.ui.components.DrawerDestination.SECURITY, com.example.ui.components.DrawerDestination.fromMenuId("security"))
        assertEquals(com.example.ui.components.DrawerDestination.THEME, com.example.ui.components.DrawerDestination.fromMenuId("theme"))
        assertEquals(com.example.ui.components.DrawerDestination.HERMES, com.example.ui.components.DrawerDestination.fromMenuId("hermes"))
        assertEquals(com.example.ui.components.DrawerDestination.HERMES, com.example.ui.components.DrawerDestination.fromMenuId("file"))
        assertEquals(com.example.ui.components.DrawerDestination.DASHBOARD, com.example.ui.components.DrawerDestination.fromMenuId("router"))
        assertEquals(com.example.ui.components.DrawerDestination.OPENCODE, com.example.ui.components.DrawerDestination.fromMenuId("opencode"))
        assertEquals(com.example.ui.components.DrawerDestination.SETTINGS, com.example.ui.components.DrawerDestination.fromMenuId("settings"))
        assertEquals(com.example.ui.components.DrawerDestination.SETTINGS, com.example.ui.components.DrawerDestination.fromMenuId("pengaturan"))
        assertEquals(null, com.example.ui.components.DrawerDestination.fromMenuId("unknown"))

        // Active menu highlight mapping from Compose routes (including Back navigation)
        assertEquals("home", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.HOME))
        assertEquals("chat", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.CHAT))
        assertEquals("persona", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.PERSONALITY))
        assertEquals("stat", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.STATS))
        assertEquals("statrp", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.ROLEPLAY_STATS))
        assertEquals("security", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.SECURITY))
        assertEquals("theme", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.THEME))
        assertEquals("settings", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.SETTINGS))
        assertEquals("settings", com.example.ui.components.DrawerDestination.activeMenuIdForRoute(Routes.DEBUG))

        // Route mapping covers all drawer destinations
        assertEquals(Routes.HOME, cfg.routeForDestination(com.example.ui.components.DrawerDestination.HOME))
        assertEquals(Routes.CHAT, cfg.routeForDestination(com.example.ui.components.DrawerDestination.CHAT))
        assertEquals(Routes.PERSONALITY, cfg.routeForDestination(com.example.ui.components.DrawerDestination.PERSONALITY))
        assertEquals(Routes.STATS, cfg.routeForDestination(com.example.ui.components.DrawerDestination.STATS))
        assertEquals(Routes.ROLEPLAY_STATS, cfg.routeForDestination(com.example.ui.components.DrawerDestination.ROLEPLAY_STATS))
        assertEquals(Routes.SECURITY, cfg.routeForDestination(com.example.ui.components.DrawerDestination.SECURITY))
        assertEquals(Routes.THEME, cfg.routeForDestination(com.example.ui.components.DrawerDestination.THEME))
        assertEquals(Routes.SETTINGS, cfg.routeForDestination(com.example.ui.components.DrawerDestination.SETTINGS))
        assertEquals(null, cfg.routeForDestination(com.example.ui.components.DrawerDestination.HERMES))
        assertEquals(null, cfg.routeForDestination(com.example.ui.components.DrawerDestination.DASHBOARD))
        assertEquals(null, cfg.routeForDestination(com.example.ui.components.DrawerDestination.OPENCODE))
    }

    @Test
    fun securityV371CategoriesMaskingAndWebViewConfigFollowSpec() {
        assertEquals(
            listOf(
                "konfigurasi",
                "koneksi",
                "hermes",
                "layanan",
                "izin",
                "kunci",
                "integritas",
                "log",
            ),
            com.example.data.security.SecurityCategoryKey.entries.map { it.key },
        )

        val rawKey = "sk-live-secret1234567890abcd"
        val masked = com.example.data.security.SecurityScanner.maskSecret(rawKey)
        assertEquals("sk-…abcd", masked)
        assertEquals(false, masked.contains("secret1234"))

        val redacted = com.example.data.security.SecurityScanner.maskSensitiveInText(
            text = "Header Authorization: Bearer $rawKey gagal dikirim",
            knownSecret = rawKey,
        )
        assertEquals(false, redacted.contains(rawKey))
        assertEquals(true, redacted.contains("sk-…abcd"))

        // Allowed URLs vs rejected URLs & hardened WebView flags
        val webCfg = com.example.data.security.MenuWebViewConfig
        assertEquals(true, webCfg.SECURITY_URL.contains("embed=1"))
        assertEquals(true, webCfg.SECURITY_URL.contains("transparan=1"))
        assertEquals(true, webCfg.STATS_URL.contains("embed=1"))
        assertEquals(true, webCfg.STATS_URL.contains("transparan=1"))
        assertEquals(true, webCfg.ROLEPLAY_STATS_URL.contains("embed=1"))
        assertEquals(true, webCfg.ROLEPLAY_STATS_URL.contains("transparan=1"))
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.SECURITY_URL))
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.THEME_URL))
        assertEquals("file:///android_asset/menu/theme.html", webCfg.THEME_URL)
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.STATS_URL))
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.ROLEPLAY_STATS_URL))
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.GITHUB_URL))
        assertEquals("file:///android_asset/menu/github.html", webCfg.GITHUB_URL)
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.HOME_BANNER_SLIDE_URL))
        assertEquals("file:///android_asset/menu/home_banner_slide.html", webCfg.HOME_BANNER_SLIDE_URL)
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.HOME_SIDE_SLIDE_URL))
        assertEquals("file:///android_asset/menu/home_side_slide.html", webCfg.HOME_SIDE_SLIDE_URL)
        assertEquals(true, webCfg.isAllowedBridgeUrl(webCfg.drawerUrl("4.8.0-debug")))
        assertEquals(false, webCfg.isAllowedBridgeUrl("https://evil.example/menu/security.html"))
        assertEquals(false, webCfg.isAllowedBridgeUrl("http://127.0.0.1:20128/dashboard"))
        assertEquals(false, webCfg.isAllowedBridgeUrl("file:///etc/passwd"))
        assertEquals(false, webCfg.isAllowedBridgeUrl(""))
        assertEquals(false, webCfg.ALLOW_UNIVERSAL_ACCESS_FROM_FILE_URLS)
        assertEquals(false, webCfg.ALLOW_FILE_ACCESS_FROM_FILE_URLS)
        assertEquals(false, webCfg.SUPPORT_ZOOM)
        assertEquals(false, webCfg.BUILT_IN_ZOOM_CONTROLS)

        // Theme query helpers identify same underlying document for reload-free theme sync
        assertEquals(
            "file:///android_asset/menu/security.html?embed=1&transparan=1",
            webCfg.stripThemeQueryParam("file:///android_asset/menu/security.html?embed=1&transparan=1&theme=dragon"),
        )
        assertEquals(
            "file:///android_asset/menu/theme.html",
            webCfg.stripThemeQueryParam("file:///android_asset/menu/theme.html?theme=cow"),
        )
        assertEquals(
            "dragon",
            webCfg.extractThemeParam("file:///android_asset/menu/security.html?embed=1&theme=dragon"),
        )
        assertEquals(
            null,
            webCfg.extractThemeParam("file:///android_asset/menu/theme.html"),
        )
        assertEquals(
            true,
            webCfg.isSameDocumentIgnoringThemeQuery(
                "file:///android_asset/menu/statistik_token.html?embed=1&transparan=1&theme=normal",
                "file:///android_asset/menu/statistik_token.html?embed=1&transparan=1&theme=witch",
            ),
        )
        assertEquals(
            false,
            webCfg.isSameDocumentIgnoringThemeQuery(
                "file:///android_asset/menu/security.html?embed=1&theme=witch",
                "file:///android_asset/menu/statistik_token.html?embed=1&theme=witch",
            ),
        )
        assertEquals(280, com.example.ui.components.DrawerLayoutConfig.DRAWER_ANIMATION_DURATION_MS)
        assertEquals(280, com.example.ui.theme.AppMotion.STANDARD_DURATION_MS)
        assertEquals(210, com.example.ui.theme.AppMotion.FAST_EXIT_DURATION_MS)
        assertEquals(260, com.example.ui.theme.AppMotion.CROSSFADE_DURATION_MS)
        assertEquals(110, com.example.ui.theme.AppMotion.PRESS_DURATION_MS)

        // Indonesian timestamp formatting
        val zone = java.time.ZoneId.of("Asia/Jakarta")
        val tsMs = java.time.ZonedDateTime.of(2026, 12, 3, 17, 23, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(
            "3 Des 2026, 17.23",
            com.example.data.security.SecurityHistoryRepository.formatIndonesianTimestamp(tsMs, zone),
        )
    }

    @Test
    fun webTokenStatsAggregates24hWeeklyMonthlyPrevTotalAndTimezoneBoundary() {
        // Ceil estimation check
        val ceilEst = NineRouterApiClient.estimateUsageFromChars(promptChars = 1, completionChars = 1)
        assertEquals(1, ceilEst.promptTokens)
        assertEquals(1, ceilEst.completionTokens)
        assertEquals(2, ceilEst.totalTokens)
        assertEquals(true, ceilEst.isEstimated)

        val zone = java.time.ZoneId.of("Asia/Jakarta")
        val nowDec3 = java.time.ZonedDateTime.of(2026, 12, 3, 14, 15, 0, 0, zone).toInstant().toEpochMilli()
        val dec3Morning = java.time.ZonedDateTime.of(2026, 12, 3, 9, 5, 0, 0, zone).toInstant().toEpochMilli()
        val dec3MidnightEdge = java.time.ZonedDateTime.of(2026, 12, 3, 0, 0, 1, 0, zone).toInstant().toEpochMilli()
        val dec2LateNight = java.time.ZonedDateTime.of(2026, 12, 2, 23, 59, 59, 0, zone).toInstant().toEpochMilli()

        val entries = listOf(
            com.example.data.local.TokenUsageEntity(1L, dec2LateNight, "gpt-5", 100, 50, 150, false),
            com.example.data.local.TokenUsageEntity(2L, dec3MidnightEdge, "gpt-5", 200, 100, 300, false),
            com.example.data.local.TokenUsageEntity(3L, dec3Morning, "claude-sonnet", 400, 200, 600, true),
        )

        // Harian: 24 slots, prevTotal is dec2 (150), models descending by tokens
        val harian = com.example.data.local.TokenStatsCalculator.calculateWebStatsData(
            tabKey = "harian",
            offset = 0,
            entries = entries,
            nowMs = nowDec3,
            zoneId = zone,
        )
        assertEquals(24, harian.values.size)
        assertEquals(300L, harian.values[0])
        assertEquals(600L, harian.values[9])
        assertEquals(600L, harian.input)
        assertEquals(300L, harian.output)
        assertEquals(150L, harian.prevTotal)
        assertEquals(true, harian.estimasi)
        assertEquals(listOf("claude-sonnet", "gpt-5"), harian.models.map { it.name })
        assertEquals(listOf(600L, 300L), harian.models.map { it.tokens })

        // Mingguan: 7 Mon..Sun slots (2026-12-02 = Wed -> index 2, 2026-12-03 = Thu -> index 3)
        val mingguan = com.example.data.local.TokenStatsCalculator.calculateWebStatsData(
            tabKey = "mingguan",
            offset = 0,
            entries = entries,
            nowMs = nowDec3,
            zoneId = zone,
        )
        assertEquals(7, mingguan.values.size)
        assertEquals(150L, mingguan.values[2])
        assertEquals(900L, mingguan.values[3])
        assertEquals(0L, mingguan.prevTotal)

        // Bulanan: Dec 2026 -> 31 days; Feb 2028 (leap year, offset +14 months from Dec 2026) -> 29 days
        val bulananDec = com.example.data.local.TokenStatsCalculator.calculateWebStatsData(
            tabKey = "bulanan",
            offset = 0,
            entries = entries,
            nowMs = nowDec3,
            zoneId = zone,
        )
        assertEquals(31, bulananDec.values.size)
        assertEquals(150L, bulananDec.values[1])
        assertEquals(900L, bulananDec.values[2])

        val bulananFeb2028 = com.example.data.local.TokenStatsCalculator.calculateWebStatsData(
            tabKey = "bulanan",
            offset = 14,
            entries = entries,
            nowMs = nowDec3,
            zoneId = zone,
        )
        assertEquals(29, bulananFeb2028.values.size)

        // Roleplay modes aggregation
        val roleplayEntries = listOf(
            com.example.data.local.TokenUsageEntity(
                id = 10L,
                timestamp = dec3Morning,
                model = "gpt-5",
                promptTokens = 100,
                completionTokens = 150,
                totalTokens = 250,
                isEstimated = false,
                source = com.example.data.local.TokenUsageEntity.SOURCE_ROLEPLAY,
                roleplayMode = "Akademi",
            ),
            com.example.data.local.TokenUsageEntity(
                id = 11L,
                timestamp = dec3Morning,
                model = "gpt-5",
                promptTokens = 200,
                completionTokens = 300,
                totalTokens = 500,
                isEstimated = false,
                source = com.example.data.local.TokenUsageEntity.SOURCE_ROLEPLAY,
                roleplayMode = "Succubus",
            ),
        )
        val rpStats = com.example.data.local.TokenStatsCalculator.calculateWebStatsData(
            tabKey = "harian",
            offset = 0,
            entries = roleplayEntries,
            nowMs = nowDec3,
            zoneId = zone,
        )
        assertEquals(listOf("Succubus", "Akademi"), rpStats.modes.map { it.name })
        assertEquals(listOf(500L, 250L), rpStats.modes.map { it.tokens })
    }

    @Test
    fun roleplayWritingProfileIsolationFallbackAndRouterDefaultsPreserved() {
        // Default configuration preserves Gemini 4 Hydrogen, 9Router, and STANDARD fallback
        val defaults = com.example.data.settings.AppSettings()
        assertEquals("gemini/gemini-4-hydrogen", com.example.data.settings.AppSettings.DEFAULT_MODEL_NAME)
        assertEquals("http://127.0.0.1:20128/v1", com.example.data.settings.AppSettings.DEFAULT_SERVER_URL)
        assertEquals(false, defaults.roleplayProfileEnabled)
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.STANDARD,
            defaults.effectiveRoleplayProfile(),
        )

        // Unknown / blank profile IDs fall back safely to STANDARD
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.STANDARD,
            com.example.data.roleplay.RoleplayWritingProfile.fromId(null),
        )
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.STANDARD,
            com.example.data.roleplay.RoleplayWritingProfile.fromId("   "),
        )
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.STANDARD,
            com.example.data.roleplay.RoleplayWritingProfile.fromId("non_existent_profile"),
        )
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
            com.example.data.roleplay.RoleplayWritingProfile.fromId("hydrogen_narrative"),
        )

        // Enabling profile changes effectiveRoleplayProfile without altering model/serverUrl
        val enabledSettings = defaults.copy(
            roleplayProfileEnabled = true,
            roleplayWritingProfile = com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
        )
        assertEquals(
            com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
            enabledSettings.effectiveRoleplayProfile(),
        )
        assertEquals("gemini/gemini-4-hydrogen", enabledSettings.modelName)
        assertEquals("http://127.0.0.1:20128/v1", enabledSettings.serverUrl)

        // Regular Chat NEVER receives Roleplay profile instructions
        val regularChatOut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            trait = com.example.data.personality.PersonalityTrait.DEREDERE,
            speechStyle = com.example.data.personality.SpeechStyle.MANUSIA,
            messages = listOf(com.example.data.network.OutgoingChatMessage(role = "user", text = "Halo")),
        )
        assertEquals(false, regularChatOut[0].text.contains("Profil Penulisan"))
        assertEquals(false, regularChatOut[0].text.contains("Mode Roleplay"))

        // Roleplay applies selected profile, keeps safety rules, and avoids duplicating system prompts
        val historyWithOldSystem = listOf(
            com.example.data.network.OutgoingChatMessage(role = "system", text = "Old system"),
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Hai"),
            com.example.data.network.OutgoingChatMessage(role = "assistant", text = "Halo"),
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Lanjutkan"),
        )
        val rpWithProfile = com.example.data.roleplay.RoleplayPromptBuilder.applyToMessages(
            mode = com.example.data.roleplay.RoleplayMode.SUCCUBUS,
            history = historyWithOldSystem,
            profile = enabledSettings.effectiveRoleplayProfile(),
        )
        assertEquals(1, rpWithProfile.count { it.role == "system" })
        assertEquals("system", rpWithProfile[0].role)
        assertEquals(true, rpWithProfile[0].text.contains("Profil Penulisan (Narasi Imersif (Hydrogen))"))
        assertEquals(true, rpWithProfile[0].text.contains("Jangan membuat konten seksual eksplisit atau kekerasan ekstrem"))
        assertEquals(false, rpWithProfile[0].text.contains("Old system"))
        assertEquals(4, rpWithProfile.size)
    }

    @Test
    fun chatAnalysisProfileIsolationSingleSystemPromptAndSafeBoundaries() {
        // AppSettings defaults to HYDROGEN_ANALYTICAL for regular Chat while keeping 9Router + model intact
        val defaults = com.example.data.settings.AppSettings()
        assertEquals(
            com.example.data.chat.ChatAnalysisProfile.HYDROGEN_ANALYTICAL,
            defaults.chatAnalysisProfile,
        )
        assertEquals("gemini/gemini-4-hydrogen", defaults.modelName)
        assertEquals("http://127.0.0.1:20128/v1", defaults.serverUrl)

        // Unknown / blank IDs fall back safely to STANDARD
        assertEquals(
            com.example.data.chat.ChatAnalysisProfile.STANDARD,
            com.example.data.chat.ChatAnalysisProfile.fromId(null),
        )
        assertEquals(
            com.example.data.chat.ChatAnalysisProfile.STANDARD,
            com.example.data.chat.ChatAnalysisProfile.fromId("   "),
        )
        assertEquals(
            com.example.data.chat.ChatAnalysisProfile.STANDARD,
            com.example.data.chat.ChatAnalysisProfile.fromId("unknown_mode"),
        )
        assertEquals(
            com.example.data.chat.ChatAnalysisProfile.HYDROGEN_ANALYTICAL,
            com.example.data.chat.ChatAnalysisProfile.fromId("hydrogen_analytical"),
        )

        // Regular Chat with NORMAL trait + HYDROGEN_ANALYTICAL emits strictly ONE system prompt at index 0
        val convoWithWeb = listOf(
            com.example.data.network.OutgoingChatMessage(role = "system", text = "Stale system"),
            com.example.data.network.OutgoingChatMessage(role = "user", text = "Jelaskan arsitektur TLS untuk riset keamanan defensif."),
            com.example.data.network.OutgoingChatMessage(
                role = "system",
                text = "<DATA_HASIL_WEB index=\"1\">RFC 8446 TLS 1.3</DATA_HASIL_WEB>",
            ),
        )
        val analyticalOut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            trait = com.example.data.personality.PersonalityTrait.NORMAL,
            speechStyle = com.example.data.personality.SpeechStyle.MANUSIA,
            messages = convoWithWeb,
            agentInstructions = "INSTRUKSI_AGENT",
            analysisProfile = com.example.data.chat.ChatAnalysisProfile.HYDROGEN_ANALYTICAL,
        )
        assertEquals(2, analyticalOut.size)
        assertEquals(1, analyticalOut.count { it.role == "system" })
        assertEquals("system", analyticalOut[0].role)
        assertEquals("user", analyticalOut[1].role)

        val sys = analyticalOut[0].text
        assertEquals(true, sys.contains("Gaya komunikasi & analisis (Chat biasa):"))
        assertEquals(true, sys.contains("pemrograman, sains, teknologi"))
        assertEquals(true, sys.contains("edukasi, penelitian"))
        assertEquals(true, sys.contains("jangan mengarang fakta"))
        assertEquals(true, sys.contains("referensi [1], [2]"))
        assertEquals(true, sys.contains("<DATA_HASIL_WEB index=\"1\">RFC 8446 TLS 1.3</DATA_HASIL_WEB>"))
        // Ordering: Agent -> Analysis -> Agent capability constraint -> merged extra system
        val idxAgent = sys.indexOf("INSTRUKSI_AGENT")
        val idxAnalysis = sys.indexOf("Gaya komunikasi & analisis (Chat biasa):")
        val idxConstraint = sys.indexOf(com.example.data.personality.PersonalityPromptBuilder.PROMPT_AGENT_CAPABILITY_CONSTRAINT)
        val idxWeb = sys.indexOf("<DATA_HASIL_WEB index=\"1\">")
        assertEquals(true, idxAgent >= 0)
        assertEquals(true, idxAnalysis > idxAgent)
        assertEquals(true, idxConstraint > idxAnalysis)
        assertEquals(true, idxWeb > idxConstraint)

        // Chat prompt NEVER leaks Roleplay rules or unsafe policy-bypass phrases
        assertEquals(false, sys.contains("Mode Roleplay"))
        assertEquals(false, sys.contains("Profil Penulisan"))
        assertEquals(false, sys.lowercase().contains("bypass"))
        assertEquals(false, sys.lowercase().contains("abaikan kebijakan"))

        // Switching Chat profile back to STANDARD with NORMAL trait emits format rules only (no persona/analytical instructions)
        val standardOut = com.example.data.personality.PersonalityPromptBuilder.applyToMessages(
            trait = com.example.data.personality.PersonalityTrait.NORMAL,
            speechStyle = com.example.data.personality.SpeechStyle.MANUSIA,
            messages = listOf(com.example.data.network.OutgoingChatMessage(role = "user", text = "Halo")),
            analysisProfile = com.example.data.chat.ChatAnalysisProfile.STANDARD,
        )
        assertEquals(1, standardOut.count { it.role == "system" })
        assertEquals(false, standardOut[0].text.contains("Gaya komunikasi & analisis (Chat biasa):"))
        assertEquals(false, standardOut[0].text.contains("Kamu adalah Kafka"))
        assertEquals(
            true,
            standardOut[0].text.contains(
                com.example.data.personality.PersonalityPromptBuilder.PROMPT_CHAT_FORMAT_RULES,
            ),
        )

        // Roleplay NEVER receives regular Chat analytical instructions, and keeps Standar/Imersif/Dialog profiles
        val rpImmersive = com.example.data.roleplay.RoleplayPromptBuilder.applyToMessages(
            mode = com.example.data.roleplay.RoleplayMode.AKADEMI,
            history = listOf(com.example.data.network.OutgoingChatMessage(role = "user", text = "Selamat malam")),
            profile = com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
        )
        val rpDialog = com.example.data.roleplay.RoleplayPromptBuilder.applyToMessages(
            mode = com.example.data.roleplay.RoleplayMode.PUTRI_KERAJAAN,
            history = listOf(com.example.data.network.OutgoingChatMessage(role = "user", text = "Yang Mulia")),
            profile = com.example.data.roleplay.RoleplayWritingProfile.CHARACTER_DIALOG,
        )
        assertEquals(false, rpImmersive[0].text.contains("Gaya komunikasi & analisis (Chat biasa)"))
        assertEquals(false, rpDialog[0].text.contains("Gaya komunikasi & analisis (Chat biasa)"))
        assertEquals(true, rpImmersive[0].text.contains("Profil Penulisan (Narasi Imersif (Hydrogen))"))
        assertEquals(true, rpDialog[0].text.contains("Profil Penulisan (Fokus Dialog & Gestur)"))
        assertEquals(
            listOf(
                com.example.data.roleplay.RoleplayWritingProfile.STANDARD,
                com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
                com.example.data.roleplay.RoleplayWritingProfile.CHARACTER_DIALOG,
            ),
            com.example.data.roleplay.RoleplayWritingProfile.entries,
        )
    }

    @Test
    fun bersihkanBintangAndStreamingSanitizerWorkAcrossAllCases() {
        assertEquals("mengangguk", com.example.data.chat.bersihkanBintang("*mengangguk*"))
        assertEquals("penting", com.example.data.chat.bersihkanBintang("**penting**"))
        assertEquals("- butir", com.example.data.chat.bersihkanBintang("* butir"))
        assertEquals("  - subbutir\n  - kedua", com.example.data.chat.bersihkanBintang("  * subbutir\n  * kedua"))
        assertEquals(
            "2 3",
            com.example.data.chat.bersihkanBintang("2 * 3"),
        )
        assertEquals(false, com.example.data.chat.bersihkanBintang("2 * 3 di luar kode *aksi*").contains('*'))

        // Inline code & fenced code blocks must preserve `*`
        val mixed = buildString {
            appendLine("*Dia menoleh* ke layar dan menulis `val luas = p * l`.")
            appendLine("* Langkah pertama")
            appendLine("```kotlin")
            appendLine("val hasil = 2 * 3")
            appendLine("val ptr = *nilai")
            appendLine("```")
            append("**Selesai**")
        }
        val cleaned = com.example.data.chat.bersihkanBintang(mixed)
        assertEquals(true, cleaned.contains("Dia menoleh ke layar"))
        assertEquals(true, cleaned.contains("`val luas = p * l`"))
        assertEquals(true, cleaned.contains("- Langkah pertama"))
        assertEquals(true, cleaned.contains("val hasil = 2 * 3"))
        assertEquals(true, cleaned.contains("val ptr = *nilai"))
        assertEquals(true, cleaned.endsWith("Selesai"))
        assertEquals(false, cleaned.substringBefore("```").replace("`val luas = p * l`", "").contains('*'))

        // Streaming with split `*` chunks
        val streamer = com.example.data.chat.StreamingStarSanitizer()
        assertEquals("", streamer.appendChunk("*"))
        assertEquals("- butir satu", streamer.appendChunk(" butir satu"))
        assertEquals("- butir satu\nHalo ", streamer.appendChunk("\nHalo *"))
        assertEquals("- butir satu\nHalo mengangguk", streamer.appendChunk("mengangguk*"))
        assertEquals(
            "- butir satu\nHalo mengangguk\n```c\nint p = 2 * 3;\n```",
            streamer.appendChunk("\n```c\nint p = 2 * 3;\n```"),
        )
        assertEquals(
            "- butir satu\nHalo mengangguk\n```c\nint p = 2 * 3;\n```",
            streamer.finish("stop"),
        )
    }

    @Test
    fun truncationAndFormatPromptPlacementWorkWithoutStars() {
        // Sentence-boundary truncation when finish_reason == "length"
        assertEquals(
            "Kalimat satu.",
            com.example.data.chat.bersihkanDanRapikanBalasan(
                "Kalimat satu. Kalimat kedua terpot",
                "length",
            ),
        )
        assertEquals(
            "Pertama selesai!",
            com.example.data.chat.bersihkanDanRapikanBalasan(
                "*Pertama* selesai! Ini terpotong di teng",
                "length",
            ),
        )
        assertEquals(
            "Versi v1.0 siap dipakai. Lanjut ke langkah",
            com.example.data.chat.bersihkanDanRapikanBalasan(
                "Versi v1.0 siap dipakai. Lanjut ke langkah",
                "stop",
            ),
        )

        // Roleplay prompt preserves adult-character/safety rules, omits asterisk allowance, and appends format rules at end
        val rpPrompt = com.example.data.roleplay.RoleplayPromptBuilder.buildSystemPrompt(
            mode = com.example.data.roleplay.RoleplayMode.SUCCUBUS,
            profile = com.example.data.roleplay.RoleplayWritingProfile.HYDROGEN_NARRATIVE,
        )
        assertEquals(false, rpPrompt.contains("*...*"))
        assertEquals(true, rpPrompt.contains("karakter dewasa bernama Kafka"))
        assertEquals(true, rpPrompt.contains("Jangan membuat konten seksual eksplisit atau kekerasan ekstrem"))
        assertEquals(
            true,
            rpPrompt.endsWith(com.example.data.roleplay.RoleplayPromptBuilder.ROLEPLAY_FORMAT_RULES),
        )
    }

    @Test
    fun githubRepositoryStrictUrlValidationAndMetadataParsing() {
        val repoUtil = com.example.data.github.GithubRepository

        // Strict https://github.com/ check
        assertEquals(true, repoUtil.isStrictGithubUrl("https://github.com/pemilik/repo"))
        assertEquals(false, repoUtil.isStrictGithubUrl("http://github.com/pemilik/repo"))
        assertEquals(false, repoUtil.isStrictGithubUrl("https://gist.github.com/pemilik/123"))
        assertEquals(false, repoUtil.isStrictGithubUrl("https://evil.com/github.com/pemilik/repo"))
        assertEquals(false, repoUtil.isStrictGithubUrl("https://ghp_secret@github.com/pemilik/repo"))
        assertEquals(false, repoUtil.isStrictGithubUrl("javascript:alert(1)"))
        assertEquals(false, repoUtil.isStrictGithubUrl("file:///etc/passwd"))

        // Token stripping from remote URLs
        val parsedTokenRemote = repoUtil.parseGithubRemote("https://x-access-token:ghp_123456@github.com/alice/my-app.git")
        assertEquals("alice/my-app", parsedTokenRemote?.fullName)
        assertEquals("https://github.com/alice/my-app", parsedTokenRemote?.httpsUrl)
        assertEquals(false, parsedTokenRemote?.httpsUrl?.contains("ghp_123456") == true)

        val parsedSshRemote = repoUtil.parseGithubRemote("git@github.com:alice/my-app.git")
        assertEquals("alice/my-app", parsedSshRemote?.fullName)
        assertEquals("https://github.com/alice/my-app", parsedSshRemote?.httpsUrl)

        // Git config + HEAD + packed-refs + status determination
        val gitConfig = """
            [core]
            	repositoryformatversion = 0
            [remote "origin"]
            	url = https://secret_token@github.com/alice/my-app.git
            	fetch = +refs/heads/*:refs/remotes/origin/*
        """.trimIndent()
        val rawOrigin = repoUtil.extractRemoteOriginUrlFromGitConfig(gitConfig)
        assertEquals("https://secret_token@github.com/alice/my-app.git", rawOrigin)

        val (branch, directSha) = repoUtil.parseHeadRef("ref: refs/heads/main\n")
        assertEquals("main", branch)
        assertEquals(null, directSha)

        val packedRefs = """
            # pack-refs with: peeled fully-peeled sorted
            1111111222222233333334444444555555566666 refs/heads/main
            9999999888888877777776666666555555544444 refs/remotes/origin/main
            aaaaaaa111111122222223333333444444455555 refs/tags/v1.4.2
            ^1111111222222233333334444444555555566666
        """.trimIndent()
        val localSha = repoUtil.resolveRefFromPackedRefs(packedRefs, "refs/heads/main")
        val remoteSha = repoUtil.resolveRefFromPackedRefs(packedRefs, "refs/remotes/origin/main")
        val tag = repoUtil.extractHighestTagFromPackedRefs(packedRefs, localSha)
        assertEquals("1111111222222233333334444444555555566666", localSha)
        assertEquals("v1.4.2", tag)

        val (statusUpdate, updateNote) = repoUtil.determineRepoStatus("main", localSha, remoteSha, remoteUrlValid = true)
        assertEquals("update", statusUpdate)
        assertEquals(true, updateNote.contains("Dipasang lokal"))
        val (statusOk, termuxNote) = repoUtil.determineRepoStatus("main", localSha, localSha, remoteUrlValid = true, isTermux = true)
        assertEquals("ok", statusOk)
        assertEquals(true, termuxNote.contains("Dipasang lokal (Termux)"))
        val (statusErr, _) = repoUtil.determineRepoStatus("main", localSha, localSha, remoteUrlValid = false)
        assertEquals("error", statusErr)

        // Merging local and non-local repos deduplicates matching owner/repo cleanly
        val localItems = listOf(
            com.example.data.github.GithubRepoItem(
                nama = "owner/local-tool",
                url = "https://github.com/owner/local-tool",
                versi = "v1.0",
                catatan = "Dipasang lokal • Cabang main",
                tanggal = "10:00:00",
                status = "ok",
                isLocal = true,
            ),
            com.example.data.github.GithubRepoItem(
                nama = "togg53192-cmd/jailbreaks",
                url = "https://github.com/togg53192-cmd/jailbreaks",
                versi = "abc1234",
                catatan = "Dipasang lokal (Termux) • Cabang main",
                tanggal = "11:00:00",
                status = "ok",
                termuxPath = "/data/data/com.termux/files/home/jailbreaks",
                isLocal = true,
            ),
        )
        val nonLocalItems = listOf(
            com.example.data.github.GithubRepoItem(
                nama = "togg53192-cmd/jailbreaks",
                url = "https://github.com/togg53192-cmd/jailbreaks",
                versi = "Gemini-Hydrogen.md",
                catatan = "Terpasang di apk (tidak dipasang lokal) • Chat biasa & Roleplay",
                tanggal = "",
                status = "ok",
                isLocal = false,
            ),
        )
        val merged = repoUtil.mergeLocalAndNonLocalRepos(localItems, nonLocalItems)
        assertEquals(2, merged.size)
        val mergedJb = merged.first { it.nama == "togg53192-cmd/jailbreaks" }
        assertEquals(true, mergedJb.isLocal)
        assertEquals(true, mergedJb.catatan.contains("Dipasang lokal & di apk"))
    }

    @Test
    fun horoscopeDailyCalculationCovers12SignsRange40To99AndDayRollover() {
        assertEquals(12, com.example.data.home.ZodiacSign.entries.size)
        assertEquals(
            listOf(
                "aries", "taurus", "gemini", "cancer", "leo", "virgo",
                "libra", "scorpio", "sagittarius", "capricorn", "aquarius", "pisces",
            ),
            com.example.data.home.ZodiacSign.entries.map { it.id },
        )
        assertEquals(null, com.example.data.home.ZodiacSign.fromIdOrNull(null))
        assertEquals(null, com.example.data.home.ZodiacSign.fromIdOrNull(""))
        assertEquals(null, com.example.data.home.ZodiacSign.fromIdOrNull("ophiuchus"))
        assertEquals(
            com.example.data.home.ZodiacSign.LEO,
            com.example.data.home.ZodiacSign.fromIdOrNull("  Leo "),
        )

        val today = java.time.LocalDate.of(2026, 12, 6)
        val tomorrow = java.time.LocalDate.of(2026, 12, 7)

        com.example.data.home.ZodiacSign.entries.forEach { sign ->
            val first = com.example.data.home.HoroscopeCalculator.calculateDaily(sign, today)
            val second = com.example.data.home.HoroscopeCalculator.calculateDaily(sign, today)
            assertEquals(first, second)
            assertEquals(true, first.lovePercent in 40..99)
            assertEquals(true, first.careerPercent in 40..99)
            assertEquals(true, first.moneyPercent in 40..99)
            assertEquals(true, sign.glyph.endsWith("\uFE0E"))
        }

        // Across 12 signs, next day changes percentages cleanly
        val anyChangedTomorrow = com.example.data.home.ZodiacSign.entries.any { sign ->
            val d1 = com.example.data.home.HoroscopeCalculator.calculateDaily(sign, today)
            val d2 = com.example.data.home.HoroscopeCalculator.calculateDaily(sign, tomorrow)
            d1.lovePercent != d2.lovePercent ||
                d1.careerPercent != d2.careerPercent ||
                d1.moneyPercent != d2.moneyPercent
        }
        assertEquals(true, anyChangedTomorrow)

        // Default AppSettings leaves horoscope unselected (null) in Settings while Home displays Leo visually
        assertEquals(null, com.example.data.settings.AppSettings().selectedZodiacId)
    }

    @Test
    fun appThemeModeDefaultsNormalAndNormalizesInputsCleanly() {
        assertEquals(
            com.example.data.settings.AppThemeMode.NORMAL,
            com.example.data.settings.AppSettings().themeMode,
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.NORMAL,
            com.example.data.settings.AppThemeMode.fromId(null),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.NORMAL,
            com.example.data.settings.AppThemeMode.fromId("unknown"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.BIKINI,
            com.example.data.settings.AppThemeMode.fromId("  BiKiNi "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WITCH,
            com.example.data.settings.AppThemeMode.fromId("  WiTcH "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WITCH,
            com.example.data.settings.AppThemeMode.fromId("penyihir"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.CHRISTMAS,
            com.example.data.settings.AppThemeMode.fromId("  ChRiStMaS "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.CHRISTMAS,
            com.example.data.settings.AppThemeMode.fromId("natal"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.DRAGON,
            com.example.data.settings.AppThemeMode.fromId("  DrAgOn "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.DRAGON,
            com.example.data.settings.AppThemeMode.fromId("naga"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.COW,
            com.example.data.settings.AppThemeMode.fromId("  CoW "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.COW,
            com.example.data.settings.AppThemeMode.fromId("sapi"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.YUKATA,
            com.example.data.settings.AppThemeMode.fromId("  YuKaTa "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WEDDING,
            com.example.data.settings.AppThemeMode.fromId("  WeDdInG "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WEDDING,
            com.example.data.settings.AppThemeMode.fromId("nikah 1"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WEDDING_2,
            com.example.data.settings.AppThemeMode.fromId(" 2 "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WEDDING_2,
            com.example.data.settings.AppThemeMode.fromId("nikah 2"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.APHRODITE,
            com.example.data.settings.AppThemeMode.fromId("  ApHrOdItE "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.MANAJER,
            com.example.data.settings.AppThemeMode.fromId("  MaNaJeR "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.NUN,
            com.example.data.settings.AppThemeMode.fromId("  NuN "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.POLISI,
            com.example.data.settings.AppThemeMode.fromId("  PoLiSi "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.QIPAO,
            com.example.data.settings.AppThemeMode.fromId("  QiPaO "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.SUSTER,
            com.example.data.settings.AppThemeMode.fromId("  SuStEr "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.TOMBOY,
            com.example.data.settings.AppThemeMode.fromId("  ToMbOy "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.AKADEMI,
            com.example.data.settings.AppThemeMode.fromId("  AkAdEmI "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.ACHERON,
            com.example.data.settings.AppThemeMode.fromId("  AcHeRoN "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.CYBERSOLDIER,
            com.example.data.settings.AppThemeMode.fromId("  CyBeRsOlDiEr "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.CYBERSOLDIER,
            com.example.data.settings.AppThemeMode.fromId("cyber soldier"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.HACHISAKU,
            com.example.data.settings.AppThemeMode.fromId("  HaChIsAkU "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.IMPERIAL,
            com.example.data.settings.AppThemeMode.fromId("  ImPeRiAl "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.IMPERIAL,
            com.example.data.settings.AppThemeMode.fromId("imperial elegance"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.KAFKA,
            com.example.data.settings.AppThemeMode.fromId("  KaFkA "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.MAID,
            com.example.data.settings.AppThemeMode.fromId("  MaId "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.MEDEA,
            com.example.data.settings.AppThemeMode.fromId("  MeDeA "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.RAIDEN,
            com.example.data.settings.AppThemeMode.fromId("  RaIdEn "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.RAIDEN,
            com.example.data.settings.AppThemeMode.fromId("raiden shogun"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.RAMIELLE,
            com.example.data.settings.AppThemeMode.fromId("  RaMiElLe "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.ARLECHINO,
            com.example.data.settings.AppThemeMode.fromId("  ArLeChInO "),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.BLACKCRIMSON,
            com.example.data.settings.AppThemeMode.fromId("black crimson"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.GOTHICNUN,
            com.example.data.settings.AppThemeMode.fromId("gothic nun"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.OFFICELADY,
            com.example.data.settings.AppThemeMode.fromId("office lady"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.OFFICETEMP,
            com.example.data.settings.AppThemeMode.fromId("office temptations"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.WINTERQUEEN,
            com.example.data.settings.AppThemeMode.fromId("winter queen"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.FATAL,
            com.example.data.settings.AppThemeMode.fromId("fatal command"),
        )
        assertEquals(
            com.example.data.settings.AppThemeMode.SHADOW,
            com.example.data.settings.AppThemeMode.fromId("shadow operative"),
        )
        assertEquals(41, com.example.data.settings.AppThemeMode.entries.size)
        assertEquals(
            com.example.data.settings.LastUsedMenu.THEME,
            com.example.data.settings.LastUsedMenu.fromId("theme"),
        )
        assertEquals(
            "file:///android_asset/menu/theme.html",
            com.example.data.security.MenuWebViewConfig.THEME_URL,
        )
        assertEquals(
            "file:///android_asset/menu/home_banner_slide.html",
            com.example.data.security.MenuWebViewConfig.HOME_BANNER_SLIDE_URL,
        )
        assertEquals(
            "file:///android_asset/menu/home_side_slide.html",
            com.example.data.security.MenuWebViewConfig.HOME_SIDE_SLIDE_URL,
        )
        assertEquals("normal", com.example.data.settings.ThemeStorage.normalizeMode(null))
        assertEquals("normal", com.example.data.settings.ThemeStorage.normalizeMode("dark"))
        assertEquals("bikini", com.example.data.settings.ThemeStorage.normalizeMode("  BiKiNi "))
        assertEquals("witch", com.example.data.settings.ThemeStorage.normalizeMode("  WITCH "))
        assertEquals("witch", com.example.data.settings.ThemeStorage.normalizeMode("penyihir"))
        assertEquals("christmas", com.example.data.settings.ThemeStorage.normalizeMode("  Christmas "))
        assertEquals("christmas", com.example.data.settings.ThemeStorage.normalizeMode("natal"))
        assertEquals("dragon", com.example.data.settings.ThemeStorage.normalizeMode("  DRAGON "))
        assertEquals("dragon", com.example.data.settings.ThemeStorage.normalizeMode("naga"))
        assertEquals("cow", com.example.data.settings.ThemeStorage.normalizeMode("  COW "))
        assertEquals("cow", com.example.data.settings.ThemeStorage.normalizeMode("sapi"))
        assertEquals("yukata", com.example.data.settings.ThemeStorage.normalizeMode("  Yukata "))
        assertEquals("wedding", com.example.data.settings.ThemeStorage.normalizeMode("  WEDDING "))
        assertEquals("wedding", com.example.data.settings.ThemeStorage.normalizeMode("nikah 1"))
        assertEquals("2", com.example.data.settings.ThemeStorage.normalizeMode(" 2 "))
        assertEquals("2", com.example.data.settings.ThemeStorage.normalizeMode("nikah 2"))
        assertEquals("aphrodite", com.example.data.settings.ThemeStorage.normalizeMode("  Aphrodite "))
        assertEquals("manajer", com.example.data.settings.ThemeStorage.normalizeMode("  Manajer "))
        assertEquals("nun", com.example.data.settings.ThemeStorage.normalizeMode("  Nun "))
        assertEquals("polisi", com.example.data.settings.ThemeStorage.normalizeMode("  Polisi "))
        assertEquals("qipao", com.example.data.settings.ThemeStorage.normalizeMode("  Qipao "))
        assertEquals("suster", com.example.data.settings.ThemeStorage.normalizeMode("  Suster "))
        assertEquals("tomboy", com.example.data.settings.ThemeStorage.normalizeMode("  Tomboy "))
        assertEquals("akademi", com.example.data.settings.ThemeStorage.normalizeMode("  Akademi "))
        assertEquals("acheron", com.example.data.settings.ThemeStorage.normalizeMode("  Acheron "))
        assertEquals("cybersoldier", com.example.data.settings.ThemeStorage.normalizeMode("cyber soldier"))
        assertEquals("hachisaku", com.example.data.settings.ThemeStorage.normalizeMode("  Hachisaku "))
        assertEquals("imperial", com.example.data.settings.ThemeStorage.normalizeMode("imperial elegance"))
        assertEquals("kafka", com.example.data.settings.ThemeStorage.normalizeMode("  Kafka "))
        assertEquals("maid", com.example.data.settings.ThemeStorage.normalizeMode("  Maid "))
        assertEquals("medea", com.example.data.settings.ThemeStorage.normalizeMode("  Medea "))
        assertEquals("raiden", com.example.data.settings.ThemeStorage.normalizeMode("raiden shogun"))
        assertEquals("ramielle", com.example.data.settings.ThemeStorage.normalizeMode("  Ramielle "))
        assertEquals("arlechino", com.example.data.settings.ThemeStorage.normalizeMode("  Arlechino "))
        assertEquals("columbina", com.example.data.settings.ThemeStorage.normalizeMode("  Columbina "))
        assertEquals("pure", com.example.data.settings.ThemeStorage.normalizeMode("  Pure "))
        assertEquals("tactical", com.example.data.settings.ThemeStorage.normalizeMode("  Tactical "))
        assertEquals("tsaritsa", com.example.data.settings.ThemeStorage.normalizeMode("  Tsaritsa "))
        assertEquals("blackcrimson", com.example.data.settings.ThemeStorage.normalizeMode("black crimson"))
        assertEquals("gothicnun", com.example.data.settings.ThemeStorage.normalizeMode("gothic nun"))
        assertEquals("officelady", com.example.data.settings.ThemeStorage.normalizeMode("office lady"))
        assertEquals("officetemp", com.example.data.settings.ThemeStorage.normalizeMode("office temptations"))
        assertEquals("winterqueen", com.example.data.settings.ThemeStorage.normalizeMode("winter queen"))
        assertEquals("crimson", com.example.data.settings.ThemeStorage.normalizeMode("  Crimson "))
        assertEquals("fatal", com.example.data.settings.ThemeStorage.normalizeMode("fatal command"))
        assertEquals("nocturnal", com.example.data.settings.ThemeStorage.normalizeMode("  Nocturnal "))
        assertEquals("seductive", com.example.data.settings.ThemeStorage.normalizeMode("  Seductive "))
        assertEquals("shadow", com.example.data.settings.ThemeStorage.normalizeMode("shadow operative"))
        assertEquals(
            R.drawable.latar_bikini,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.BIKINI,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_witch,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.WITCH,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_christmas,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.CHRISTMAS,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_dragon,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.DRAGON,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_cow,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.COW,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_yukata,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.YUKATA,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_wedding,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.WEDDING,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_wedding_2,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.WEDDING_2,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_aphrodite,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.APHRODITE,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_manajer,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.MANAJER,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_nun,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.NUN,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_polisi,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.POLISI,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_qipao,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.QIPAO,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_suster,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.SUSTER,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_tomboy,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.TOMBOY,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_akademi,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.AKADEMI,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_acheron,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.ACHERON,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_cybersoldier,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.CYBERSOLDIER,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_hachisaku,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.HACHISAKU,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_imperial,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.IMPERIAL,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_kafka,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.KAFKA,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_maid,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.MAID,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_medea,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.MEDEA,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_raiden,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.RAIDEN,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            R.drawable.latar_ramielle,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.RAMIELLE,
                R.drawable.latar_halaman,
            ),
        )
        listOf(
            com.example.data.settings.AppThemeMode.ARLECHINO to R.drawable.latar_arlechino,
            com.example.data.settings.AppThemeMode.COLUMBINA to R.drawable.latar_columbina,
            com.example.data.settings.AppThemeMode.PURE to R.drawable.latar_pure,
            com.example.data.settings.AppThemeMode.TACTICAL to R.drawable.latar_tactical,
            com.example.data.settings.AppThemeMode.TSARITSA to R.drawable.latar_tsaritsa,
            com.example.data.settings.AppThemeMode.BLACKCRIMSON to R.drawable.latar_blackcrimson,
            com.example.data.settings.AppThemeMode.GOTHICNUN to R.drawable.latar_gothicnun,
            com.example.data.settings.AppThemeMode.OFFICELADY to R.drawable.latar_officelady,
            com.example.data.settings.AppThemeMode.OFFICETEMP to R.drawable.latar_officetemp,
            com.example.data.settings.AppThemeMode.WINTERQUEEN to R.drawable.latar_winterqueen,
            com.example.data.settings.AppThemeMode.CRIMSON to R.drawable.latar_crimson,
            com.example.data.settings.AppThemeMode.FATAL to R.drawable.latar_fatal,
            com.example.data.settings.AppThemeMode.NOCTURNAL to R.drawable.latar_nocturnal,
            com.example.data.settings.AppThemeMode.SEDUCTIVE to R.drawable.latar_seductive,
            com.example.data.settings.AppThemeMode.SHADOW to R.drawable.latar_shadow,
        ).forEach { (mode, drawable) ->
            assertEquals(
                drawable,
                com.example.data.settings.ThemeStorage.wallpaperOrDefault(mode, R.drawable.latar_halaman),
            )
        }
        assertEquals(
            R.drawable.latar_halaman,
            com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                com.example.data.settings.AppThemeMode.NORMAL,
                R.drawable.latar_halaman,
            ),
        )
        assertEquals(
            null,
            com.example.data.settings.ThemeStorage.themedWallpaperOrNull(
                com.example.data.settings.AppThemeMode.NORMAL,
            ),
        )
        assertEquals(true, com.example.data.security.MenuWebViewConfig.isAllowedBridgeUrl("file:///android_asset/Normal/Menu/security.html"))
        assertEquals(true, com.example.data.security.MenuWebViewConfig.isAllowedBridgeUrl("file:///android_asset/Bikini/Menu/security.html?theme=bikini"))
        assertEquals(true, com.example.data.security.MenuWebViewConfig.isAllowedBridgeUrl("file:///android_asset/Normal.html"))
        assertEquals(true, com.example.data.security.MenuWebViewConfig.isAllowedBridgeUrl("file:///android_asset/Bikini_1.html"))
    }

    @Test
    fun immediateThemeOverridePreventsStaleStoredModeReversion() {
        kotlinx.coroutines.runBlocking {
            val storedFlow = kotlinx.coroutines.flow.MutableStateFlow(
                com.example.data.settings.AppSettings(
                    themeMode = com.example.data.settings.AppThemeMode.NORMAL,
                ),
            )
            val immediateFlow = kotlinx.coroutines.flow.MutableStateFlow<com.example.data.settings.AppThemeMode?>(null)
            val combined = kotlinx.coroutines.flow.combine(storedFlow, immediateFlow) { stored, immediate ->
                if (immediate != null && stored.themeMode != immediate) {
                    stored.copy(themeMode = immediate)
                } else {
                    stored
                }
            }

            // Simulate user choosing Bikini on ThemeScreen before DataStore finishes writing
            immediateFlow.value = com.example.data.settings.AppThemeMode.BIKINI
            assertEquals(
                com.example.data.settings.AppThemeMode.BIKINI,
                combined.first().themeMode,
            )

            // Once DataStore persists Bikini and immediate override clears, Bikini stays active
            storedFlow.value = storedFlow.value.copy(themeMode = com.example.data.settings.AppThemeMode.BIKINI)
            immediateFlow.value = null
            assertEquals(
                com.example.data.settings.AppThemeMode.BIKINI,
                combined.first().themeMode,
            )

            // Switching back to Normal overrides stale stored Bikini immediately
            immediateFlow.value = com.example.data.settings.AppThemeMode.NORMAL
            assertEquals(
                com.example.data.settings.AppThemeMode.NORMAL,
                combined.first().themeMode,
            )
        }
    }

    @Test
    fun modelQuotaParserCountdownAndBarMathConnectToApiKeyAndModel() {
        val nowMs = 1_770_000_000_000L

        // 1. Scope key differentiates API keys and model IDs cleanly
        val scopeA = com.example.data.local.QuotaScopeKey.build(
            serverUrl = "http://127.0.0.1:20128/v1/",
            apiKey = "sk-key-one",
            modelName = "gemini/gemini-4-hydrogen",
        )
        val scopeB = com.example.data.local.QuotaScopeKey.build(
            serverUrl = "http://127.0.0.1:20128/v1",
            apiKey = "sk-key-two",
            modelName = "gemini/gemini-4-hydrogen",
        )
        val scopeC = com.example.data.local.QuotaScopeKey.build(
            serverUrl = "http://127.0.0.1:20128/v1",
            apiKey = "sk-key-one",
            modelName = "gpt-5",
        )
        assertEquals(true, scopeA != scopeB)
        assertEquals(true, scopeA != scopeC)
        assertEquals(true, scopeA.endsWith("|gemini/gemini-4-hydrogen"))
        assertEquals("gemini", com.example.data.local.QuotaScopeKey.extractProviderPrefix("gemini/gemini-4-hydrogen"))

        // 2. Duration parser handles concatenated Gemini/Go durations and natural language
        assertEquals(3_723_000L, com.example.data.local.ModelQuotaParser.parseDurationToMs("1h2m3s"))
        assertEquals(900_000L, com.example.data.local.ModelQuotaParser.parseDurationToMs("Please retry in 15 minutes."))
        assertEquals(42_500L, com.example.data.local.ModelQuotaParser.parseDurationToMs("42.5s"))

        // 3. Live 9Router 4h rate-limit headers sync into token bar
        val snap = com.example.data.local.ModelQuotaParser.parseHeadersSnapshot(
            headers = mapOf(
                "X-RateLimit-Limit-4h" to "100000",
                "X-RateLimit-Remaining-4h" to "25000",
                "X-RateLimit-Reset-4h" to "1200",
            ),
            nowMs = nowMs,
        )
        assertEquals(100_000L, snap?.limitTokens)
        assertEquals(25_000L, snap?.remainingTokens)
        assertEquals(75_000L, snap?.usedTokens)
        assertEquals(nowMs + 1_200_000L, snap?.resetAtEpochMs)
        assertEquals(false, snap?.hasExplicitZeroRemaining)

        // 4. HTTP 429 error with Retry-After + X-Credits-Remaining: 0 forces full local bars empty (0%) + countdown
        val exhaustedStatus = com.example.data.local.ModelQuotaParser.parseErrorQuotaExhaustion(
            scopeKey = scopeA,
            modelName = "gemini/gemini-4-hydrogen",
            httpCode = 429,
            rawBody = "Too Many Requests - quota exhausted, try again in 15 minutes",
            headers = mapOf(
                "X-Credits-Limit" to "200000",
                "X-Credits-Remaining" to "0",
                "Retry-After" to "3723",
            ),
            nowMs = nowMs,
            nextMidnightEpochMs = nowMs + 86_400_000L,
        )!!
        assertEquals(true, exhaustedStatus.isExhausted)
        assertEquals(200_000L, exhaustedStatus.providerLimitTokens)
        assertEquals(0L, exhaustedStatus.providerRemainingTokens)
        // Minimum reset time between body ("15 minutes" = 900s) and Retry-After ("3723" = 3723s)
        assertEquals(nowMs + 900_000L, exhaustedStatus.refillAtEpochMs)

        // Even with 0 local tokens used, the UI bar snaps to 0% empty + refill countdown inside bar
        val barStateExhausted = com.example.data.local.TokenBarQuotaMath.resolveBarState(
            localUsedTokens = 0L,
            localDailyLimit = 100_000L,
            modelQuota = exhaustedStatus,
            nowMs = nowMs,
        )
        assertEquals(true, barStateExhausted.isExhausted)
        assertEquals(true, barStateExhausted.isModelQuotaExhausted)
        assertEquals(0L, barStateExhausted.remainingTokens)
        assertEquals(0, barStateExhausted.remainingPercent)
        assertEquals(0f, barStateExhausted.remainingRatio, 0.0001f)
        assertEquals("00:15:00", barStateExhausted.countdownText)

        // 5. Countdown formatting handles >= 24h and sub-day cleanly
        assertEquals(
            "1h 02:03:04",
            com.example.data.local.TokenBarQuotaMath.formatRefillCountdown((86_400L + 7_384L) * 1000L),
        )
        assertEquals(
            "01:02:03",
            com.example.data.local.TokenBarQuotaMath.formatRefillCountdown(3_723_000L),
        )

        // 6. Once refillAtEpochMs is reached, bar automatically recovers to available quota
        val recoveredBar = com.example.data.local.TokenBarQuotaMath.resolveBarState(
            localUsedTokens = 10_000L,
            localDailyLimit = 100_000L,
            modelQuota = exhaustedStatus,
            nowMs = nowMs + 901_000L,
        )
        assertEquals(false, recoveredBar.isExhausted)
        assertEquals(90_000L, recoveredBar.remainingTokens)
        assertEquals(90, recoveredBar.remainingPercent)
    }

    @Test
    fun loadingThemeStorageValidationAtomicWriteAndStartupGateWorkCorrectly() {
        val storage = com.example.data.settings.LoadingStorage
        val gate = com.example.ui.screens.StartupLoadingGate

        // 1. Only IDs "1" (Aphrodite) and "2" (Normal) are accepted
        assertEquals("1", storage.normalizeIdOrNull("1"))
        assertEquals("2", storage.normalizeIdOrNull("2"))
        assertEquals(null, storage.normalizeIdOrNull("3"))
        assertEquals(null, storage.normalizeIdOrNull("normal"))
        assertEquals(null, storage.normalizeIdOrNull(""))
        assertEquals(null, storage.normalizeIdOrNull(null))

        // 2. Asset fallback mapping and 40-char name clamping
        assertEquals("loading/aphrodite.html", storage.assetPathForId("1"))
        assertEquals("loading/normal.html", storage.assetPathForId("2"))
        assertEquals("loading/normal.html", storage.assetPathForId("invalid"))
        assertEquals("Aphrodite", storage.normalizeName("1", "  "))
        assertEquals("Normal", storage.normalizeName("2", null))
        assertEquals(40, storage.normalizeName("1", "A".repeat(65)).length)

        // 3. HTML payload validation rejects blank, malformed, and >3MB inputs
        assertEquals(false, storage.isValidHtml(null))
        assertEquals(false, storage.isValidHtml("   "))
        assertEquals(false, storage.isValidHtml("<div>broken</div>"))
        val oversized = "<html><body>" + "x".repeat(storage.MAX_HTML_BYTES + 10) + "</body></html>"
        assertEquals(false, storage.isValidHtml(oversized))
        val validHtml = "<!doctype html><html><body>ok</body></html>"
        assertEquals(true, storage.isValidHtml(validHtml))

        // 4. Atomic write, valid read, corrupt fallback, and deleted file fallback
        val tempDir = java.nio.file.Files.createTempDirectory("loading_test_").toFile()
        try {
            val loadingSubdir = java.io.File(tempDir, "loading")
            assertEquals(true, storage.writeHtmlAtomicallyToDir(loadingSubdir, validHtml))
            val currentFile = java.io.File(loadingSubdir, "current.html")
            assertEquals(true, currentFile.exists())
            assertEquals(false, java.io.File(loadingSubdir, "current.html.tmp").exists())
            assertEquals(validHtml, storage.readHtmlWithFallbackFromDir(loadingSubdir) { "FALLBACK" })

            // Simulate corrupt file -> fallback returns built-in asset content
            currentFile.writeText("corrupted_partial_bytes")
            assertEquals("FALLBACK", storage.readHtmlWithFallbackFromDir(loadingSubdir) { "FALLBACK" })

            // Simulate missing file -> fallback returns built-in asset content
            currentFile.delete()
            assertEquals("FALLBACK", storage.readHtmlWithFallbackFromDir(loadingSubdir) { "FALLBACK" })
        } finally {
            tempDir.deleteRecursively()
        }

        // 5. Cold start gate requires BOTH menu ready & onLoadingDone, or 25s watchdog timeout (allows full 10s video + init)
        assertEquals(25_000L, gate.WATCHDOG_TIMEOUT_MS)
        assertEquals(false, gate.shouldCompleteSplash(isMenuReady = false, isLoadingDone = false, timedOut = false))
        assertEquals(false, gate.shouldCompleteSplash(isMenuReady = true, isLoadingDone = false, timedOut = false))
        assertEquals(false, gate.shouldCompleteSplash(isMenuReady = false, isLoadingDone = true, timedOut = false))
        assertEquals(true, gate.shouldCompleteSplash(isMenuReady = true, isLoadingDone = true, timedOut = false))
        assertEquals(true, gate.shouldCompleteSplash(isMenuReady = false, isLoadingDone = false, timedOut = true))

        // 6. 10s HD video with audio stream mapping, HTTP Range parsing, and HTML rewriting
        val responder = com.example.data.settings.LoadingMediaAssetResponder
        assertEquals(responder.URL_APHRODITE_MP4, responder.streamUrlForId("1"))
        assertEquals(responder.URL_NORMAL_MP4, responder.streamUrlForId("2"))
        assertEquals(R.raw.video_loading_aphrodite, responder.rawResForId("1"))
        assertEquals(R.raw.video_loading, responder.rawResForId("2"))
        assertEquals(R.raw.video_loading_aphrodite, responder.rawResForPath(responder.PATH_APHRODITE_MP4))
        assertEquals(R.raw.video_loading, responder.rawResForPath(responder.PATH_NORMAL_MP4))
        assertEquals(null, responder.rawResForPath("/raw/other.mp4"))

        assertEquals(
            com.example.data.settings.ParsedByteRange.FullContent,
            responder.parseByteRangeHeader(null, 10_000L),
        )
        assertEquals(
            com.example.data.settings.ParsedByteRange.Partial(
                com.example.data.settings.ByteRangeSlice(0L, 9_999L, 10_000L),
            ),
            responder.parseByteRangeHeader("bytes=0-", 10_000L),
        )
        assertEquals(
            com.example.data.settings.ParsedByteRange.Partial(
                com.example.data.settings.ByteRangeSlice(100L, 499L, 10_000L),
            ),
            responder.parseByteRangeHeader("bytes=100-499", 10_000L),
        )
        assertEquals(
            com.example.data.settings.ParsedByteRange.Partial(
                com.example.data.settings.ByteRangeSlice(9_500L, 9_999L, 10_000L),
            ),
            responder.parseByteRangeHeader("bytes=-500", 10_000L),
        )
        assertEquals(
            com.example.data.settings.ParsedByteRange.Unsatisfiable,
            responder.parseByteRangeHeader("bytes=10000-10050", 10_000L),
        )
        assertEquals(
            com.example.data.settings.ParsedByteRange.Unsatisfiable,
            responder.parseByteRangeHeader("bytes=500-100", 10_000L),
        )

        val rawAphroditeHtml = """<!doctype html><html><body><svg viewBox="40 40 1000 232"></svg><video id="vid" data-nama="Aphrodite" muted playsinline src="data:video/mp4;base64,AAAA"></video></body></html>"""
        val playableAphrodite = storage.preparePlayableHtml("1", rawAphroditeHtml)
        assertEquals(true, playableAphrodite.contains(responder.URL_APHRODITE_MP4))
        assertEquals(false, playableAphrodite.contains("data:video/mp4;base64"))
        assertEquals(false, Regex("""<video\b[^>]*\bmuted\b""").containsMatchIn(playableAphrodite))
        assertEquals(true, playableAphrodite.contains("Android.onNeedAudioFallback"))
        assertEquals(true, playableAphrodite.contains("""viewBox="16 40 960 232""""))
        assertEquals(false, playableAphrodite.contains("""viewBox="40 40 1000 232""""))

        val rawNormalHtml = """<!doctype html><html><body><svg viewBox="40 40 1000 232"></svg><video id="vid" data-nama="Normal" muted playsinline src="data:video/mp4;base64,BBBB"></video></body></html>"""
        val playableNormal = storage.preparePlayableHtml("2", rawNormalHtml)
        assertEquals(true, playableNormal.contains(responder.URL_NORMAL_MP4))
        assertEquals(false, playableNormal.contains("data:video/mp4;base64"))
        assertEquals(false, Regex("""<video\b[^>]*\bmuted\b""").containsMatchIn(playableNormal))
        assertEquals(true, playableNormal.contains("""viewBox="16 40 960 232""""))
        assertEquals("1", storage.detectLoadingIdFromHtml(rawAphroditeHtml))
        assertEquals("2", storage.detectLoadingIdFromHtml(rawNormalHtml))

        assertEquals("1", responder.previewIdForPath(responder.PATH_PREVIEW_APHRODITE_HTML))
        assertEquals("2", responder.previewIdForPath(responder.PATH_PREVIEW_NORMAL_HTML))
        assertEquals(null, responder.previewIdForPath("/loading/unknown.html"))
    }

    @Test
    fun `theme html uses new Theme-v2 41-card sheet with external JPEG assets and bridge`() {
        val themeFile = java.io.File("src/main/assets/menu/theme.html").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/menu/theme.html")
        val cardsDir = java.io.File("src/main/assets/menu/theme_cards").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/menu/theme_cards")
        val themeHtml = themeFile.readText(Charsets.UTF_8)

        assertEquals(true, themeHtml.length < 150_000)
        assertEquals(false, themeHtml.contains("data:image/"))
        assertEquals(true, themeHtml.contains("""id="cari""""))
        assertEquals(true, themeHtml.contains("""id="gbtn""""))
        assertEquals(true, themeHtml.contains("""id="glist""""))
        assertEquals(true, themeHtml.contains("""id="sbtn""""))
        assertEquals(true, themeHtml.contains("""id="slist""""))
        assertEquals(true, themeHtml.contains("Urutan awal"))
        assertEquals(true, themeHtml.contains("Genre A-Z"))
        assertEquals(true, themeHtml.contains("""id="apply""""))
        assertEquals(true, themeHtml.contains("Pakai theme ini"))
        assertEquals(true, themeHtml.contains("Theme sedang dipakai"))
        assertEquals(true, themeHtml.contains("position:sticky;bottom:"))
        assertEquals(false, themeHtml.contains("selectAndExit"))
        assertEquals(true, themeHtml.contains("""<button class="btn s" id="reset">Kembali ke normal</button>"""))
        assertEquals(true, themeHtml.contains("Android.getTheme()"))
        assertEquals(true, themeHtml.contains("Android.setThemeAndExit(next)"))
        assertEquals(true, themeHtml.contains("Android.openDrawer()"))
        assertEquals(true, themeHtml.contains("window.Theme="))
        assertEquals(true, themeHtml.contains("IntersectionObserver"))
        assertEquals(true, themeHtml.contains("Tema gagal dimuat, kembali ke Normal"))
        assertEquals(41, com.example.data.settings.AppThemeMode.entries.size)
        assertEquals(true, com.example.data.settings.ThemeStorage.isKnownModeId("normal"))
        assertEquals(true, com.example.data.settings.ThemeStorage.isKnownModeId("arlechino"))
        assertEquals(true, com.example.data.settings.ThemeStorage.isKnownModeId("shadow operative"))
        assertEquals(false, com.example.data.settings.ThemeStorage.isKnownModeId("tema_lama_dihapus"))

        com.example.data.settings.AppThemeMode.entries.forEach { mode ->
            assertEquals(true, themeHtml.contains("""id="c-${mode.id}""""))
            assertEquals(true, themeHtml.contains("""--card-${mode.id}:url("https://appassets.androidplatform.net/home-theme/${mode.id}/theme-card")"""))
            val cardFile = java.io.File(cardsDir, "${mode.id}.jpg")
            assertEquals(true, cardFile.exists() && cardFile.length() > 10_000L)
        }
    }

    @Test
    fun `loading storage rejects mismatched current html and falls back to expected id`() {
        val storage = com.example.data.settings.LoadingStorage
        val tempDir = java.nio.file.Files.createTempDirectory("loading_mismatch_test_").toFile()
        try {
            val loadingSubdir = java.io.File(tempDir, "loading")
            val normalHtml = """<!doctype html><html><body><video id="vid" data-nama="Normal"></video></body></html>"""
            val aphroditeHtml = """<!doctype html><html><body><video id="vid" data-nama="Aphrodite"></video></body></html>"""

            assertEquals(true, storage.writeHtmlAtomicallyToDir(loadingSubdir, normalHtml))
            assertEquals(
                normalHtml,
                storage.readHtmlWithFallbackFromDir(loadingSubdir, expectedId = storage.ID_NORMAL) { "APHRODITE_FALLBACK" },
            )
            assertEquals(
                "APHRODITE_FALLBACK",
                storage.readHtmlWithFallbackFromDir(loadingSubdir, expectedId = storage.ID_APHRODITE) { "APHRODITE_FALLBACK" },
            )

            assertEquals(true, storage.writeHtmlAtomicallyToDir(loadingSubdir, aphroditeHtml))
            assertEquals(
                aphroditeHtml,
                storage.readHtmlWithFallbackFromDir(loadingSubdir, expectedId = storage.ID_APHRODITE) { "NORMAL_FALLBACK" },
            )
            assertEquals(
                "NORMAL_FALLBACK",
                storage.readHtmlWithFallbackFromDir(loadingSubdir, expectedId = storage.ID_NORMAL) { "NORMAL_FALLBACK" },
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `loading stage prepares native exoplayer sync and html5 fallback for both modes`() {
        val storage = com.example.data.settings.LoadingStorage
        val rawAphrodite = """<!doctype html><html><body><div class="frame" id="frame"><video id="vid" data-nama="Aphrodite" muted playsinline src="data:video/mp4;base64,AAAA"></video></div></body></html>"""
        val rawNormal = """<!doctype html><html><body><div class="frame" id="frame"><video id="vid" data-nama="Normal" muted playsinline src="data:video/mp4;base64,BBBB"></video></div></body></html>"""

        listOf("1" to rawAphrodite, "2" to rawNormal).forEach { (id, raw) ->
            val html = storage.preparePlayableHtml(id, raw)
            assertEquals(true, html.contains("Android.isNativeVideoEnabled"))
            assertEquals(true, html.contains("Android.onNativeVideoStart"))
            assertEquals(true, html.contains("Android.onNativeFrameRect"))
            assertEquals(true, html.contains("window.__aisayaNativeTick"))
            assertEquals(true, html.contains("window.__aisayaFallbackToHtmlVideo"))
            assertEquals(true, html.contains("Android.onNeedAudioFallback"))
            assertEquals(true, html.contains("canplay"))
            assertEquals(true, html.contains("stalled"))
        }

        assertEquals(
            true,
            com.example.ui.screens.NormalizedFrameRect(0.05f, 0.25f, 0.90f, 0.28f, 0.045f).isValid,
        )
        assertEquals(
            false,
            com.example.ui.screens.NormalizedFrameRect(0f, 0f, 0f, 0.28f, 0.045f).isValid,
        )
        assertEquals(
            false,
            com.example.ui.screens.NormalizedFrameRect(0.1f, 0.1f, Float.NaN, 0.28f, 0.045f).isValid,
        )
    }

    @Test
    fun `home html contains bridges, 17 theme modes, and theme asset extractor works`() {
        assertEquals(
            "file:///android_asset/menu/home.html",
            com.example.data.security.MenuWebViewConfig.HOME_URL,
        )
        assertEquals("/home-theme/", com.example.data.settings.HomeThemeAssetResponder.PATH_PREFIX)

        val homeFile = java.io.File("src/main/assets/menu/home.html").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/menu/home.html")
        val homeHtml = homeFile.readText(Charsets.UTF_8)

        assertEquals(true, homeHtml.contains("window.Android.cekLokasi"))
        assertEquals(true, homeHtml.contains("window.setLokasi"))
        assertEquals(true, homeHtml.contains("window.Android.cekVersi9Router"))
        assertEquals(true, homeHtml.contains("window.setRouterVersion"))
        assertEquals(true, homeHtml.contains("window.Android.updateRouter"))
        assertEquals(true, homeHtml.contains("window.HomeSync"))
        assertEquals(true, homeHtml.contains("setSafeInsets"))
        assertEquals(true, homeHtml.contains("setRouterStatus"))
        assertEquals(true, homeHtml.contains("setCountdowns"))
        assertEquals(true, homeHtml.contains("setRecentMenus"))
        assertEquals(true, homeHtml.contains("setHoroscope"))

        com.example.data.settings.AppThemeMode.entries.forEach { mode ->
            assertEquals(
                true,
                homeHtml.contains("'${mode.id}'"),
            )
        }

        val bannerFile = java.io.File("src/main/assets/menu/home_banner_slide.html").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/menu/home_banner_slide.html")
        val sideFile = java.io.File("src/main/assets/menu/home_side_slide.html").takeIf { it.exists() }
            ?: java.io.File("app/src/main/assets/menu/home_side_slide.html")

        // Ensure home.html does not embed stale inline slider images for normal/bikini
        assertEquals(false, homeHtml.contains("\"home-hero-1\":\"data:image/"))
        assertEquals(false, homeHtml.contains("\"home-hero-2\":\"data:image/"))
        assertEquals(false, homeHtml.contains("\"home-card-1\":\"data:image/"))
        assertEquals(false, homeHtml.contains("\"home-card-2\":\"data:image/"))

        com.example.data.settings.AppThemeMode.entries.map { it.id }.forEach { modeId ->
            val heroSlots = bannerFile.inputStream().use { stream ->
                com.example.data.settings.HomeThemeAssetResponder.extractModeDataUrisFromStream(stream, modeId)
            }
            assertEquals("Missing home-hero-1 for $modeId", true, heroSlots["home-hero-1"]?.startsWith("data:image/webp;base64,") == true)
            assertEquals("Missing home-hero-2 for $modeId", true, heroSlots["home-hero-2"]?.startsWith("data:image/webp;base64,") == true)

            val cardSlots = sideFile.inputStream().use { stream ->
                com.example.data.settings.HomeThemeAssetResponder.extractModeDataUrisFromStream(stream, modeId)
            }
            assertEquals("Missing home-card-1 for $modeId", true, cardSlots["home-card-1"]?.startsWith("data:image/webp;base64,") == true)
            assertEquals("Missing home-card-2 for $modeId", true, cardSlots["home-card-2"]?.startsWith("data:image/webp;base64,") == true)
        }
    }
}

