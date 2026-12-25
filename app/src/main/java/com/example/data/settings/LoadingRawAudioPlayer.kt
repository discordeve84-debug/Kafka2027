package com.example.data.settings

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper

class LoadingRawAudioPlayer {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var pausedByLifecycle: Boolean = false
    private var isReleased: Boolean = false

    fun start(
        context: Context,
        loadingId: String?,
        positionSeconds: Double = 0.0,
    ) {
        val appContext = context.applicationContext
        runOnMain {
            if (isReleased) return@runOnMain
            stopInternal()
            val resId = LoadingMediaAssetResponder.rawResForId(loadingId)
            val afd = runCatching { appContext.resources.openRawResourceFd(resId) }.getOrNull()
                ?: return@runOnMain
            val player = MediaPlayer()
            val configured = runCatching {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build(),
                )
                player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                player.setVolume(1f, 1f)
                player.isLooping = false
                player.setOnCompletionListener { mp ->
                    if (mediaPlayer === mp) {
                        stopInternal()
                    } else {
                        runCatching { mp.release() }
                    }
                }
                player.setOnErrorListener { mp, _, _ ->
                    if (mediaPlayer === mp) {
                        stopInternal()
                    } else {
                        runCatching { mp.release() }
                    }
                    true
                }
                player.prepare()
                val seekMs = (positionSeconds * 1000.0).toInt()
                if (seekMs in 80 until (player.duration - 200).coerceAtLeast(80)) {
                    player.seekTo(seekMs)
                }
                player.start()
                true
            }.getOrDefault(false)
            runCatching { afd.close() }
            if (configured) {
                mediaPlayer = player
                pausedByLifecycle = false
            } else {
                runCatching { player.release() }
            }
        }
    }

    fun pauseForLifecycle() {
        runOnMain {
            val mp = mediaPlayer ?: return@runOnMain
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    pausedByLifecycle = true
                }
            }
        }
    }

    fun resumeFromLifecycle() {
        runOnMain {
            if (isReleased || !pausedByLifecycle) return@runOnMain
            pausedByLifecycle = false
            val mp = mediaPlayer ?: return@runOnMain
            runCatching {
                if (!mp.isPlaying) {
                    mp.start()
                }
            }
        }
    }

    fun stop() {
        runOnMain {
            stopInternal()
        }
    }

    fun release() {
        runOnMain {
            isReleased = true
            stopInternal()
        }
    }

    private fun stopInternal() {
        pausedByLifecycle = false
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) {
                    mp.stop()
                }
            }
            runCatching { mp.release() }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}
