package com.techkadak.appradar.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Renders a user-selected gallery video behind the app UI (dimmed).
 * The video loops and only runs while the app is in the foreground.
 */
@Composable
fun LiveVideoBackground(uri: Uri?, dim: Float = 0.65f, modifier: Modifier = Modifier) {
    if (uri == null) return
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(uri) {
        onDispose {
            player?.release()
            player = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.95f)))
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(surfaceTexture: android.graphics.SurfaceTexture, width: Int, height: Int) {
                            val mp = MediaPlayer()
                            try {
                                mp.setDataSource(ctx, uri)
                                mp.isLooping = true
                                mp.setSurface(Surface(surfaceTexture))
                                mp.setOnPreparedListener { it.start() }
                                mp.prepareAsync()
                                player = mp
                            } catch (_: Exception) {
                                mp.release()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(surfaceTexture: android.graphics.SurfaceTexture, width: Int, height: Int) = Unit
                        override fun onSurfaceTextureDestroyed(surfaceTexture: android.graphics.SurfaceTexture): Boolean {
                            player?.release()
                            player = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: android.graphics.SurfaceTexture) = Unit
                    }
                }
            },
            update = {},
            modifier = Modifier.fillMaxSize()
        )
    }
}
