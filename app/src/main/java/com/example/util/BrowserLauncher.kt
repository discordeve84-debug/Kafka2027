package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object BrowserLauncher {
    const val CHROME_PACKAGE = "com.android.chrome"

    fun isSafeWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val parsed = try {
            java.net.URI(trimmed)
        } catch (_: Throwable) {
            return false
        }
        val scheme = parsed.scheme?.lowercase() ?: return false
        return (scheme == "http" || scheme == "https") && !parsed.host.isNullOrBlank()
    }

    fun openUrl(context: Context, url: String): Result<Unit> {
        val trimmed = url.trim()
        if (!isSafeWebUrl(trimmed)) {
            return Result.failure(IllegalArgumentException("URL tidak valid atau protokol tidak didukung"))
        }
        val uri = Uri.parse(trimmed)
        val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(CHROME_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chromeIntent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            openWithDefaultBrowser(context, uri)
        } catch (_: SecurityException) {
            openWithDefaultBrowser(context, uri)
        } catch (_: Throwable) {
            openWithDefaultBrowser(context, uri)
        }
    }

    private fun openWithDefaultBrowser(context: Context, uri: Uri): Result<Unit> {
        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(fallbackIntent)
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(
                Exception("Tidak ada browser yang tersedia untuk membuka $uri", t),
            )
        }
    }
}
