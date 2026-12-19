package com.example.triduofit.gym

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.content.Context
import java.io.File
import kotlinx.coroutines.awaitCancellation

@Composable
internal fun ExerciseVideo(source: Uri, name: String, running: Boolean, elapsed: Long, modifier: Modifier, fallback: @Composable () -> Unit) {
    val context = LocalContext.current
    val currentTime by rememberUpdatedState(elapsed)
    var failed by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf<MediaPlayer?>(null) }
    if (failed) {
        fallback()
        return
    }

    // A texture keeps the rounded corners and scrolls with the exercise card.
    AndroidEmbeddedExternalSurface(modifier.semantics { contentDescription = name }) {
        onSurface { surface, _, _ ->
            val player = MediaPlayer()
            try {
                player.setSurface(surface)
                player.setVolume(0f, 0f)
                player.setOnErrorListener { _, _, _ ->
                    ready = null
                    failed = true
                    true
                }
                player.setOnPreparedListener {
                    it.isLooping = true
                    it.seekTo(currentTime % it.duration.coerceAtLeast(1), MediaPlayer.SEEK_CLOSEST)
                    ready = it
                }
                player.setDataSource(context, source)
                player.prepareAsync()
                awaitCancellation()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            } finally {
                ready = null
                player.release()
            }
        }
    }
    LaunchedEffect(ready, running) {
        val player = ready ?: return@LaunchedEffect
        if (running) player.start() else if (player.isPlaying) player.pause()
    }
}

internal fun Context.exerciseClip(id: String): Uri? {
    val local = File(filesDir, "gym-videos/$id.mp4")
    if (local.isFile) return Uri.fromFile(local)
    val raw = resources.getIdentifier("gym_$id", "raw", packageName)
    return if (raw == 0) null else Uri.parse("android.resource://$packageName/$raw")
}
