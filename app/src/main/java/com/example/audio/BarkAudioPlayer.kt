package com.example.audio

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicLong

class BarkAudioPlayer {
    private val TAG = "BarkAudioPlayer"
    private var mediaPlayer: MediaPlayer? = null
    private val activeGeneration = AtomicLong(0L)

    private val _currentlyPlayingPath = MutableStateFlow<String?>(null)
    val currentlyPlayingPath: StateFlow<String?> = _currentlyPlayingPath.asStateFlow()

    fun playAudioFile(filePath: String, onCompletion: (() -> Unit)? = null) {
        stop()
        val file = File(filePath)
        if (!file.exists()) {
            Log.e(TAG, "Audio file does not exist: $filePath")
            return
        }

        val generation = activeGeneration.incrementAndGet()
        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnPreparedListener { mp ->
                    if (activeGeneration.get() == generation) {
                        _currentlyPlayingPath.value = filePath
                        mp.start()
                    } else {
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                setOnCompletionListener {
                    if (activeGeneration.get() == generation) {
                        stop()
                        onCompletion?.invoke()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (activeGeneration.get() == generation) {
                        stop()
                    }
                    true
                }
            }
            mediaPlayer = player
            _currentlyPlayingPath.value = filePath
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Failed playing audio file: $filePath", e)
            stop()
        }
    }

    fun stop() {
        activeGeneration.incrementAndGet()
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping MediaPlayer", e)
        }
        mediaPlayer = null
        _currentlyPlayingPath.value = null
    }

    fun isPlaying(filePath: String): Boolean {
        return _currentlyPlayingPath.value == filePath
    }
}
