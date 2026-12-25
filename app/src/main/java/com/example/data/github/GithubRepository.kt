package com.example.data.github

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.files.HermesFileRepository
import com.example.termux.TermuxController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class GithubRepoItem(
    val nama: String,
    val url: String,
    val versi: String,
    val catatan: String,
    val tanggal: String,
    val status: String,
    val termuxPath: String? = null,
    val isLocal: Boolean = true,
) {
    fun toJsonObject(): JSONObject {
        val normalizedStatus = when (status) {
            "ok", "update", "error" -> status
            else -> "ok"
        }
        return JSONObject().apply {
            put("nama", nama)
            put("url", url)
            put("versi", versi)
            put("catatan", catatan)
            put("tanggal", tanggal)
            put("status", normalizedStatus)
        }
    }
}

data class ParsedGithubRemote(
    val fullName: String,
    val httpsUrl: String,
)

data class ParsedRemoteCommit(
    val sha: String,
    val formattedTime: String,
)

data class NonLocalApkRepoSpec(
    val fullName: String,
    val httpsUrl: String,
    val trackedFilePath: String,
    val defaultVersion: String,
    val defaultNote: String,
)

class GithubRepository(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    suspend fun scanInstalledRepos(
        hermesTreeUri: String?,
        hermesRootDocumentId: String?,
    ): List<GithubRepoItem> = withContext(Dispatchers.IO) {
        val localRepos = scanLocalGitReposOnly(
            hermesTreeUri = hermesTreeUri,
            hermesRootDocumentId = hermesRootDocumentId,
        )
        val nonLocalRepos = buildNonLocalApkRepos()
        mergeLocalAndNonLocalRepos(localRepos = localRepos, nonLocalRepos = nonLocalRepos)
    }

    suspend fun scanLocalGitReposOnly(
        hermesTreeUri: String?,
        hermesRootDocumentId: String?,
    ): List<GithubRepoItem> = withContext(Dispatchers.IO) {
        val found = mutableListOf<GithubRepoItem>()
        val seenNames = HashSet<String>()
        val scannedTreeRoots = HashSet<String>()

        if (!hermesTreeUri.isNullOrBlank()) {
            val key = "${hermesTreeUri.trim()}|${hermesRootDocumentId.orEmpty().trim()}"
            if (scannedTreeRoots.add(key)) {
                scanSafTree(
                    treeUriString = hermesTreeUri,
                    rootDocumentId = hermesRootDocumentId,
                    out = found,
                    seenNames = seenNames,
                )
            }
        }

        // Also scan any other persisted SAF tree URIs the user granted read access to (e.g., Termux home).
        val persistedUris = runCatching { context.contentResolver.persistedUriPermissions }.getOrDefault(emptyList())
        for (perm in persistedUris) {
            if (!perm.isReadPermission) continue
            val uriStr = perm.uri.toString()
            val key = "$uriStr|"
            if (scannedTreeRoots.add(key)) {
                scanSafTree(
                    treeUriString = uriStr,
                    rootDocumentId = null,
                    out = found,
                    seenNames = seenNames,
                )
            }
        }

        scanLocalFilesDir(
            rootDir = context.filesDir,
            out = found,
            seenNames = seenNames,
        )

        found.sortedBy { it.nama.lowercase(Locale.ROOT) }
    }

    suspend fun checkNonLocalGithubUpdates(): Boolean = withContext(Dispatchers.IO) {
        var allSucceeded = true
        for (spec in APK_INTEGRATED_REPOS) {
            val ok = fetchAndStoreRemoteCommitState(spec)
            if (!ok) allSucceeded = false
        }
        allSucceeded
    }

    private fun buildNonLocalApkRepos(): List<GithubRepoItem> {
        return APK_INTEGRATED_REPOS.map { spec ->
            val keyPrefix = cacheKeyPrefix(spec.fullName)
            val cachedBaselineSha = prefs.getString("${keyPrefix}_baseline_sha", null)
            val cachedRemoteSha = prefs.getString("${keyPrefix}_remote_sha", null)
            val cachedTime = prefs.getString("${keyPrefix}_time", "").orEmpty()
            val cachedStatus = prefs.getString("${keyPrefix}_status", "ok").orEmpty().ifBlank { "ok" }
            val cachedNote = prefs.getString("${keyPrefix}_note", null)

            val versionLabel = when {
                !cachedBaselineSha.isNullOrBlank() && cachedStatus == "ok" ->
                    "${spec.defaultVersion} (${cachedBaselineSha.take(7)})"
                !cachedRemoteSha.isNullOrBlank() && cachedStatus == "update" ->
                    "${spec.defaultVersion} → ${cachedRemoteSha.take(7)}"
                else -> spec.defaultVersion
            }

            GithubRepoItem(
                nama = spec.fullName,
                url = spec.httpsUrl,
                versi = versionLabel,
                catatan = cachedNote ?: spec.defaultNote,
                tanggal = cachedTime,
                status = cachedStatus,
                termuxPath = null,
                isLocal = false,
            )
        }
    }

    private fun fetchAndStoreRemoteCommitState(spec: NonLocalApkRepoSpec): Boolean {
        val keyPrefix = cacheKeyPrefix(spec.fullName)
        val apiUrl = buildGithubCommitsApiUrl(spec.fullName, spec.trackedFilePath)
        val req = Request.Builder()
            .url(apiUrl)
            .get()
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "AI-Saya-Android")
            .build()

        return try {
            httpClient.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    prefs.edit()
                        .putString("${keyPrefix}_status", "error")
                        .putString(
                            "${keyPrefix}_note",
                            "Terpasang di apk (tidak dipasang lokal) • Gagal cek GitHub (HTTP ${response.code})",
                        )
                        .apply()
                    return false
                }
                val parsed = parseGithubCommitApiResponse(body)
                if (parsed == null) {
                    prefs.edit()
                        .putString("${keyPrefix}_status", "error")
                        .putString(
                            "${keyPrefix}_note",
                            "Terpasang di apk (tidak dipasang lokal) • Respons commit GitHub tidak valid",
                        )
                        .apply()
                    return false
                }

                val existingBaseline = prefs.getString("${keyPrefix}_baseline_sha", null)
                val shortSha = parsed.sha.take(7)
                if (existingBaseline.isNullOrBlank()) {
                    prefs.edit()
                        .putString("${keyPrefix}_baseline_sha", parsed.sha)
                        .putString("${keyPrefix}_remote_sha", parsed.sha)
                        .putString("${keyPrefix}_time", parsed.formattedTime)
                        .putString("${keyPrefix}_status", "ok")
                        .putString(
                            "${keyPrefix}_note",
                            "Terpasang di apk (tidak dipasang lokal) • Commit remote $shortSha",
                        )
                        .apply()
                } else if (!existingBaseline.equals(parsed.sha, ignoreCase = true)) {
                    prefs.edit()
                        .putString("${keyPrefix}_remote_sha", parsed.sha)
                        .putString("${keyPrefix}_time", parsed.formattedTime)
                        .putString("${keyPrefix}_status", "update")
                        .putString(
                            "${keyPrefix}_note",
                            "Terpasang di apk (tidak dipasang lokal) • Ada pembaruan di GitHub ($shortSha)",
                        )
                        .apply()
                } else {
                    prefs.edit()
                        .putString("${keyPrefix}_remote_sha", parsed.sha)
                        .putString("${keyPrefix}_time", parsed.formattedTime)
                        .putString("${keyPrefix}_status", "ok")
                        .putString(
                            "${keyPrefix}_note",
                            "Terpasang di apk (tidak dipasang lokal) • Versi GitHub terbaru ($shortSha)",
                        )
                        .apply()
                }
                true
            }
        } catch (_: Throwable) {
            prefs.edit()
                .putString("${keyPrefix}_status", "error")
                .putString(
                    "${keyPrefix}_note",
                    "Terpasang di apk (tidak dipasang lokal) • Tidak dapat menjangkau GitHub",
                )
                .apply()
            false
        }
    }

    fun getGithubInfoJson(repos: List<GithubRepoItem>): String {
        val termuxInstalled = TermuxController.isTermuxInstalled(context)
        val obj = JSONObject()
        when {
            !termuxInstalled -> obj.put("git", false)
            repos.any { !it.termuxPath.isNullOrBlank() } -> obj.put("git", true)
        }
        return obj.toString()
    }

    private fun scanSafTree(
        treeUriString: String,
        rootDocumentId: String?,
        out: MutableList<GithubRepoItem>,
        seenNames: MutableSet<String>,
    ) {
        try {
            val treeUri = Uri.parse(treeUriString)
            val startId = rootDocumentId?.takeIf { it.isNotBlank() }
                ?: DocumentsContract.getTreeDocumentId(treeUri)
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(startId to 0)
            var visitedDirs = 0

            while (queue.isNotEmpty() && visitedDirs < MAX_SCAN_DIRS) {
                val (dirId, depth) = queue.removeFirst()
                visitedDirs++
                val children = querySafChildren(treeUri, dirId)
                val gitDir = children.firstOrNull { it.isDirectory && it.name == ".git" }
                if (gitDir != null) {
                    val repo = readSafGitRepo(
                        treeUri = treeUri,
                        repoDocId = dirId,
                        gitDocId = gitDir.documentId,
                        gitLastModified = gitDir.lastModified,
                    )
                    if (repo != null && seenNames.add(repo.nama.lowercase(Locale.ROOT))) {
                        out += repo
                    }
                    continue
                }

                if (depth < MAX_SCAN_DEPTH) {
                    for (child in children) {
                        if (!child.isDirectory) continue
                        if (child.name in IGNORED_DIR_NAMES) continue
                        queue.add(child.documentId to (depth + 1))
                    }
                }
            }
        } catch (_: Throwable) {
            // Best-effort SAF scan; empty/unreadable tree yields empty list without crashing
        }
    }

    private fun readSafGitRepo(
        treeUri: Uri,
        repoDocId: String,
        gitDocId: String,
        gitLastModified: Long,
    ): GithubRepoItem? {
        val gitChildren = querySafChildren(treeUri, gitDocId)
        val configDoc = gitChildren.firstOrNull { !it.isDirectory && it.name == "config" } ?: return null
        val configText = readSafTextFile(treeUri, configDoc.documentId) ?: return null
        val rawRemote = extractRemoteOriginUrlFromGitConfig(configText) ?: return null
        val parsedRemote = parseGithubRemote(rawRemote) ?: return null

        val headDoc = gitChildren.firstOrNull { !it.isDirectory && it.name == "HEAD" }
        val headText = headDoc?.let { readSafTextFile(treeUri, it.documentId) }.orEmpty()
        val (branchName, directSha) = parseHeadRef(headText)

        val packedRefsText = gitChildren.firstOrNull { !it.isDirectory && it.name == "packed-refs" }
            ?.let { readSafTextFile(treeUri, it.documentId) }
            .orEmpty()

        val refsDir = gitChildren.firstOrNull { it.isDirectory && it.name == "refs" }
        val localSha = directSha ?: branchName?.let { branch ->
            readSafNestedRef(treeUri, refsDir?.documentId, listOf("heads", branch))
                ?: resolveRefFromPackedRefs(packedRefsText, "refs/heads/$branch")
        }

        val remoteSha = branchName?.let { branch ->
            readSafNestedRef(treeUri, refsDir?.documentId, listOf("remotes", "origin", branch))
                ?: resolveRefFromPackedRefs(packedRefsText, "refs/remotes/origin/$branch")
        }

        val tagName = findMatchingSafTag(
            treeUri = treeUri,
            refsDocId = refsDir?.documentId,
            packedRefsText = packedRefsText,
            localSha = localSha,
        )

        val logsDir = gitChildren.firstOrNull { it.isDirectory && it.name == "logs" }
        val logsHeadText = logsDir?.let { dir ->
            querySafChildren(treeUri, dir.documentId)
                .firstOrNull { !it.isDirectory && it.name == "HEAD" }
                ?.let { readSafTextFile(treeUri, it.documentId) }
        }.orEmpty()

        val fallbackTime = headDoc?.lastModified?.takeIf { it > 0L } ?: gitLastModified
        val formattedTime = formatLastCommitTimestamp(logsHeadText, fallbackTime)
        val versi = formatVersionLabel(tagName = tagName, branchName = branchName, localSha = localSha)
        val (status, note) = determineRepoStatus(
            branchName = branchName,
            localSha = localSha,
            remoteSha = remoteSha,
            remoteUrlValid = isStrictGithubUrl(parsedRemote.httpsUrl),
            isTermux = extractSafeTermuxPath(repoDocId) != null,
        )
        val termuxPath = extractSafeTermuxPath(repoDocId)

        return GithubRepoItem(
            nama = parsedRemote.fullName,
            url = parsedRemote.httpsUrl,
            versi = versi,
            catatan = note,
            tanggal = formattedTime,
            status = status,
            termuxPath = termuxPath,
            isLocal = true,
        )
    }

    private fun findMatchingSafTag(
        treeUri: Uri,
        refsDocId: String?,
        packedRefsText: String,
        localSha: String?,
    ): String? {
        if (refsDocId != null) {
            val tagsDir = querySafChildren(treeUri, refsDocId)
                .firstOrNull { it.isDirectory && it.name == "tags" }
            if (tagsDir != null) {
                val tagFiles = querySafChildren(treeUri, tagsDir.documentId)
                    .filter { !it.isDirectory }
                if (!localSha.isNullOrBlank()) {
                    for (tag in tagFiles) {
                        val sha = readSafTextFile(treeUri, tag.documentId)?.trim()
                        if (sha.equals(localSha, ignoreCase = true)) {
                            return tag.name
                        }
                    }
                }
                tagFiles.maxByOrNull { it.lastModified }?.let { return it.name }
            }
        }
        return extractHighestTagFromPackedRefs(packedRefsText, localSha)
    }

    private fun readSafNestedRef(
        treeUri: Uri,
        refsDocId: String?,
        segments: List<String>,
    ): String? {
        if (segments.isEmpty()) return null
        var currentDirId: String = refsDocId ?: return null
        for (i in 0 until segments.lastIndex) {
            val next = querySafChildren(treeUri, currentDirId)
                .firstOrNull { it.isDirectory && it.name == segments[i] }
                ?: return null
            currentDirId = next.documentId
        }
        val leafName = segments.last()
        val leaf = querySafChildren(treeUri, currentDirId)
            .firstOrNull { !it.isDirectory && it.name == leafName }
            ?: return null
        return readSafTextFile(treeUri, leaf.documentId)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private data class SafChild(
        val documentId: String,
        val name: String,
        val isDirectory: Boolean,
        val lastModified: Long,
    )

    private fun querySafChildren(treeUri: Uri, parentDocId: String): List<SafChild> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val result = mutableListOf<SafChild>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                if (docId.isBlank() || name.isBlank()) continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                val mod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                result += SafChild(
                    documentId = docId,
                    name = name,
                    isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                    lastModified = mod,
                )
            }
        }
        return result
    }

    private fun readSafTextFile(treeUri: Uri, docId: String): String? {
        return try {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.openInputStream(docUri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val buf = CharArray(MAX_GIT_META_CHARS)
                val count = reader.read(buf)
                if (count <= 0) "" else String(buf, 0, count)
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun scanLocalFilesDir(
        rootDir: File,
        out: MutableList<GithubRepoItem>,
        seenNames: MutableSet<String>,
    ) {
        if (!rootDir.exists() || !rootDir.isDirectory) return
        val queue = ArrayDeque<Pair<File, Int>>()
        queue.add(rootDir to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_SCAN_DIRS) {
            val (dir, depth) = queue.removeFirst()
            visited++
            val gitDir = File(dir, ".git")
            if (gitDir.exists() && gitDir.isDirectory) {
                val repo = readLocalGitRepo(gitDir)
                if (repo != null && seenNames.add(repo.nama.lowercase(Locale.ROOT))) {
                    out += repo
                }
                continue
            }
            if (depth < MAX_SCAN_DEPTH) {
                dir.listFiles()?.forEach { child ->
                    if (child.isDirectory && child.name !in IGNORED_DIR_NAMES) {
                        queue.add(child to (depth + 1))
                    }
                }
            }
        }
    }

    private fun readLocalGitRepo(gitDir: File): GithubRepoItem? {
        return try {
            val configFile = File(gitDir, "config")
            if (!configFile.isFile) return null
            val configText = configFile.readText(Charsets.UTF_8)
            val rawRemote = extractRemoteOriginUrlFromGitConfig(configText) ?: return null
            val parsedRemote = parseGithubRemote(rawRemote) ?: return null

            val headFile = File(gitDir, "HEAD")
            val headText = if (headFile.isFile) headFile.readText(Charsets.UTF_8) else ""
            val (branchName, directSha) = parseHeadRef(headText)

            val packedRefsFile = File(gitDir, "packed-refs")
            val packedRefsText = if (packedRefsFile.isFile) packedRefsFile.readText(Charsets.UTF_8) else ""

            val localSha = directSha ?: branchName?.let { branch ->
                val refFile = File(gitDir, "refs/heads/$branch")
                if (refFile.isFile) refFile.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
                else resolveRefFromPackedRefs(packedRefsText, "refs/heads/$branch")
            }

            val remoteSha = branchName?.let { branch ->
                val refFile = File(gitDir, "refs/remotes/origin/$branch")
                if (refFile.isFile) refFile.readText(Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
                else resolveRefFromPackedRefs(packedRefsText, "refs/remotes/origin/$branch")
            }

            val tagsDir = File(gitDir, "refs/tags")
            val tagName = run {
                val tagFiles = tagsDir.takeIf { it.isDirectory }?.listFiles()?.filter { it.isFile }.orEmpty()
                val matching = if (!localSha.isNullOrBlank()) {
                    tagFiles.firstOrNull { runCatching { it.readText(Charsets.UTF_8).trim() }.getOrNull().equals(localSha, true) }
                } else null
                matching?.name ?: tagFiles.maxByOrNull { it.lastModified() }?.name
                    ?: extractHighestTagFromPackedRefs(packedRefsText, localSha)
            }

            val logsHeadFile = File(gitDir, "logs/HEAD")
            val logsHeadText = if (logsHeadFile.isFile) logsHeadFile.readText(Charsets.UTF_8) else ""
            val fallbackTime = headFile.lastModified().takeIf { it > 0L } ?: gitDir.lastModified()
            val formattedTime = formatLastCommitTimestamp(logsHeadText, fallbackTime)
            val versi = formatVersionLabel(tagName = tagName, branchName = branchName, localSha = localSha)
            val (status, note) = determineRepoStatus(
                branchName = branchName,
                localSha = localSha,
                remoteSha = remoteSha,
                remoteUrlValid = isStrictGithubUrl(parsedRemote.httpsUrl),
                isTermux = false,
            )

            GithubRepoItem(
                nama = parsedRemote.fullName,
                url = parsedRemote.httpsUrl,
                versi = versi,
                catatan = note,
                tanggal = formattedTime,
                status = status,
                termuxPath = null,
                isLocal = true,
            )
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "github_nonlocal_cache"
        private const val MAX_SCAN_DIRS = 250
        private const val MAX_SCAN_DEPTH = 5
        private const val MAX_GIT_META_CHARS = 32_768
        private val IGNORED_DIR_NAMES = setOf(
            ".git", "node_modules", ".gradle", "build", "__pycache__", ".cache", "venv", ".venv",
            ".npm", ".pnpm-store", ".nvm", ".cargo", ".rustup", ".local", ".config", ".termux",
            "dist", ".next", "tmp", ".tmp",
        )
        private val SAFE_REPO_PART_REGEX = Regex("^[A-Za-z0-9._-]+$")
        private val HEX_SHA_REGEX = Regex("^[0-9a-fA-F]{7,64}$")
        private val LOG_EPOCH_REGEX = Regex("\\b(\\d{9,12})\\s+[+-]\\d{4}\\t")

        val APK_INTEGRATED_REPOS: List<NonLocalApkRepoSpec> = listOf(
            NonLocalApkRepoSpec(
                fullName = "togg53192-cmd/jailbreaks",
                httpsUrl = "https://github.com/togg53192-cmd/jailbreaks",
                trackedFilePath = "Google/Gemini-Hydrogen.md",
                defaultVersion = "Gemini-Hydrogen.md",
                defaultNote = "Terpasang di apk (tidak dipasang lokal) • Chat biasa & Roleplay",
            ),
        )

        private fun cacheKeyPrefix(fullName: String): String =
            fullName.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "_")

        fun buildGithubCommitsApiUrl(fullName: String, filePath: String): String {
            val encodedPath = Uri.encode(filePath)
            return "https://api.github.com/repos/$fullName/commits?path=$encodedPath&per_page=1"
        }

        fun mergeLocalAndNonLocalRepos(
            localRepos: List<GithubRepoItem>,
            nonLocalRepos: List<GithubRepoItem>,
        ): List<GithubRepoItem> {
            val byKey = LinkedHashMap<String, GithubRepoItem>()
            for (local in localRepos) {
                byKey[local.nama.lowercase(Locale.ROOT)] = local
            }
            for (remote in nonLocalRepos) {
                val key = remote.nama.lowercase(Locale.ROOT)
                val existingLocal = byKey[key]
                if (existingLocal != null) {
                    val mergedNote = if (existingLocal.catatan.contains("apk", ignoreCase = true)) {
                        existingLocal.catatan
                    } else {
                        "Dipasang lokal & di apk • ${existingLocal.catatan}"
                    }
                    byKey[key] = existingLocal.copy(catatan = mergedNote)
                } else {
                    byKey[key] = remote
                }
            }
            return byKey.values.sortedWith(
                compareByDescending<GithubRepoItem> { it.isLocal }
                    .thenBy { it.nama.lowercase(Locale.ROOT) },
            )
        }

        fun parseGithubCommitApiResponse(jsonBody: String): ParsedRemoteCommit? {
            return try {
                val arr = JSONArray(jsonBody)
                if (arr.length() == 0) return null
                val first = arr.optJSONObject(0) ?: return null
                val sha = first.optString("sha", "").trim()
                if (!HEX_SHA_REGEX.matches(sha)) return null
                val commitObj = first.optJSONObject("commit")
                val committerDate = commitObj?.optJSONObject("committer")?.optString("date", "").orEmpty()
                    .ifBlank { commitObj?.optJSONObject("author")?.optString("date", "").orEmpty() }
                val formattedTime = formatIso8601ToHhMmSs(committerDate)
                ParsedRemoteCommit(sha = sha, formattedTime = formattedTime)
            } catch (_: Throwable) {
                null
            }
        }

        fun formatIso8601ToHhMmSs(isoTimestamp: String): String {
            val trimmed = isoTimestamp.trim()
            if (trimmed.isEmpty()) return ""
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            )
            for (pattern in patterns) {
                try {
                    val parser = SimpleDateFormat(pattern, Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }
                    val parsed = parser.parse(trimmed)
                    if (parsed != null) {
                        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(parsed)
                    }
                } catch (_: Throwable) {
                    // Try next pattern
                }
            }
            return ""
        }

        fun toJsonArrayString(repos: List<GithubRepoItem>): String {
            val arr = JSONArray()
            repos.forEach { arr.put(it.toJsonObject()) }
            return arr.toString()
        }

        /**
         * Strict validator for external links from the GitHub menu:
         * accepts ONLY `https://github.com/...` with no credentials/userinfo, no control characters.
         */
        fun isStrictGithubUrl(rawUrl: String): Boolean {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return false
            if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return false
            val parsed = try {
                URI(trimmed)
            } catch (_: Throwable) {
                return false
            }
            val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return false
            val host = parsed.host?.lowercase(Locale.ROOT) ?: return false
            if (scheme != "https" || host != "github.com") return false
            if (!parsed.userInfo.isNullOrEmpty()) return false
            if (parsed.port != -1 && parsed.port != 443) return false
            val path = parsed.rawPath.orEmpty()
            return path.startsWith("/") && path.length > 1
        }

        /**
         * Extracts clean `owner/repo` and normalized `https://github.com/owner/repo`
         * from git remote URLs (`https://...`, `https://token@github.com/...`, `git@github.com:...`, `ssh://git@github.com/...`)
         * while stripping any embedded token/userinfo so secrets never reach the UI or logs.
         */
        fun parseGithubRemote(rawRemote: String): ParsedGithubRemote? {
            val trimmed = rawRemote.trim()
            if (trimmed.isEmpty() || trimmed.any { it.isISOControl() }) return null

            val rawPath: String = when {
                trimmed.startsWith("git@github.com:", ignoreCase = true) -> {
                    trimmed.substringAfter(':')
                }
                else -> {
                    val uri = try {
                        URI(trimmed)
                    } catch (_: Throwable) {
                        return null
                    }
                    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
                    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
                    if (host != "github.com") return null
                    if (scheme != "https" && scheme != "http" && scheme != "ssh" && scheme != "git") return null
                    uri.path.orEmpty()
                }
            }

            val cleanedPath = rawPath.trim('/').removeSuffix(".git")
            val parts = cleanedPath.split('/').filter { it.isNotBlank() }
            if (parts.size != 2) return null
            val owner = parts[0]
            val repo = parts[1]
            if (!SAFE_REPO_PART_REGEX.matches(owner) || !SAFE_REPO_PART_REGEX.matches(repo)) return null
            if (owner == "." || owner == ".." || repo == "." || repo == "..") return null

            val fullName = "$owner/$repo"
            return ParsedGithubRemote(
                fullName = fullName,
                httpsUrl = "https://github.com/$fullName",
            )
        }

        fun extractRemoteOriginUrlFromGitConfig(configText: String): String? {
            var currentSection = ""
            var originUrl: String? = null
            var fallbackRemoteUrl: String? = null

            configText.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")) return@forEach
                if (line.startsWith("[") && line.endsWith("]")) {
                    currentSection = line.substring(1, line.length - 1).trim()
                    return@forEach
                }
                if (currentSection.startsWith("remote ", ignoreCase = true) && line.contains('=')) {
                    val key = line.substringBefore('=').trim().lowercase(Locale.ROOT)
                    if (key == "url") {
                        val value = line.substringAfter('=').trim()
                        if (value.isNotEmpty()) {
                            if (currentSection.contains("\"origin\"", ignoreCase = true)) {
                                originUrl = value
                            } else if (fallbackRemoteUrl == null) {
                                fallbackRemoteUrl = value
                            }
                        }
                    }
                }
            }
            return originUrl ?: fallbackRemoteUrl
        }

        fun parseHeadRef(headText: String): Pair<String?, String?> {
            val trimmed = headText.trim()
            if (trimmed.isEmpty()) return null to null
            if (trimmed.startsWith("ref:", ignoreCase = true)) {
                val refPath = trimmed.substringAfter(':').trim()
                val branch = refPath.removePrefix("refs/heads/").takeIf { it.isNotBlank() }
                return branch to null
            }
            return if (HEX_SHA_REGEX.matches(trimmed)) {
                null to trimmed
            } else {
                null to null
            }
        }

        fun resolveRefFromPackedRefs(packedRefsText: String, targetRef: String): String? {
            packedRefsText.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("^")) return@forEach
                val parts = line.split(Regex("\\s+"), limit = 2)
                if (parts.size == 2 && parts[1] == targetRef && HEX_SHA_REGEX.matches(parts[0])) {
                    return parts[0]
                }
            }
            return null
        }

        fun extractHighestTagFromPackedRefs(packedRefsText: String, targetSha: String?): String? {
            var matchedForSha: String? = null
            var lastTag: String? = null
            var previousTagName: String? = null

            packedRefsText.lineSequence().forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEach
                if (line.startsWith("^") && previousTagName != null && !targetSha.isNullOrBlank()) {
                    val peeledSha = line.removePrefix("^").trim()
                    if (peeledSha.equals(targetSha, ignoreCase = true)) {
                        matchedForSha = previousTagName
                    }
                    return@forEach
                }
                val parts = line.split(Regex("\\s+"), limit = 2)
                if (parts.size == 2 && parts[1].startsWith("refs/tags/")) {
                    val tag = parts[1].removePrefix("refs/tags/")
                    previousTagName = tag
                    lastTag = tag
                    if (!targetSha.isNullOrBlank() && parts[0].equals(targetSha, ignoreCase = true)) {
                        matchedForSha = tag
                    }
                } else {
                    previousTagName = null
                }
            }
            return matchedForSha ?: lastTag
        }

        fun formatLastCommitTimestamp(logsHeadText: String, fallbackMillis: Long): String {
            val lastLine = logsHeadText.lineSequence().lastOrNull { it.isNotBlank() }
            if (lastLine != null) {
                val match = LOG_EPOCH_REGEX.find(lastLine)
                val epochSec = match?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (epochSec != null && epochSec > 0L) {
                    return formatTimeHhMmSs(epochSec * 1000L)
                }
            }
            if (fallbackMillis > 0L) {
                return formatTimeHhMmSs(fallbackMillis)
            }
            return ""
        }

        private fun formatTimeHhMmSs(millis: Long): String {
            return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
        }

        fun formatVersionLabel(tagName: String?, branchName: String?, localSha: String?): String {
            return when {
                !tagName.isNullOrBlank() -> tagName
                !localSha.isNullOrBlank() -> localSha.take(7)
                !branchName.isNullOrBlank() -> branchName
                else -> ""
            }
        }

        fun determineRepoStatus(
            branchName: String?,
            localSha: String?,
            remoteSha: String?,
            remoteUrlValid: Boolean,
            isTermux: Boolean = false,
        ): Pair<String, String> {
            if (!remoteUrlValid) {
                return "error" to "URL remote GitHub tidak valid."
            }
            if (!localSha.isNullOrBlank() && !remoteSha.isNullOrBlank() && !localSha.equals(remoteSha, ignoreCase = true)) {
                return "update" to "Dipasang lokal • Ada pembaruan remote (${remoteSha.take(7)})."
            }
            val locationPrefix = if (isTermux) "Dipasang lokal (Termux)" else "Dipasang lokal"
            val branchSuffix = branchName?.takeIf { it.isNotBlank() }?.let { "$locationPrefix • Cabang $it" } ?: locationPrefix
            return "ok" to branchSuffix
        }

        fun extractSafeTermuxPath(docId: String): String? {
            val trimmed = docId.trim()
            if (!trimmed.startsWith(HermesFileRepository.TERMUX_HOME_PATH)) return null
            if (trimmed.any { it.isISOControl() }) return null
            if (trimmed.contains("..")) return null
            return trimmed
        }
    }
}
