package com.example.termux

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

object TermuxController {
    const val TERMUX_PACKAGE = "com.termux"
    const val TERMUX_RUN_COMMAND_SERVICE = "com.termux.app.RunCommandService"
    const val ACTION_RUN_COMMAND = "com.termux.RUN_COMMAND"
    const val EXTRA_COMMAND_PATH = "com.termux.RUN_COMMAND_PATH"
    const val EXTRA_ARGUMENTS = "com.termux.RUN_COMMAND_ARGUMENTS"
    const val EXTRA_WORKDIR = "com.termux.RUN_COMMAND_WORKDIR"
    const val EXTRA_BACKGROUND = "com.termux.RUN_COMMAND_BACKGROUND"

    const val PERMISSION_RUN_COMMAND = "com.termux.permission.RUN_COMMAND"

    const val AI_COMMAND_PATH = "/data/data/com.termux/files/usr/bin/ai"
    const val GIT_COMMAND_PATH = "/data/data/com.termux/files/usr/bin/git"
    const val TERMUX_WORKDIR = "/data/data/com.termux/files/home"
    const val ARG_START = "2"
    const val ARG_STOP = "3"

    sealed class CommandResult {
        data object Sent : CommandResult()
        data object TermuxNotInstalled : CommandResult()
        data object PermissionDenied : CommandResult()
        data class Failed(val message: String) : CommandResult()
    }

    fun isTermuxInstalled(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    TERMUX_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0L),
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(TERMUX_PACKAGE, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    fun hasRunCommandPermission(context: Context): Boolean {
        return try {
            ContextCompat.checkSelfPermission(
                context,
                PERMISSION_RUN_COMMAND,
            ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
    }

    fun buildCommandIntent(arg: String): Intent {
        return Intent().apply {
            setClassName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
            action = ACTION_RUN_COMMAND
            putExtra(EXTRA_COMMAND_PATH, AI_COMMAND_PATH)
            putExtra(EXTRA_ARGUMENTS, arrayOf(arg))
            putExtra(EXTRA_WORKDIR, TERMUX_WORKDIR)
            putExtra(EXTRA_BACKGROUND, true)
        }
    }

    fun buildGitCommandIntent(args: Array<String>, workdir: String = TERMUX_WORKDIR): Intent {
        return Intent().apply {
            setClassName(TERMUX_PACKAGE, TERMUX_RUN_COMMAND_SERVICE)
            action = ACTION_RUN_COMMAND
            putExtra(EXTRA_COMMAND_PATH, GIT_COMMAND_PATH)
            putExtra(EXTRA_ARGUMENTS, args)
            putExtra(EXTRA_WORKDIR, workdir)
            putExtra(EXTRA_BACKGROUND, true)
        }
    }

    fun sendStartCommand(context: Context): CommandResult = sendCommand(context, ARG_START)

    fun sendStopCommand(context: Context): CommandResult = sendCommand(context, ARG_STOP)

    fun sendGitCommand(
        context: Context,
        args: Array<String>,
        workdir: String = TERMUX_WORKDIR,
        actionLabel: String = "git",
    ): CommandResult {
        if (!isTermuxInstalled(context)) {
            TermuxLogger.warn("GitHub", "Perintah '$actionLabel' dibatalkan: Termux belum terpasang.")
            return CommandResult.TermuxNotInstalled
        }
        if (!hasRunCommandPermission(context)) {
            TermuxLogger.warn("Izin", "Perintah '$actionLabel' ditolak: izin $PERMISSION_RUN_COMMAND belum diberikan.")
            return CommandResult.PermissionDenied
        }
        if (args.any { line -> line.any { it.isISOControl() } }) {
            return CommandResult.Failed("Argumen git tidak valid")
        }
        val intent = buildGitCommandIntent(args = args, workdir = workdir)
        return try {
            try {
                val component = context.startService(intent)
                if (component == null) {
                    val msg = "Layanan RunCommandService Termux tidak ditemukan"
                    TermuxLogger.error("GitHub", "Gagal '$actionLabel': $msg")
                    return CommandResult.Failed(msg)
                }
            } catch (ise: IllegalStateException) {
                TermuxLogger.warn("GitHub", "startService ditolak, mencoba startForegroundService untuk '$actionLabel'")
                ContextCompat.startForegroundService(context, intent)
            }
            TermuxLogger.info("GitHub", "Perintah '$actionLabel' dikirim ke Termux RunCommandService")
            CommandResult.Sent
        } catch (se: SecurityException) {
            TermuxLogger.error("Izin", "SecurityException saat menjalankan '$actionLabel'")
            CommandResult.PermissionDenied
        } catch (t: Throwable) {
            val msg = t.localizedMessage ?: "Gagal menjalankan perintah git Termux"
            TermuxLogger.error("GitHub", "Error '$actionLabel': $msg")
            CommandResult.Failed(msg)
        }
    }

    fun sendCommand(context: Context, arg: String): CommandResult {
        if (!isTermuxInstalled(context)) {
            TermuxLogger.warn("Termux", "Perintah '$arg' dibatalkan: paket $TERMUX_PACKAGE belum terpasang.")
            return CommandResult.TermuxNotInstalled
        }
        if (!hasRunCommandPermission(context)) {
            TermuxLogger.warn("Izin", "Perintah '$arg' ditolak: izin $PERMISSION_RUN_COMMAND belum diberikan.")
            return CommandResult.PermissionDenied
        }
        val intent = buildCommandIntent(arg)
        return try {
            try {
                val component = context.startService(intent)
                if (component == null) {
                    val msg = "Layanan RunCommandService Termux tidak ditemukan"
                    TermuxLogger.error("Termux", "Gagal '$arg': $msg")
                    return CommandResult.Failed(msg)
                }
            } catch (ise: IllegalStateException) {
                TermuxLogger.warn("Termux", "startService ditolak (${ise.message ?: "background"}), mencoba startForegroundService untuk '$arg'")
                ContextCompat.startForegroundService(context, intent)
            }
            TermuxLogger.success("Termux", "Perintah '$AI_COMMAND_PATH $arg' dikirim ke $TERMUX_RUN_COMMAND_SERVICE")
            CommandResult.Sent
        } catch (se: SecurityException) {
            TermuxLogger.error("Izin", "SecurityException saat menjalankan '$arg': ${se.localizedMessage ?: "Ditolak Termux"}")
            CommandResult.PermissionDenied
        } catch (t: Throwable) {
            val msg = t.localizedMessage ?: "Gagal menjalankan perintah Termux"
            TermuxLogger.error("Termux", "Error perintah '$arg': $msg")
            CommandResult.Failed(msg)
        }
    }

    fun openAppInfoSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
