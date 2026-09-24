package com.aligna.health.presentation.player

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.aligna.health.R
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import kotlinx.coroutines.launch

private enum class VideoState { LOADING, READY, ERROR }

/**
 * Reproductor Media3 en streaming: los videos viven en internet,
 * nada va empaquetado en la app. Muestra carga, error con reintento
 * y botón para abrir en el navegador como red de seguridad.
 */
@Composable
fun VideoPlayer(url: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var retry by remember(url) { mutableIntStateOf(0) }
    var state by remember(url, retry) { mutableStateOf(VideoState.LOADING) }

    val player = remember(url, retry) {        ExoPlayer.Builder(ctx).build().apply {
            playWhenReady = false
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    state = when (playbackState) {
                        Player.STATE_READY, Player.STATE_ENDED -> VideoState.READY
                        else -> VideoState.LOADING
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    state = VideoState.ERROR
                }
            })
            setMediaItem(MediaItem.fromUri(url))
            prepare()
        }
    }
    DisposableEffect(url, retry) { onDispose { player.release() } }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noAppMsg = stringResource(R.string.video_no_app)

    fun openBrowser() {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            state = VideoState.ERROR
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    Box(modifier) {
        AndroidView(
            factory = {
                PlayerView(it).apply {
                    this.player = player
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (state == VideoState.LOADING) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        if (state == VideoState.ERROR) {
            Card(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.video_error),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AlignaButton(
                            text = stringResource(R.string.video_retry),
                            onClick = { retry++ },
                            modifier = Modifier.weight(1f),
                            style = AlignaButtonStyle.Ghost
                        )
                        AlignaButton(
                            text = stringResource(R.string.video_open_browser),
                            onClick = ::openBrowser,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}
