// Ganti baris package ini sesuai package aplikasimu
package com.example.app

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

// Pasang di MainActivity.onCreate: lifecycle.addObserver(TermuxBridge(this))
class TermuxBridge(private val activity: ComponentActivity) : DefaultLifecycleObserver {
    private val token = "Kafka" // samakan dengan bridge.py
    private val permission = "com.termux.permission.RUN_COMMAND"
    private var timer: ScheduledExecutorService? = null
    private var asked = false
    private var shown = false

    override fun onStart(owner: LifecycleOwner) {
        if (activity.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            activity.requestPermissions(arrayOf(permission), 100)
        }
        timer = Executors.newSingleThreadScheduledExecutor().also {
            it.scheduleWithFixedDelay({ ping() }, 0, 5, TimeUnit.SECONDS)
        }
    }

    // Ping berhenti, bridge mematikan server setelah 30 detik
    override fun onStop(owner: LifecycleOwner) {
        timer?.shutdownNow()
        timer = null
    }

    private fun ping() {
        try {
            val json = JSONObject(get("/ping"))
            if (json.getBoolean("adaUpdate") && !json.getBoolean("updating") && !asked) {
                asked = true
                activity.runOnUiThread { askUpdate(json.getString("lama"), json.getString("baru")) }
            }
            val status = json.getString("cek")
            if (!shown && status != "mengecek" && !json.getBoolean("adaUpdate")) {
                shown = true
                val text = if (status == "selesai") "9Router ${json.getString("lama")} sudah terbaru"
                           else "Gagal mengecek versi 9Router"
                activity.runOnUiThread { Toast.makeText(activity, text, Toast.LENGTH_LONG).show() }
            }
        } catch (e: Exception) {
            startBridge() // bridge belum jalan
        }
    }

    private fun get(path: String): String {
        val c = URL("http://127.0.0.1:8765$path").openConnection() as HttpURLConnection
        c.connectTimeout = 3000
        c.readTimeout = 3000
        c.setRequestProperty("X-Token", token)
        return try {
            c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    private fun startBridge() {
        val intent = Intent("com.termux.RUN_COMMAND")
            .setClassName("com.termux", "com.termux.app.RunCommandService")
            .putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/python")
            .putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("/data/data/com.termux/files/home/bridge.py"))
            .putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) activity.startForegroundService(intent)
            else activity.startService(intent)
        } catch (e: Exception) {
            Log.e("TermuxBridge", "Gagal menjalankan bridge", e)
        }
    }

    private fun askUpdate(old: String, new: String) {
        if (activity.isFinishing) return
        AlertDialog.Builder(activity)
            .setTitle("Update 9Router")
            .setMessage("Update $old ke $new?")
            .setPositiveButton("Update") { _, _ -> shown = false; Thread { runCatching { get("/update") } }.start() }
            .setNegativeButton("Nanti", null)
            .show()
    }
}
