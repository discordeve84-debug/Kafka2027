package com.example.data.security

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.DocumentsContract
import android.security.NetworkSecurityPolicy
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.network.NineRouterApiClient
import com.example.data.network.UnauthProbeResult
import com.example.data.settings.ApiKeyStorageAudit
import com.example.data.settings.AppSettings
import com.example.data.settings.LocationMode
import com.example.data.settings.SettingsRepository
import com.example.termux.TermuxController
import com.example.termux.TermuxLogLevel
import com.example.termux.TermuxLogger
import com.example.util.AppCrashReporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttp
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URI
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

class SecurityScanner(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val apiClient: NineRouterApiClient,
) {
    private val probeHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .writeTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    suspend fun runHtmlSecurityScan(
        onStart: () -> Unit,
        onCheckRunning: (SecurityCategoryKey, Float, String) -> Unit,
        onCheckComplete: (SecurityCategoryOutcome, Float) -> Unit,
    ): List<SecurityCategoryOutcome> = withContext(Dispatchers.IO) {
        onStart()
        val categories = SecurityCategoryKey.entries
        val results = mutableListOf<SecurityCategoryOutcome>()
        val settingsSnapshot = runCatching { settingsRepository.settingsFlow.first() }
            .getOrDefault(AppSettings())

        categories.forEachIndexed { idx, category ->
            currentCoroutineContext().ensureActive()
            val startProgress = idx.toFloat() / categories.size.toFloat()
            val runningLabel = "Memeriksa: ${category.title}…"
            onCheckRunning(category, startProgress, runningLabel)

            val outcome = try {
                withTimeout(PER_CHECK_TIMEOUT_MS) {
                    when (category) {
                        SecurityCategoryKey.KONFIGURASI -> checkCategoryKonfigurasi(settingsSnapshot)
                        SecurityCategoryKey.KONEKSI -> checkCategoryKoneksi(settingsSnapshot)
                        SecurityCategoryKey.HERMES -> checkCategoryHermes(settingsSnapshot)
                        SecurityCategoryKey.LAYANAN -> checkCategoryLayanan()
                        SecurityCategoryKey.IZIN -> checkCategoryIzin(settingsSnapshot)
                        SecurityCategoryKey.KUNCI -> checkCategoryKunci(settingsSnapshot)
                        SecurityCategoryKey.INTEGRITAS -> checkCategoryIntegritas()
                        SecurityCategoryKey.LOG -> checkCategoryLog(settingsSnapshot.apiKey)
                    }
                }
            } catch (_: TimeoutCancellationException) {
                TermuxLogger.warn("Security", "Pemeriksaan ${category.key} melewati batas waktu 8 detik")
                SecurityCategoryOutcome(
                    key = category,
                    status = "waspada",
                    temuan = listOf("Pemeriksaan ${category.title} melewati batas waktu (8 detik)."),
                    saran = "Jalankan pindai ulang setelah layanan lokal atau folder selesai dimuat.",
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                val safeMsg = maskSensitiveInText(
                    t.localizedMessage ?: t.javaClass.simpleName,
                    settingsSnapshot.apiKey,
                )
                TermuxLogger.warn("Security", "Pemeriksaan ${category.key} gagal: $safeMsg")
                SecurityCategoryOutcome(
                    key = category,
                    status = "waspada",
                    temuan = listOf("Pemeriksaan ${category.title} mengalami gangguan: $safeMsg."),
                    saran = "Periksa kondisi layanan terkait lalu jalankan pindai ulang.",
                )
            }

            currentCoroutineContext().ensureActive()
            results += outcome
            val doneProgress = (idx + 1).toFloat() / categories.size.toFloat()
            val progressMsg = "Selesai ${idx + 1}/${categories.size}: ${category.title}"
            onCheckComplete(outcome, doneProgress)
            onCheckRunning(category, doneProgress, progressMsg)
        }

        results
    }

    private suspend fun checkCategoryKonfigurasi(settings: AppSettings): SecurityCategoryOutcome {
        val rawUrl = settings.serverUrl.trim()
        val parsedUri = runCatching { URI(rawUrl) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = parsedUri?.host?.lowercase(Locale.ROOT).orEmpty()
        val port = parsedUri?.port ?: -1
        val urlValid = rawUrl.isNotBlank() &&
            (scheme == "http" || scheme == "https") &&
            host.isNotBlank() &&
            (port == -1 || port in 1..65535)

        val hasApiKey = settings.apiKey.isNotBlank()
        val maskedKey = maskSecret(settings.apiKey)
        val modelName = settings.modelName.trim()
        val hasModel = modelName.isNotBlank()

        val temuan = mutableListOf<String>()
        if (urlValid) {
            temuan += "Alamat 9Router valid ($rawUrl)."
        } else {
            temuan += "Alamat 9Router tidak valid atau kosong ($rawUrl)."
        }

        if (hasApiKey) {
            temuan += "API key terisi ($maskedKey)."
        } else {
            temuan += "API key 9Router masih kosong."
        }

        var modelMissingFromServer = false
        if (!hasModel) {
            temuan += "Nama model belum diisi."
        } else if (urlValid) {
            val modelsRes = runCatching {
                withTimeout(4_000L) {
                    apiClient.fetchModels(rawUrl, settings.apiKey)
                }
            }.getOrNull()
            val models = modelsRes?.getOrNull()
            if (models != null && models.isNotEmpty()) {
                if (models.any { it.equals(modelName, ignoreCase = false) }) {
                    temuan += "Model '$modelName' terisi dan tersedia di 9Router (${models.size} model)."
                } else {
                    modelMissingFromServer = true
                    temuan += "Model '$modelName' tidak ditemukan di daftar ${models.size} model 9Router."
                }
            } else {
                temuan += "Model '$modelName' terisi (daftar model server tidak tersedia saat ini)."
            }
        } else {
            temuan += "Model '$modelName' terisi."
        }

        return when {
            !urlValid || !hasApiKey -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONFIGURASI,
                status = "bahaya",
                temuan = temuan,
                saran = "Buka Pengaturan, isi Alamat 9Router yang valid (http/https) dan masukkan API key.",
            )
            !hasModel || modelMissingFromServer -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONFIGURASI,
                status = "waspada",
                temuan = temuan,
                saran = "Pilih model yang tersedia lewat tombol Ambil daftar model di Pengaturan.",
            )
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONFIGURASI,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun checkCategoryKoneksi(settings: AppSettings): SecurityCategoryOutcome {
        val rawUrl = settings.serverUrl.trim()
        val parsedUri = runCatching { URI(rawUrl) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = parsedUri?.host?.lowercase(Locale.ROOT)
            ?.removePrefix("[")
            ?.removeSuffix("]")
            .orEmpty()
        val isLocal = host == "127.0.0.1" || host == "localhost" || host == "::1"

        if (rawUrl.isBlank() || (scheme != "http" && scheme != "https") || host.isBlank()) {
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONEKSI,
                status = "bahaya",
                temuan = listOf("Endpoint 9Router tidak dapat diuji karena URL tidak valid."),
                saran = "Perbaiki Alamat 9Router di Pengaturan (mis. http://127.0.0.1:20128/v1).",
            )
        }

        val endpoint = "${NineRouterApiClient.normalizeBaseUrl(rawUrl)}/models"
        val reqBuilder = Request.Builder()
            .url(endpoint)
            .get()
            .header("Accept", "application/json")
        if (settings.apiKey.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${settings.apiKey}")
        }

        val startMs = SystemClock.elapsedRealtime()
        return try {
            probeHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                val latencyMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                val body = response.body?.string().orEmpty()
                val temuan = mutableListOf<String>()

                when {
                    response.code == 401 || response.code == 403 -> {
                        temuan += "API key ditolak oleh 9Router (HTTP ${response.code}, ${latencyMs} ms)."
                        SecurityCategoryOutcome(
                            key = SecurityCategoryKey.KONEKSI,
                            status = "bahaya",
                            temuan = temuan,
                            saran = "Periksa kembali API key 9Router di Pengaturan dan pastikan token masih aktif.",
                        )
                    }
                    !response.isSuccessful -> {
                        val safeErr = maskSensitiveInText(
                            NineRouterApiClient.extractErrorMessage(body, response.code, response.message),
                            settings.apiKey,
                        )
                        temuan += "9Router merespons gagal ($safeErr) dalam $latencyMs ms."
                        SecurityCategoryOutcome(
                            key = SecurityCategoryKey.KONEKSI,
                            status = "bahaya",
                            temuan = temuan,
                            saran = "Periksa log 9Router di Termux untuk melihat penyebab error HTTP ${response.code}.",
                        )
                    }
                    else -> {
                        val modelCount = NineRouterApiClient.parseModelsResponse(body).size
                        temuan += "9Router merespons dalam $latencyMs ms ($modelCount model terbaca)."
                        val cleartextRemote = scheme == "http" && !isLocal
                        if (cleartextRemote) {
                            temuan += "Koneksi memakai HTTP tanpa TLS ke host non-lokal ($host)."
                        } else if (scheme == "https") {
                            temuan += "Sertifikat TLS HTTPS diverifikasi oleh sistem Android."
                        } else {
                            temuan += "Koneksi lokal di perangkat ($host)."
                        }

                        when {
                            cleartextRemote -> SecurityCategoryOutcome(
                                key = SecurityCategoryKey.KONEKSI,
                                status = "waspada",
                                temuan = temuan,
                                saran = "Gunakan HTTPS untuk alamat non-lokal atau arahkan kembali ke 127.0.0.1.",
                            )
                            latencyMs >= 1_500L -> {
                                temuan += "Latensi respons lambat (${latencyMs} ms, batas aman < 1500 ms)."
                                SecurityCategoryOutcome(
                                    key = SecurityCategoryKey.KONEKSI,
                                    status = "waspada",
                                    temuan = temuan,
                                    saran = "Periksa beban Termux atau koneksi jaringan agar latensi kembali cepat.",
                                )
                            }
                            else -> SecurityCategoryOutcome(
                                key = SecurityCategoryKey.KONEKSI,
                                status = "aman",
                                temuan = temuan,
                            )
                        }
                    }
                }
            }
        } catch (ssl: SSLHandshakeException) {
            val safe = maskSensitiveInText(ssl.localizedMessage ?: "Sertifikat TLS ditolak", settings.apiKey)
            SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONEKSI,
                status = "bahaya",
                temuan = listOf("Validasi sertifikat TLS/HTTPS gagal: $safe."),
                saran = "Pastikan sertifikat SSL server valid dan waktu perangkat sesuai.",
            )
        } catch (ssl: SSLPeerUnverifiedException) {
            val safe = maskSensitiveInText(ssl.localizedMessage ?: "Hostname TLS tidak cocok", settings.apiKey)
            SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONEKSI,
                status = "bahaya",
                temuan = listOf("Hostname sertifikat TLS tidak cocok: $safe."),
                saran = "Gunakan URL domain yang sesuai dengan sertifikat HTTPS server.",
            )
        } catch (ce: CertificateException) {
            val safe = maskSensitiveInText(ce.localizedMessage ?: "Sertifikat tidak tepercaya", settings.apiKey)
            SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONEKSI,
                status = "bahaya",
                temuan = listOf("Sertifikat HTTPS tidak tepercaya: $safe."),
                saran = "Periksa sertifikat server HTTPS sebelum mengirim API key.",
            )
        } catch (t: Throwable) {
            val safeMsg = maskSensitiveInText(
                t.localizedMessage ?: t.javaClass.simpleName,
                settings.apiKey,
            )
            SecurityCategoryOutcome(
                key = SecurityCategoryKey.KONEKSI,
                status = "bahaya",
                temuan = listOf("Gagal terhubung ke 9Router ($endpoint): $safeMsg."),
                saran = "Pastikan layanan 9Router di Termux aktif dan Alamat 9Router sudah benar.",
            )
        }
    }

    private fun checkCategoryHermes(settings: AppSettings): SecurityCategoryOutcome {
        val treeUriStr = settings.hermesTreeUri?.trim().orEmpty()
        val temuan = mutableListOf<String>()

        val freeMb = try {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            stat.availableBytes / (1024L * 1024L)
        } catch (_: Throwable) {
            -1L
        }

        if (treeUriStr.isBlank()) {
            temuan += "Folder Hermes belum dipilih di Pengaturan."
            if (freeMb >= 0L) {
                temuan += "Ruang penyimpanan kosong perangkat: ${freeMb} MB."
            }
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.HERMES,
                status = "bahaya",
                temuan = temuan,
                saran = "Buka Pengaturan → Folder Hermes dan pilih folder kerja via pemilih folder Android (SAF).",
            )
        }

        val treeUri = runCatching { Uri.parse(treeUriStr) }.getOrNull()
        if (treeUri == null) {
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.HERMES,
                status = "bahaya",
                temuan = listOf("URI folder Hermes tidak valid."),
                saran = "Pilih ulang Folder Hermes di menu Pengaturan.",
            )
        }

        val cr = context.contentResolver
        val persisted = runCatching { cr.persistedUriPermissions }.getOrDefault(emptyList())
        val matchedGrant = persisted.firstOrNull { it.uri == treeUri }
        val isRootUri = isStorageRootUri(treeUri)
        val rootDocId = settings.hermesRootDocumentId?.takeIf { it.isNotBlank() }
            ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()

        if (rootDocId.isNullOrBlank()) {
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.HERMES,
                status = "bahaya",
                temuan = listOf("Document ID folder Hermes tidak bisa dibaca."),
                saran = "Pilih ulang Folder Hermes lewat Pengaturan.",
            )
        }

        var canRead = false
        var itemCount = 0
        var totalLogBytes = 0L
        var logFileCount = 0
        var readError: String? = null

        try {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            cr.query(childrenUri, projection, null, null, null)?.use { cursor ->
                canRead = true
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (cursor.moveToNext() && itemCount < 250) {
                    itemCount++
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    if (name.endsWith(".log", ignoreCase = true)) {
                        logFileCount++
                        totalLogBytes += size
                    }
                }
            } ?: run {
                readError = "Penyedia dokumen mengembalikan hasil kosong (null)"
            }
        } catch (se: SecurityException) {
            readError = "Izin SAF tidak aktif atau dicabut (${se.localizedMessage ?: "SecurityException"})"
        } catch (t: Throwable) {
            readError = t.localizedMessage ?: t.javaClass.simpleName
        }

        if (!canRead) {
            temuan += "Folder Hermes (${settings.hermesFolderLabel.ifBlank { rootDocId }}) tidak bisa diakses: ${readError ?: "gagal"}."
            if (treeUriStr.contains("com.termux", ignoreCase = true)) {
                temuan += "Catatan Android: akses langsung /data/data/com.termux hanya dimungkinkan lewat DocumentProvider Termux."
            }
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.HERMES,
                status = "bahaya",
                temuan = temuan,
                saran = "Pilih ulang Folder Hermes di Pengaturan melalui SAF dan pastikan izin akses aktif.",
            )
        }

        temuan += "Folder Hermes terbaca (${settings.hermesFolderLabel.ifBlank { rootDocId }}, $itemCount entri di root)."
        temuan += if (logFileCount > 0) {
            "Ditemukan $logFileCount file .log (total ${formatBytesMbOrKb(totalLogBytes)})."
        } else {
            "Tidak ada file .log besar di root folder Hermes."
        }

        var writeProbeOk = false
        var writeProbeNote = ""
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val probeName = ".kafka_probe_${System.currentTimeMillis()}.tmp"
        var createdProbeUri: Uri? = null
        try {
            createdProbeUri = DocumentsContract.createDocument(cr, parentDocUri, "text/plain", probeName)
            if (createdProbeUri != null) {
                cr.openOutputStream(createdProbeUri, "wt")?.use { os ->
                    os.write("ok".toByteArray(Charsets.UTF_8))
                }
                val readBack = cr.openInputStream(createdProbeUri)?.use { ins ->
                    ins.bufferedReader().readText()
                }.orEmpty()
                writeProbeOk = readBack == "ok"
                if (!writeProbeOk) {
                    writeProbeNote = "isi file uji tidak terbaca kembali"
                }
            } else {
                writeProbeNote = "provider tidak mengizinkan pembuatan dokumen baru"
            }
        } catch (se: SecurityException) {
            writeProbeNote = if (matchedGrant?.isWritePermission == true) {
                "provider menolak penulisan file uji (${se.localizedMessage ?: "SecurityException"})"
            } else {
                "izin SAF saat ini hanya baca"
            }
        } catch (t: Throwable) {
            writeProbeNote = t.localizedMessage ?: t.javaClass.simpleName
        } finally {
            if (createdProbeUri != null) {
                runCatching { DocumentsContract.deleteDocument(cr, createdProbeUri) }
            }
        }

        if (writeProbeOk) {
            temuan += "Uji tulis & hapus file sementara berhasil (akses baca/tulis aktif)."
        } else {
            temuan += "Uji tulis folder terbatas: $writeProbeNote."
        }

        if (freeMb >= 0L) {
            temuan += "Ruang penyimpanan tersedia: $freeMb MB."
        }
        if (isRootUri) {
            temuan += "Izin SAF mencakup akar penyimpanan, bukan subfolder khusus."
        }

        val lowSpace = freeMb in 0L until 500L
        return when {
            !writeProbeOk || lowSpace || isRootUri -> {
                val saranParts = buildList {
                    if (!writeProbeOk) add("pilih ulang folder dengan izin tulis SAF bila butuh menulis file")
                    if (isRootUri) add("batasi akses ke satu subfolder khusus (mis. hermes)")
                    if (lowSpace) add("kosongkan ruang penyimpanan perangkat (> 500 MB)")
                }
                SecurityCategoryOutcome(
                    key = SecurityCategoryKey.HERMES,
                    status = "waspada",
                    temuan = temuan,
                    saran = saranParts.joinToString("; ").replaceFirstChar { it.uppercase() } + ".",
                )
            }
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.HERMES,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun checkCategoryLayanan(): SecurityCategoryOutcome {
        val termuxInstalled = TermuxController.isTermuxInstalled(context)
        val hasRunCmd = TermuxController.hasRunCommandPermission(context)
        val routerLoopback = isTcpPortReachable("127.0.0.1", 20128, timeoutMs = 1_000)
        val openCodeLoopback = isTcpPortReachable("127.0.0.1", 4096, timeoutMs = 1_000)

        val localIps = findLocalNonLoopbackIpv4Addresses()
        val lanExposedNoAuth = mutableListOf<String>()
        val lanExposedAuth = mutableListOf<String>()
        for (ip in localIps) {
            for (port in listOf(20128, 4096)) {
                if (isTcpPortReachable(ip, port, timeoutMs = 800)) {
                    val requiresAuth = probeHttpRequiresAuth("http://$ip:$port/")
                    if (requiresAuth == true) {
                        lanExposedAuth += "$ip:$port"
                    } else {
                        lanExposedNoAuth += "$ip:$port"
                    }
                }
            }
        }

        val openCodeLocalAuth = if (openCodeLoopback) {
            probeHttpRequiresAuth("http://127.0.0.1:4096/")
        } else {
            null
        }

        val temuan = mutableListOf<String>()
        temuan += if (termuxInstalled) {
            if (hasRunCmd) {
                "Termux terpasang dan izin RUN_COMMAND aktif."
            } else {
                "Termux terpasang, tetapi izin RUN_COMMAND belum diberikan."
            }
        } else {
            "Aplikasi Termux belum terpasang di perangkat."
        }
        temuan += "9Router (127.0.0.1:20128): ${if (routerLoopback) "aktif" else "tidak aktif"}."
        temuan += when {
            !openCodeLoopback -> "OpenCode Web (127.0.0.1:4096): tidak aktif saat dipindai."
            openCodeLocalAuth == true -> "OpenCode Web (127.0.0.1:4096): aktif dan meminta autentikasi."
            openCodeLocalAuth == false -> "OpenCode Web (127.0.0.1:4096): aktif di localhost tanpa kata sandi."
            else -> "OpenCode Web (127.0.0.1:4096): port terbuka di localhost."
        }
        if (lanExposedNoAuth.isNotEmpty()) {
            temuan += "BAHAYA: layanan terbuka ke jaringan tanpa kata sandi di ${lanExposedNoAuth.joinToString(", ")}."
        } else if (lanExposedAuth.isNotEmpty()) {
            temuan += "Layanan mendengarkan antarmuka jaringan (${lanExposedAuth.joinToString(", ")}) dengan autentikasi."
        } else if (localIps.isNotEmpty()) {
            temuan += "Port 20128 & 4096 tidak terbuka pada IP jaringan (${localIps.joinToString(", ")})."
        }

        return when {
            lanExposedNoAuth.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.LAYANAN,
                status = "bahaya",
                temuan = temuan,
                saran = "Ikat 9Router & OpenCode Web hanya ke 127.0.0.1 (localhost), bukan 0.0.0.0, atau aktifkan kata sandi wajib.",
            )
            lanExposedAuth.isNotEmpty() || !termuxInstalled || !hasRunCmd || !routerLoopback -> {
                val saran = when {
                    lanExposedAuth.isNotEmpty() -> "Batasi binding ke 127.0.0.1 agar tidak terbuka di Wi-Fi publik."
                    !termuxInstalled -> "Pasang Termux agar layanan lokal 9Router dapat dijalankan."
                    !hasRunCmd -> "Berikan izin RUN_COMMAND di Info Aplikasi → Izin Lainnya."
                    else -> "Nyalakan layanan 9Router di Termux jika ingin menjalankan AI secara lokal."
                }
                SecurityCategoryOutcome(
                    key = SecurityCategoryKey.LAYANAN,
                    status = "waspada",
                    temuan = temuan,
                    saran = saran,
                )
            }
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.LAYANAN,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun checkCategoryIzin(settings: AppSettings): SecurityCategoryOutcome {
        val packageName = context.packageName
        val requested = try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.toList().orEmpty()
        } catch (t: Throwable) {
            return SecurityCategoryOutcome(
                key = SecurityCategoryKey.IZIN,
                status = "waspada",
                temuan = listOf("Gagal membaca izin PackageManager: ${t.localizedMessage ?: t.javaClass.simpleName}."),
                saran = "Jalankan pindai ulang.",
            )
        }

        val internalPrefix = "$packageName."
        val filtered = requested.filter { it.isNotBlank() && !it.startsWith(internalPrefix) }.distinct()

        val highRiskFound = filtered.filter { it in HIGH_RISK_UNNEEDED_PERMISSIONS }
        val nonCoreFound = filtered.filter { it !in CORE_NEEDED_PERMISSIONS && it !in HIGH_RISK_UNNEEDED_PERMISSIONS }
        val locationUnused = settings.locationMode == LocationMode.OFF &&
            filtered.any {
                it == android.Manifest.permission.ACCESS_COARSE_LOCATION ||
                    it == android.Manifest.permission.ACCESS_FINE_LOCATION
            }

        val temuan = mutableListOf<String>()
        temuan += "Total ${filtered.size} izin sistem diminta di AndroidManifest."
        if (highRiskFound.isNotEmpty()) {
            temuan += "Izin sangat sensitif terdeteksi: ${highRiskFound.joinToString(", ") { shortPermName(it) }}."
        }
        val extraList = buildList {
            nonCoreFound.forEach { add(shortPermName(it)) }
            if (locationUnused) {
                if (filtered.contains(android.Manifest.permission.ACCESS_COARSE_LOCATION)) add("ACCESS_COARSE_LOCATION (Lokasi Mati)")
                if (filtered.contains(android.Manifest.permission.ACCESS_FINE_LOCATION)) add("ACCESS_FINE_LOCATION (Lokasi Mati)")
            }
        }.distinct()
        if (extraList.isNotEmpty()) {
            temuan += "Izin di luar kebutuhan inti: ${extraList.joinToString(", ")}."
        }
        if (filtered.contains(TermuxController.PERMISSION_RUN_COMMAND)) {
            val granted = TermuxController.hasRunCommandPermission(context)
            temuan += "Izin Termux RUN_COMMAND: ${if (granted) "diberikan" else "belum diberikan"}."
        }
        val hasRuntimeLoc = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        temuan += "Mode lokasi: ${settings.locationMode.label} (izin runtime: ${if (hasRuntimeLoc) "aktif" else "tidak aktif"})."

        return when {
            highRiskFound.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.IZIN,
                status = "bahaya",
                temuan = temuan,
                saran = "Cabut izin sensitif yang tidak diperlukan melalui Info Aplikasi Android.",
            )
            extraList.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.IZIN,
                status = "waspada",
                temuan = temuan,
                saran = "Izin lokasi di manifest tidak terpakai saat Lokasi Mati; pastikan izin runtime tetap nonaktif bila tidak digunakan.",
            )
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.IZIN,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private suspend fun checkCategoryKunci(settings: AppSettings): SecurityCategoryOutcome {
        val audit = settingsRepository.inspectRawApiKeyStorageState()
        val allowBackup = (context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        val policy = NetworkSecurityPolicy.getInstance()
        val globalCleartext = policy.isCleartextTrafficPermitted
        val localCleartext = policy.isCleartextTrafficPermitted("127.0.0.1")

        val leakLocations = scanInternalStorageAndLogsForLeaks(settings.apiKey)

        val temuan = mutableListOf<String>()
        when (audit) {
            ApiKeyStorageAudit.EMPTY -> temuan += "Belum ada API key yang disimpan di DataStore."
            ApiKeyStorageAudit.ENCRYPTED_V1 -> temuan += "API key terenkripsi dengan Android Keystore (awalan v1:)."
            ApiKeyStorageAudit.PLAINTEXT -> temuan += "BAHAYA: API key di DataStore tersimpan sebagai teks biasa!"
        }
        temuan += if (allowBackup) {
            "allowBackup=true aktif (data aplikasi bisa dicadangkan)."
        } else {
            "allowBackup=false (cadangan data otomatis dinonaktifkan)."
        }
        temuan += when {
            globalCleartext -> "usesCleartextTraffic aktif secara global di NetworkSecurityConfig."
            localCleartext -> "Cleartext HTTP dinonaktifkan global dan hanya diizinkan untuk 127.0.0.1."
            else -> "Cleartext HTTP dinonaktifkan sepenuhnya."
        }
        if (leakLocations.isNotEmpty()) {
            temuan += "Pola rahasia teks biasa ditemukan di: ${leakLocations.joinToString(", ")}."
        } else {
            temuan += "Tidak ada API key teks biasa ditemukan di file internal, SharedPreferences, atau log."
        }

        return when {
            audit == ApiKeyStorageAudit.PLAINTEXT || leakLocations.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KUNCI,
                status = "bahaya",
                temuan = temuan,
                saran = "Simpan ulang API key di Pengaturan agar terenkripsi Keystore, dan bersihkan log debug.",
            )
            allowBackup || globalCleartext -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KUNCI,
                status = "waspada",
                temuan = temuan,
                saran = "Matikan allowBackup dan cleartext HTTP global pada konfigurasi release.",
            )
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.KUNCI,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun checkCategoryIntegritas(): SecurityCategoryOutcome {
        val signatureDigest = getApkSigningSha256Prefix()
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val rootEvidence = detectRootIndicators()
        val emulatorEvidence = detectEmulatorIndicators()

        val webViewBridgeLocked = MenuWebViewConfig.JAVA_SCRIPT_ENABLED &&
            !MenuWebViewConfig.ALLOW_UNIVERSAL_ACCESS_FROM_FILE_URLS &&
            !MenuWebViewConfig.ALLOW_FILE_ACCESS_FROM_FILE_URLS &&
            MenuWebViewConfig.isAllowedBridgeUrl(MenuWebViewConfig.SECURITY_URL) &&
            MenuWebViewConfig.isAllowedBridgeUrl(MenuWebViewConfig.STATS_URL) &&
            !MenuWebViewConfig.isAllowedBridgeUrl("https://evil.example/page.html")

        val okhttpVersion = runCatching { OkHttp.VERSION }.getOrDefault("unknown")
        val okhttpOutdated = isOkHttpOlderThan(okhttpVersion, 4, 12)

        val temuan = mutableListOf<String>()
        if (signatureDigest != null) {
            temuan += "Tanda tangan APK terbaca (SHA-256: $signatureDigest…)."
        } else {
            temuan += "Gagal memverifikasi tanda tangan APK."
        }
        temuan += if (isDebuggable) {
            "FLAG_DEBUGGABLE aktif pada build ${BuildConfig.VERSION_NAME}."
        } else {
            "Build release tanpa FLAG_DEBUGGABLE (${BuildConfig.VERSION_NAME})."
        }
        if (rootEvidence.isNotEmpty()) {
            temuan += "Indikasi perangkat root terdeteksi: ${rootEvidence.joinToString(", ")}."
        } else {
            temuan += "Tidak ditemukan indikator root (su / test-keys)."
        }
        if (emulatorEvidence.isNotEmpty()) {
            temuan += "Aplikasi berjalan di lingkungan emulator (${emulatorEvidence.first()})."
        } else {
            temuan += "Berjalan di perangkat fisik (${Build.MODEL})."
        }
        temuan += if (webViewBridgeLocked) {
            "WebView JS bridge terkunci hanya untuk asset lokal (file:///android_asset/menu/, universalAccess=false)."
        } else {
            "Konfigurasi keamanan WebView bridge tidak ketat."
        }
        if (okhttpOutdated) {
            temuan += "Versi library OkHttp ($okhttpVersion) lebih lama dari rilis stabil 4.12.x."
        } else {
            temuan += "Library jaringan OkHttp $okhttpVersion mutakhir."
        }

        return when {
            signatureDigest == null || rootEvidence.isNotEmpty() || !webViewBridgeLocked -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.INTEGRITAS,
                status = "bahaya",
                temuan = temuan,
                saran = "Jalankan APK bertanda tangan resmi di perangkat non-root dengan WebView bridge khusus asset lokal.",
            )
            isDebuggable || emulatorEvidence.isNotEmpty() || okhttpOutdated -> {
                val reasons = buildList {
                    if (isDebuggable) add("gunakan build release untuk pemakaian harian")
                    if (okhttpOutdated) add("perbarui OkHttp dari $okhttpVersion ke >= 4.12.0")
                    if (emulatorEvidence.isNotEmpty()) add("uji juga di perangkat fisik non-emulator")
                }
                SecurityCategoryOutcome(
                    key = SecurityCategoryKey.INTEGRITAS,
                    status = "waspada",
                    temuan = temuan,
                    saran = reasons.joinToString("; ").replaceFirstChar { it.uppercase() } + ".",
                )
            }
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.INTEGRITAS,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun checkCategoryLog(knownApiKey: String): SecurityCategoryOutcome {
        val nowMs = System.currentTimeMillis()
        val cutoff24h = nowMs - TWENTY_FOUR_HOURS_MS
        val crashes24h = AppCrashReporter.getRecentCrashes24h(context, nowMs)
        val exitReasons = getHistoricalCrashesOrAnr24h(cutoff24h)
        val repeatedExceptions = scanRepeatedExceptionsInLogs(cutoff24h, knownApiKey)

        val temuan = mutableListOf<String>()
        if (crashes24h.isNotEmpty()) {
            val latest = crashes24h.first()
            val safeMsg = maskSensitiveInText(latest.message, knownApiKey)
            temuan += "Tercatat ${crashes24h.size} crash 24 jam terakhir: ${latest.exceptionClass}" +
                if (safeMsg.isNotBlank()) " ($safeMsg)" else ""
        } else {
            temuan += "Tidak ada crash UncaughtException di penyimpanan dalam 24 jam terakhir."
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (exitReasons.isNotEmpty()) {
                temuan += "Terdeteksi ${exitReasons.size} crash/ANR sistem (ApplicationExitInfo) 24 jam terakhir: ${exitReasons.first()}."
            } else {
                temuan += "ApplicationExitInfo: nihil crash atau ANR dalam 24 jam terakhir."
            }
        } else {
            temuan += "ApplicationExitInfo membutuhkan Android 11+; memeriksa log internal dan logcat."
        }

        if (repeatedExceptions.isNotEmpty()) {
            val top = repeatedExceptions.entries.maxByOrNull { it.value }!!
            temuan += "Exception berulang di log aplikasi: ${top.key} (${top.value}x)."
        } else {
            temuan += "Tidak ditemukan lonjakan exception berulang pada log aplikasi."
        }

        return when {
            crashes24h.isNotEmpty() || exitReasons.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.LOG,
                status = "bahaya",
                temuan = temuan,
                saran = "Periksa detail crash terakhir di log dan ulangi langkah pemicu untuk memastikan sudah stabil.",
            )
            repeatedExceptions.isNotEmpty() -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.LOG,
                status = "waspada",
                temuan = temuan,
                saran = "Periksa Log Debug Termux untuk mengatasi exception yang berulang.",
            )
            else -> SecurityCategoryOutcome(
                key = SecurityCategoryKey.LOG,
                status = "aman",
                temuan = temuan,
            )
        }
    }

    private fun probeHttpRequiresAuth(url: String): Boolean? {
        val quickClient = probeHttpClient.newBuilder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(1500, TimeUnit.MILLISECONDS)
            .build()
        return try {
            val req = Request.Builder().url(url).get().build()
            quickClient.newCall(req).execute().use { resp ->
                resp.code == 401 || resp.code == 403
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun scanInternalStorageAndLogsForLeaks(knownApiKey: String): List<String> {
        val hits = mutableListOf<String>()
        val cleanKnown = knownApiKey.trim()

        // 1. Check in-memory TermuxLogger entries
        val leakedInLogs = TermuxLogger.logs.value.any { entry ->
            containsRawSecret(entry.message, cleanKnown)
        }
        if (leakedInLogs) {
            hits += "Log Termux in-memory"
        }

        // 2. Check SharedPreferences XMLs (excluding EncryptedSharedPreferences cipher blobs; checking plaintext key pattern)
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        if (prefsDir.isDirectory) {
            prefsDir.listFiles()?.take(20)?.forEach { file ->
                if (file.isFile && file.length() <= 128 * 1024) {
                    val content = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
                    if (containsRawSecret(content, cleanKnown)) {
                        hits += "shared_prefs/${file.name}"
                    }
                }
            }
        }

        // 3. Check app internal filesDir (excluding datastore .preferences_pb binary & crash_reports already masked)
        var scannedCount = 0
        context.filesDir.walkTopDown().maxDepth(3).forEach { file ->
            if (scannedCount >= 40) return@forEach
            if (!file.isFile || file.length() == 0L || file.length() > 64 * 1024) return@forEach
            val lower = file.name.lowercase(Locale.ROOT)
            if (lower.endsWith(".db") || lower.endsWith(".db-wal") || lower.endsWith(".db-shm") ||
                lower.endsWith(".preferences_pb") || lower.endsWith(".jpg") || lower.endsWith(".png") ||
                lower.endsWith(".webp") || lower.endsWith(".mp4")
            ) {
                return@forEach
            }
            scannedCount++
            val content = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
            if (containsRawSecret(content, cleanKnown)) {
                hits += "files/${file.name}"
            }
        }

        return hits.distinct()
    }

    private fun containsRawSecret(text: String, knownApiKey: String): Boolean {
        if (text.isBlank()) return false
        if (knownApiKey.length >= 8 && text.contains(knownApiKey)) return true
        return RAW_SK_PATTERN.containsMatchIn(text) || RAW_BEARER_PATTERN.containsMatchIn(text)
    }

    private fun getApkSigningSha256Prefix(): String? {
        return try {
            val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pkgInfo = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                val info = pkgInfo.signingInfo ?: return null
                if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES,
                ).signatures
            }
            val firstCert = certs?.firstOrNull() ?: return null
            val digest = MessageDigest.getInstance("SHA-256").digest(firstCert.toByteArray())
            digest.take(8).joinToString("") { "%02X".format(it) }
        } catch (_: Throwable) {
            null
        }
    }

    private fun detectRootIndicators(): List<String> {
        val findings = mutableListOf<String>()
        val suPaths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/vendor/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
        )
        suPaths.firstOrNull { File(it).exists() }?.let { findings += it }
        if (Build.TAGS?.contains("test-keys", ignoreCase = true) == true) {
            findings += "Build.TAGS=test-keys"
        }
        return findings
    }

    private fun detectEmulatorIndicators(): List<String> {
        val indicators = mutableListOf<String>()
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val product = Build.PRODUCT.orEmpty()

        if (fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            fingerprint.contains("emulator", ignoreCase = true) ||
            fingerprint.contains("sdk_gphone", ignoreCase = true)
        ) {
            indicators += "fingerprint=$fingerprint"
        }
        if (model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            model.contains("google_sdk", ignoreCase = true)
        ) {
            indicators += "model=$model"
        }
        if (manufacturer.contains("Genymotion", ignoreCase = true) ||
            (brand.startsWith("generic") && device.startsWith("generic"))
        ) {
            indicators += "manufacturer=$manufacturer"
        }
        if (hardware.contains("goldfish", ignoreCase = true) ||
            hardware.contains("ranchu", ignoreCase = true) ||
            product.contains("sdk_gphone", ignoreCase = true)
        ) {
            indicators += "hardware=$hardware"
        }
        return indicators
    }

    private fun getHistoricalCrashesOrAnr24h(cutoffMs: Long): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return emptyList()
            val reasons = am.getHistoricalProcessExitReasons(context.packageName, 0, 20)
            reasons.filter { info ->
                info.timestamp >= cutoffMs &&
                    (info.reason == ApplicationExitInfo.REASON_CRASH ||
                        info.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                        info.reason == ApplicationExitInfo.REASON_ANR)
            }.map { info ->
                val label = when (info.reason) {
                    ApplicationExitInfo.REASON_ANR -> "ANR"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native Crash"
                    else -> "Crash"
                }
                val desc = info.description?.take(120).orEmpty()
                if (desc.isNotBlank()) "$label: $desc" else label
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun scanRepeatedExceptionsInLogs(cutoff24h: Long, knownApiKey: String): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        TermuxLogger.logs.value
            .filter { it.timestamp >= cutoff24h && (it.level == TermuxLogLevel.ERROR || it.level == TermuxLogLevel.WARN) }
            .forEach { entry ->
                val safeMsg = maskSensitiveInText(entry.message, knownApiKey)
                EXCEPTION_NAME_REGEX.findAll(safeMsg).forEach { m ->
                    val name = m.value
                    counts[name] = (counts[name] ?: 0) + 1
                }
            }

        // Bounded logcat read for current app PID
        var proc: java.lang.Process? = null
        try {
            val pid = Process.myPid()
            proc = ProcessBuilder("logcat", "-d", "-t", "200", "--pid=$pid")
                .redirectErrorStream(true)
                .start()
            val finished = proc.waitFor(2, TimeUnit.SECONDS)
            if (finished) {
                val out = proc.inputStream.bufferedReader().use { it.readText() }
                out.lineSequence().forEach { rawLine ->
                    val safeLine = maskSensitiveInText(rawLine, knownApiKey)
                    EXCEPTION_NAME_REGEX.findAll(safeLine).forEach { m ->
                        val name = m.value
                        counts[name] = (counts[name] ?: 0) + 1
                    }
                }
            }
        } catch (_: Throwable) {
            // Ignore logcat unavailability on restricted environments
        } finally {
            runCatching { proc?.destroyForcibly() }
        }

        return counts.filterValues { it >= 3 }
    }

    private fun shortPermName(perm: String): String = perm.substringAfterLast('.')

    private fun formatBytesMbOrKb(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }

    private fun isOkHttpOlderThan(version: String, minMajor: Int, minMinor: Int): Boolean {
        val parts = version.split(".")
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return false
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return major < minMajor || (major == minMajor && minor < minMinor)
    }

    suspend fun runFullScan(
        configuredServerUrl: String,
        onStepStarted: (SecurityCheckId, Int) -> Unit,
        onStepCompleted: (SecurityCheckId, SecurityCheckResult, Int) -> Unit,
    ): SecurityScanRecord = withContext(Dispatchers.IO) {
        val results = mutableListOf<SecurityCheckResult>()
        val checks = SecurityCheckId.entries

        checks.forEachIndexed { index, checkId ->
            currentCoroutineContext().ensureActive()
            val startPercent = (index * 100) / checks.size
            onStepStarted(checkId, startPercent)

            val result = when (checkId) {
                SecurityCheckId.ROUTER -> checkRouterSecurity(configuredServerUrl)
                SecurityCheckId.API_KEY -> checkApiKeyStorage()
                SecurityCheckId.PERMISSIONS -> checkAppPermissions()
                SecurityCheckId.HERMES_FOLDER -> checkHermesFolderPermissions()
                SecurityCheckId.APP_CODE -> checkAppCodeFlags()
            }
            currentCoroutineContext().ensureActive()
            results += result

            val donePercent = ((index + 1) * 100) / checks.size
            onStepCompleted(checkId, result, donePercent)
        }

        summarizeScan(
            timestampMs = System.currentTimeMillis(),
            items = results,
        )
    }

    private suspend fun checkRouterSecurity(serverUrl: String): SecurityCheckResult {
        val urlAssessment = evaluateServerUrl(serverUrl)

        val localIps = findLocalNonLoopbackIpv4Addresses()
        val exposedPorts = mutableListOf<String>()
        var localNetworkChecked = false
        if (localIps.isNotEmpty()) {
            localNetworkChecked = true
            for (ip in localIps) {
                for (port in listOf(20128, 4096)) {
                    currentCoroutineContext().ensureActive()
                    if (isTcpPortReachable(ip, port, timeoutMs = 1000)) {
                        exposedPorts += "$ip:$port"
                    }
                }
            }
        }

        currentCoroutineContext().ensureActive()
        val localProbeTarget = if (urlAssessment.isLocalHost) {
            serverUrl
        } else {
            "http://127.0.0.1:20128/v1"
        }
        val unauthProbe = apiClient.probeUnauthenticatedModels(localProbeTarget, timeoutMs = 2000)

        val detailLines = mutableListOf<String>()
        detailLines += urlAssessment.detailLine

        if (!localNetworkChecked) {
            detailLines += "Port jaringan lokal (20128 & 4096): tidak diperiksa karena tidak ada alamat IP jaringan lokal aktif di HP ini."
        } else if (exposedPorts.isNotEmpty()) {
            detailLines += "Port jaringan lokal: TERBUKA di ${exposedPorts.joinToString(", ")} — layanan bisa diakses dari perangkat lain di jaringan."
        } else {
            detailLines += "Port jaringan lokal (${localIps.joinToString(", ")}): port 20128 dan 4096 tidak menerima koneksi dari IP jaringan."
        }

        val unauthSeverity: SecuritySeverity = when (unauthProbe) {
            is UnauthProbeResult.Accessible -> {
                detailLines += "Akses tanpa API key: aplikasi lain di HP ini bisa memakai 9Router tanpa API key (GET /models berhasil tanpa header Authorization)."
                SecuritySeverity.WASPADA
            }
            is UnauthProbeResult.Protected -> {
                detailLines += "Akses tanpa API key: server menolak permintaan tanpa Authorization (HTTP ${unauthProbe.httpCode})."
                SecuritySeverity.AMAN
            }
            is UnauthProbeResult.ServerUnreachable -> {
                detailLines += "Akses tanpa API key: Tidak bisa diperiksa karena server lokal mati atau tidak merespons (${unauthProbe.reason})."
                SecuritySeverity.TIDAK_BISA_DIPERIKSA
            }
        }

        val portSeverity = when {
            exposedPorts.isNotEmpty() -> SecuritySeverity.BAHAYA
            !localNetworkChecked -> SecuritySeverity.TIDAK_BISA_DIPERIKSA
            else -> SecuritySeverity.AMAN
        }

        val combinedSeverity = worstSeverity(
            listOf(urlAssessment.severity, portSeverity, unauthSeverity),
        )

        val subtitle = when {
            exposedPorts.isNotEmpty() -> "Layanan bisa diakses dari jaringan"
            urlAssessment.severity == SecuritySeverity.BAHAYA -> "HTTP tidak terenkripsi ke luar HP"
            unauthSeverity == SecuritySeverity.WASPADA -> "Lokal aktif tanpa kewajiban API key"
            urlAssessment.severity == SecuritySeverity.WASPADA -> "HTTPS ke alamat eksternal"
            combinedSeverity == SecuritySeverity.TIDAK_BISA_DIPERIKSA -> "Sebagian pemeriksaan gagal"
            else -> "Hanya lokal (${urlAssessment.host.ifBlank { "127.0.0.1" }})"
        }

        val (problem, fix) = when (combinedSeverity) {
            SecuritySeverity.BAHAYA -> {
                val prob = buildString {
                    if (exposedPorts.isNotEmpty()) {
                        append("Port layanan (${exposedPorts.joinToString(", ")}) merespons di IP jaringan lokal HP ini. ")
                    }
                    if (urlAssessment.severity == SecuritySeverity.BAHAYA) {
                        append("Alamat 9Router memakai HTTP tanpa enkripsi ke server luar (${urlAssessment.host}).")
                    }
                }.trim()
                val advice = buildString {
                    if (exposedPorts.isNotEmpty()) {
                        append("Pastikan 9Router dan OpenCode hanya mendengarkan di 127.0.0.1 (localhost), bukan 0.0.0.0.")
                    }
                    if (urlAssessment.severity == SecuritySeverity.BAHAYA) {
                        if (isNotEmpty()) append(" ")
                        append("Ganti alamat server di Pengaturan ke http://127.0.0.1:20128/v1 atau gunakan HTTPS.")
                    }
                }.trim()
                prob to advice
            }
            SecuritySeverity.WASPADA -> {
                val prob = if (unauthSeverity == SecuritySeverity.WASPADA) {
                    "Server 9Router lokal menerima permintaan GET /models tanpa API key."
                } else {
                    "Alamat 9Router mengarah ke server eksternal (${urlAssessment.host}) via HTTPS."
                }
                val advice = if (unauthSeverity == SecuritySeverity.WASPADA) {
                    "Aktifkan API key wajib di pengaturan 9Router agar aplikasi lain di HP tidak bisa memakai kuota Anda tanpa izin."
                } else {
                    "Pastikan server HTTPS eksternal tersebut memang milik Anda dan tepercaya."
                }
                prob to advice
            }
            SecuritySeverity.TIDAK_BISA_DIPERIKSA -> {
                "Sebagian pemeriksaan koneksi tidak bisa dijalankan karena server lokal mati atau tidak ada jaringan lokal aktif." to
                    "Nyalakan 9Router di Termux lalu jalankan Pindai ulang untuk memastikan server lokal memeriksa API key."
            }
            SecuritySeverity.AMAN -> null to null
        }

        return SecurityCheckResult(
            checkId = SecurityCheckId.ROUTER,
            severity = combinedSeverity,
            statusBadge = combinedSeverity.label,
            cardSubtitle = subtitle,
            detailExplanation = detailLines.joinToString("\n• ", prefix = "• "),
            adviceProblem = problem,
            adviceFix = fix,
        )
    }

    private suspend fun checkApiKeyStorage(): SecurityCheckResult {
        val audit = settingsRepository.inspectRawApiKeyStorageState()
        return when (audit) {
            ApiKeyStorageAudit.EMPTY -> SecurityCheckResult(
                checkId = SecurityCheckId.API_KEY,
                severity = SecuritySeverity.AMAN,
                statusBadge = SecuritySeverity.AMAN.label,
                cardSubtitle = "Belum ada key",
                detailExplanation = "Belum ada API key yang tersimpan di penyimpanan aplikasi.",
                adviceProblem = null,
                adviceFix = null,
            )
            ApiKeyStorageAudit.ENCRYPTED_V1 -> SecurityCheckResult(
                checkId = SecurityCheckId.API_KEY,
                severity = SecuritySeverity.AMAN,
                statusBadge = SecuritySeverity.AMAN.label,
                cardSubtitle = "Terenkripsi (Android Keystore)",
                detailExplanation = "API key tersimpan terenkripsi menggunakan Android Keystore (awalan v1:).",
                adviceProblem = null,
                adviceFix = null,
            )
            ApiKeyStorageAudit.PLAINTEXT -> SecurityCheckResult(
                checkId = SecurityCheckId.API_KEY,
                severity = SecuritySeverity.BAHAYA,
                statusBadge = SecuritySeverity.BAHAYA.label,
                cardSubtitle = "Tersimpan tanpa enkripsi",
                detailExplanation = "API key di DataStore tersimpan sebagai teks biasa tanpa awalan enkripsi Keystore (v1:).",
                adviceProblem = "API key tersimpan tanpa enkripsi di DataStore.",
                adviceFix = "Buka menu Pengaturan, masukkan ulang API key Anda, lalu tekan \"Simpan & tes koneksi\" agar disimpan ulang dengan enkripsi Android Keystore.",
            )
        }
    }

    private suspend fun checkAppPermissions(): SecurityCheckResult {
        val locationMode = try {
            settingsRepository.settingsFlow.first().locationMode
        } catch (_: Throwable) {
            LocationMode.OFF
        }
        val locationStatusLine = formatLocationPermissionStatusLine(locationMode)
        val packageName = context.packageName
        val requested = try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.toList().orEmpty()
        } catch (t: Throwable) {
            return SecurityCheckResult(
                checkId = SecurityCheckId.PERMISSIONS,
                severity = SecuritySeverity.TIDAK_BISA_DIPERIKSA,
                statusBadge = SecuritySeverity.TIDAK_BISA_DIPERIKSA.label,
                cardSubtitle = "Gagal membaca daftar izin",
                detailExplanation = "Tidak bisa membaca daftar izin dari PackageManager (${t.localizedMessage ?: "error"}).\n\n$locationStatusLine",
                adviceProblem = "Daftar izin aplikasi gagal diperiksa.",
                adviceFix = "Coba jalankan Pindai ulang.",
            )
        }

        val audit = evaluatePermissionsList(packageName = packageName, requestedPermissions = requested)
        val runCommandNote = "Catatan: com.termux.permission.RUN_COMMAND adalah izin kuat karena bisa menjalankan perintah langsung di dalam Termux."

        return if (audit.unexpectedPermissions.isEmpty()) {
            SecurityCheckResult(
                checkId = SecurityCheckId.PERMISSIONS,
                severity = SecuritySeverity.AMAN,
                statusBadge = SecuritySeverity.AMAN.label,
                cardSubtitle = "Sesuai daftar izin aplikasi",
                detailExplanation = "Semua izin yang diminta sesuai daftar yang diharapkan (${audit.filteredPermissions.size} izin).\n\n$locationStatusLine\n\n$runCommandNote",
                adviceProblem = null,
                adviceFix = null,
            )
        } else {
            val listText = audit.unexpectedPermissions.joinToString(", ")
            SecurityCheckResult(
                checkId = SecurityCheckId.PERMISSIONS,
                severity = SecuritySeverity.WASPADA,
                statusBadge = SecuritySeverity.WASPADA.label,
                cardSubtitle = "Ada ${audit.unexpectedPermissions.size} izin di luar daftar",
                detailExplanation = "Ditemukan izin di luar daftar yang diharapkan: $listText.\n\n$locationStatusLine\n\n$runCommandNote",
                adviceProblem = "Aplikasi meminta izin tambahan di luar daftar standar: $listText.",
                adviceFix = "Periksa di Info Aplikasi Android izin apa saja yang aktif, dan cabut izin yang tidak diperlukan.",
            )
        }
    }

    private fun checkHermesFolderPermissions(): SecurityCheckResult {
        val persisted = try {
            context.contentResolver.persistedUriPermissions
        } catch (t: Throwable) {
            return SecurityCheckResult(
                checkId = SecurityCheckId.HERMES_FOLDER,
                severity = SecuritySeverity.TIDAK_BISA_DIPERIKSA,
                statusBadge = SecuritySeverity.TIDAK_BISA_DIPERIKSA.label,
                cardSubtitle = "Gagal memeriksa izin folder",
                detailExplanation = "Tidak bisa membaca daftar URI folder tersimpan (${t.localizedMessage ?: "error"}).",
                adviceProblem = "Izin Folder Hermes gagal diperiksa.",
                adviceFix = "Coba jalankan Pindai ulang.",
            )
        }

        val sharedStorageWarning =
            "Pengingat: File di penyimpanan bersama dapat dibaca oleh aplikasi lain yang memiliki izin penyimpanan, jadi jangan simpan password atau API key di folder tersebut."

        if (persisted.isEmpty()) {
            return SecurityCheckResult(
                checkId = SecurityCheckId.HERMES_FOLDER,
                severity = SecuritySeverity.AMAN,
                statusBadge = SecuritySeverity.AMAN.label,
                cardSubtitle = "Belum pilih folder",
                detailExplanation = "Belum ada folder Hermes dengan akses permanen yang dipilih.\n\n$sharedStorageWarning",
                adviceProblem = null,
                adviceFix = null,
            )
        }

        val rootAccessUris = persisted.filter { isStorageRootUri(it.uri) }
        return when {
            rootAccessUris.isNotEmpty() -> SecurityCheckResult(
                checkId = SecurityCheckId.HERMES_FOLDER,
                severity = SecuritySeverity.WASPADA,
                statusBadge = SecuritySeverity.WASPADA.label,
                cardSubtitle = "Akses ke akar penyimpanan",
                detailExplanation = "Aplikasi memiliki akses ke akar penyimpanan (${persisted.size} izin tersimpan). Sebaiknya batasi hanya ke satu subfolder khusus.\n\n$sharedStorageWarning",
                adviceProblem = "Izin akses folder mencakup akar penyimpanan, bukan subfolder khusus.",
                adviceFix = "Buka Pengaturan → Folder Hermes → Ganti, lalu pilih satu subfolder khusus saja (misalnya folder hermes) dan cabut akses folder lain jika perlu.",
            )
            persisted.size > 1 -> SecurityCheckResult(
                checkId = SecurityCheckId.HERMES_FOLDER,
                severity = SecuritySeverity.WASPADA,
                statusBadge = SecuritySeverity.WASPADA.label,
                cardSubtitle = "Lebih dari 1 folder (${persisted.size})",
                detailExplanation = "Terdapat ${persisted.size} izin folder permanen yang tersimpan. Sebaiknya hanya berikan akses ke satu folder pilihan.\n\n$sharedStorageWarning",
                adviceProblem = "Ada lebih dari satu izin folder permanen yang aktif (${persisted.size} folder).",
                adviceFix = "Hapus data/izin folder lama atau pilih ulang satu folder Hermes saja di Pengaturan agar akses file lebih terbatas.",
            )
            else -> SecurityCheckResult(
                checkId = SecurityCheckId.HERMES_FOLDER,
                severity = SecuritySeverity.AMAN,
                statusBadge = SecuritySeverity.AMAN.label,
                cardSubtitle = "Akses terbatas (1 folder)",
                detailExplanation = "Akses file terbatas hanya ke satu folder pilihan Anda.\n\n$sharedStorageWarning",
                adviceProblem = null,
                adviceFix = null,
            )
        }
    }

    private fun checkAppCodeFlags(): SecurityCheckResult {
        val flags = context.applicationInfo.flags
        val isDebuggable = (flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isAllowBackup = (flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        return evaluateCodeFlags(isDebuggable = isDebuggable, isAllowBackup = isAllowBackup)
    }

    private fun findLocalNonLoopbackIpv4Addresses(): List<String> {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            buildList {
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                            addr.hostAddress?.let { add(it) }
                        }
                    }
                }
            }.distinct()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun isTcpPortReachable(host: String, port: Int, timeoutMs: Int): Boolean {
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            true
        } catch (_: Throwable) {
            false
        } finally {
            try {
                socket.close()
            } catch (_: Throwable) {
                // ignore close error
            }
        }
    }

    data class UrlAssessment(
        val severity: SecuritySeverity,
        val isLocalHost: Boolean,
        val host: String,
        val detailLine: String,
    )

    data class PermissionAudit(
        val filteredPermissions: List<String>,
        val unexpectedPermissions: List<String>,
    )

    companion object {
        const val PER_CHECK_TIMEOUT_MS = 8_000L
        private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

        private val RAW_SK_PATTERN = Regex("""sk-[A-Za-z0-9_-]{8,}""")
        private val RAW_BEARER_PATTERN = Regex("""(?i)Bearer\s+[A-Za-z0-9._-]{8,}""")
        private val EXCEPTION_NAME_REGEX = Regex("""[A-Za-z0-9_$.]*(Exception|Error)\b""")

        val EXPECTED_PERMISSIONS: Set<String> = setOf(
            "android.permission.INTERNET",
            "com.termux.permission.RUN_COMMAND",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_FINE_LOCATION",
        )

        val CORE_NEEDED_PERMISSIONS: Set<String> = setOf(
            "android.permission.INTERNET",
            "com.termux.permission.RUN_COMMAND",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.ACCESS_FINE_LOCATION",
        )

        val HIGH_RISK_UNNEEDED_PERMISSIONS: Set<String> = setOf(
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CONTACTS",
            "android.permission.WRITE_CONTACTS",
            "android.permission.READ_CALL_LOG",
            "android.permission.CAMERA",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
        )

        fun maskSecret(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.length <= 4) return "••••"
            val tail = trimmed.takeLast(4)
            return if (trimmed.startsWith("sk-", ignoreCase = true) && trimmed.length >= 8) {
                "sk-…$tail"
            } else {
                "…$tail"
            }
        }

        fun maskSensitiveInText(text: String, knownSecret: String = ""): String {
            if (text.isEmpty()) return ""
            var out = text
            val cleanKnown = knownSecret.trim()
            if (cleanKnown.length >= 6) {
                out = out.replace(cleanKnown, maskSecret(cleanKnown))
            }
            out = RAW_SK_PATTERN.replace(out) { m -> maskSecret(m.value) }
            out = RAW_BEARER_PATTERN.replace(out) { m ->
                val token = m.value.substringAfter(" ").trim()
                "Bearer ${maskSecret(token)}"
            }
            return out
        }

        fun formatLocationPermissionStatusLine(mode: LocationMode): String =
            "Lokasi: ${mode.label}"

        fun evaluateServerUrl(rawUrl: String): UrlAssessment {
            val trimmed = rawUrl.trim()
            val parsed = try {
                URI(trimmed)
            } catch (_: Throwable) {
                null
            }
            val scheme = parsed?.scheme?.lowercase().orEmpty()
            val host = parsed?.host?.lowercase()
                ?.removePrefix("[")
                ?.removeSuffix("]")
                .orEmpty()
            val isLocal = host == "127.0.0.1" || host == "localhost" || host == "::1"

            return when {
                isLocal -> UrlAssessment(
                    severity = SecuritySeverity.AMAN,
                    isLocalHost = true,
                    host = host,
                    detailLine = "Alamat Pengaturan ($trimmed): lokal di perangkat ($host) — Aman.",
                )
                scheme == "https" && host.isNotBlank() -> UrlAssessment(
                    severity = SecuritySeverity.WASPADA,
                    isLocalHost = false,
                    host = host,
                    detailLine = "Alamat Pengaturan ($trimmed): memakai HTTPS ke server lain ($host) — Waspada.",
                )
                else -> UrlAssessment(
                    severity = SecuritySeverity.BAHAYA,
                    isLocalHost = false,
                    host = host.ifBlank { trimmed },
                    detailLine = "Alamat Pengaturan ($trimmed): HTTP tidak terenkripsi ke alamat non-lokal — Bahaya.",
                )
            }
        }

        fun evaluatePermissionsList(
            packageName: String,
            requestedPermissions: List<String>,
        ): PermissionAudit {
            val internalPrefix = "$packageName."
            val filtered = requestedPermissions
                .filter { it.isNotBlank() && !it.startsWith(internalPrefix) }
                .distinct()
            val unexpected = filtered.filter { it !in EXPECTED_PERMISSIONS }
            return PermissionAudit(
                filteredPermissions = filtered,
                unexpectedPermissions = unexpected,
            )
        }

        fun isStorageRootUri(uri: Uri): Boolean {
            val docId = try {
                DocumentsContract.getTreeDocumentId(uri)
            } catch (_: Throwable) {
                uri.lastPathSegment
            }.orEmpty().trim()

            if (docId.isEmpty() || docId == "/") return true
            if (docId == "/storage/emulated/0" || docId == "/sdcard") return true
            if (docId.endsWith(":") && docId.count { it == ':' } == 1) return true
            if (docId.endsWith(":/") && docId.count { it == ':' } == 1) return true
            return false
        }

        fun evaluateCodeFlags(
            isDebuggable: Boolean,
            isAllowBackup: Boolean,
        ): SecurityCheckResult {
            val findings = buildList {
                if (isDebuggable) add("Mode debug (FLAG_DEBUGGABLE) aktif")
                if (isAllowBackup) add("Cadangan data (FLAG_ALLOW_BACKUP) aktif")
            }
            if (findings.isEmpty()) {
                return SecurityCheckResult(
                    checkId = SecurityCheckId.APP_CODE,
                    severity = SecuritySeverity.AMAN,
                    statusBadge = SecuritySeverity.AMAN.label,
                    cardSubtitle = "Debug dan backup nonaktif",
                    detailExplanation = "Aplikasi berjalan tanpa flag debuggable dan allowBackup sudah dimatikan.",
                    adviceProblem = null,
                    adviceFix = null,
                )
            }

            val subtitle = when {
                isDebuggable && isAllowBackup -> "Mode debug & backup aktif"
                isDebuggable -> "Mode debug aktif"
                else -> "Cadangan data aktif"
            }
            val detail = findings.joinToString("; ") +
                ". Mode debug memang muncul pada build APK debug agar pembaruan otomatis GitHub Actions tetap berjalan."
            val problem = findings.joinToString(" dan ") + "."
            val fix = buildString {
                if (isAllowBackup) {
                    append("Pastikan android:allowBackup=\"false\" di AndroidManifest.xml. ")
                }
                if (isDebuggable) {
                    append("Untuk penggunaan harian yang lebih aman tanpa debugging USB, bangun APK versi release yang ditandatangani (bukan build debug).")
                }
            }.trim()

            return SecurityCheckResult(
                checkId = SecurityCheckId.APP_CODE,
                severity = SecuritySeverity.WASPADA,
                statusBadge = SecuritySeverity.WASPADA.label,
                cardSubtitle = subtitle,
                detailExplanation = detail,
                adviceProblem = problem,
                adviceFix = fix,
            )
        }

        fun worstSeverity(severities: List<SecuritySeverity>): SecuritySeverity {
            return when {
                SecuritySeverity.BAHAYA in severities -> SecuritySeverity.BAHAYA
                SecuritySeverity.WASPADA in severities -> SecuritySeverity.WASPADA
                SecuritySeverity.TIDAK_BISA_DIPERIKSA in severities -> SecuritySeverity.TIDAK_BISA_DIPERIKSA
                else -> SecuritySeverity.AMAN
            }
        }

        fun summarizeScan(
            timestampMs: Long,
            items: List<SecurityCheckResult>,
        ): SecurityScanRecord {
            val dangerCount = items.count { it.severity == SecuritySeverity.BAHAYA }
            val warningCount = items.count { it.severity == SecuritySeverity.WASPADA }
            val uncheckableCount = items.count { it.severity == SecuritySeverity.TIDAK_BISA_DIPERIKSA }
            val safeCount = items.count { it.severity == SecuritySeverity.AMAN }

            val overallSeverity = worstSeverity(items.map { it.severity })
            val overallTitle = when (overallSeverity) {
                SecuritySeverity.BAHAYA -> "Risiko terdeteksi"
                SecuritySeverity.WASPADA -> "Perlu perhatian"
                SecuritySeverity.TIDAK_BISA_DIPERIKSA -> "Pemeriksaan belum lengkap"
                SecuritySeverity.AMAN -> "Aman"
            }

            val parts = buildList {
                if (dangerCount > 0) add("$dangerCount bahaya")
                if (warningCount > 0) add("$warningCount waspada")
                if (uncheckableCount > 0) add("$uncheckableCount tidak bisa diperiksa")
                if (safeCount > 0) add("$safeCount aman")
            }
            val summaryLine = parts.joinToString(", ").ifEmpty { "Belum ada hasil" }

            return SecurityScanRecord(
                timestampMs = timestampMs,
                overallSeverity = overallSeverity,
                overallTitle = overallTitle,
                summaryLine = summaryLine,
                items = items,
            )
        }
    }
}
