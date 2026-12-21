package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.SportChannel
import com.example.ui.components.LiveStatusPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated
import com.example.ui.theme.PitchSurfaceHigh
import com.example.ui.theme.SlateWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft
import kotlinx.coroutines.delay

private enum class SignalStabilityMode(
    val label: String,
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val playbackBufferMs: Int,
    val rebufferMs: Int,
    val liveTargetOffsetMs: Long,
    val liveMaxOffsetMs: Long,
    val maxVideoWidth: Int,
    val maxVideoHeight: Int,
) {
    ULTRA_STABLE(
        label = "Anti-corte",
        minBufferMs = 20_000,
        maxBufferMs = 60_000,
        playbackBufferMs = 3_500,
        rebufferMs = 7_500,
        liveTargetOffsetMs = 12_000L,
        liveMaxOffsetMs = 28_000L,
        maxVideoWidth = 1280,
        maxVideoHeight = 720,
    ),
    STABLE_HD(
        label = "Estable HD",
        minBufferMs = 15_000,
        maxBufferMs = 50_000,
        playbackBufferMs = 2_500,
        rebufferMs = 5_500,
        liveTargetOffsetMs = 8_000L,
        liveMaxOffsetMs = 20_000L,
        maxVideoWidth = 1920,
        maxVideoHeight = 1080,
    ),
    LOW_LATENCY(
        label = "Rápida",
        minBufferMs = 6_000,
        maxBufferMs = 24_000,
        playbackBufferMs = 1_500,
        rebufferMs = 3_500,
        liveTargetOffsetMs = 4_000L,
        liveMaxOffsetMs = 10_000L,
        maxVideoWidth = 1920,
        maxVideoHeight = 1080,
    ),
}

private const val MAX_AUTO_RETRIES = 5
private val RETRY_DELAYS_MS = longArrayOf(1500L, 2500L, 4000L, 6000L, 8000L)

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channel: SportChannel,
    allChannels: List<SportChannel> = emptyList(),
    onSelectChannel: (SportChannel) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isFullscreen by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Ultra Pro Anti-Drop Engine states
    var stabilityMode by remember { mutableStateOf(SignalStabilityMode.STABLE_HD) }
    var autoReconnectEnabled by remember { mutableStateOf(true) }
    var autoFailoverEnabled by remember { mutableStateOf(true) }
    var retryAttempt by remember { mutableIntStateOf(0) }
    var isReconnecting by remember { mutableStateOf(false) }
    var reconnectStatus by remember { mutableStateOf<String?>(null) }
    var streamNonce by remember { mutableIntStateOf(0) }

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Ajustar",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Llenar",
    )

    val otherChannels = remember(allChannels, channel.streamUrl) {
        allChannels.filter { it.isEnabled && it.streamUrl != channel.streamUrl }.take(25)
    }

    // Build hardened ExoPlayer tuned for unstable live HLS/IPTV sports feeds
    val exoPlayer = remember(channel.streamUrl, stabilityMode, streamNonce) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("VexoraFutbolPro/2.0 (Linux; Android)")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
            .setKeepPostFor302Redirects(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                stabilityMode.minBufferMs,
                stabilityMode.maxBufferMs,
                stabilityMode.playbackBufferMs,
                stabilityMode.rebufferMs,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(10_000, false)
            .build()

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoSize(stabilityMode.maxVideoWidth, stabilityMode.maxVideoHeight)
                    .setForceHighestSupportedBitrate(false)
                    .setExceedVideoConstraintsIfNecessary(false)
                    .setExceedRendererCapabilitiesIfNecessary(false),
            )
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(httpFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(5))

        val liveConfig = MediaItem.LiveConfiguration.Builder()
            .setTargetOffsetMs(stabilityMode.liveTargetOffsetMs)
            .setMinOffsetMs(2_000L)
            .setMaxOffsetMs(stabilityMode.liveMaxOffsetMs)
            .setMinPlaybackSpeed(0.97f)
            .setMaxPlaybackSpeed(1.03f)
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(channel.streamUrl)
            .setLiveConfiguration(liveConfig)
            .build()

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
            .apply {
                setMediaItem(mediaItem)
                volume = if (isMuted) 0f else 1f
                playWhenReady = true
                prepare()
            }
    }

    // Reset retry counter when switching channels
    LaunchedEffect(channel.streamUrl) {
        retryAttempt = 0
        isReconnecting = false
        reconnectStatus = null
        errorMessage = null
    }

    // Keep screen awake during playback
    DisposableEffect(context) {
        val window = context.findHostActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Auto-hide controls after 3.5 seconds while playing cleanly
    LaunchedEffect(showControls, isPlaying, errorMessage, isReconnecting) {
        if (showControls && isPlaying && errorMessage == null && !isReconnecting) {
            delay(3500L)
            showControls = false
        }
    }

    // Buffering stall watchdog: auto-recovers if live stream freezes buffering > 12s
    LaunchedEffect(isBuffering, errorMessage, autoReconnectEnabled, channel.streamUrl, streamNonce) {
        if (isBuffering && errorMessage == null && autoReconnectEnabled && !isReconnecting) {
            delay(12_000L)
            if (isBuffering && errorMessage == null) {
                if (retryAttempt < MAX_AUTO_RETRIES) {
                    val nextAttempt = retryAttempt + 1
                    retryAttempt = nextAttempt
                    isReconnecting = true
                    reconnectStatus = "Señal lenta · Optimizando ($nextAttempt/$MAX_AUTO_RETRIES)..."
                    delay(1200L)
                    isReconnecting = false
                    streamNonce++
                }
            }
        }
    }

    // Automatic silent reconnection + optional failover to backup Tigo Sports feed
    LaunchedEffect(isReconnecting, retryAttempt, channel.streamUrl) {
        if (isReconnecting && errorMessage == null) {
            val waitIdx = (retryAttempt - 1).coerceIn(0, RETRY_DELAYS_MS.lastIndex)
            delay(RETRY_DELAYS_MS[waitIdx])
            if (isReconnecting && errorMessage == null) {
                reconnectStatus = "Reconectando señal HD ($retryAttempt/$MAX_AUTO_RETRIES)..."
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
                exoPlayer.play()
                isReconnecting = false
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    errorMessage = null
                    isReconnecting = false
                    reconnectStatus = null
                    retryAttempt = 0
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (autoReconnectEnabled && retryAttempt < MAX_AUTO_RETRIES) {
                    val nextAttempt = retryAttempt + 1
                    retryAttempt = nextAttempt
                    isReconnecting = true
                    showControls = true
                    reconnectStatus = "Corte detectado · Reconexión auto ($nextAttempt/$MAX_AUTO_RETRIES)..."
                } else if (autoFailoverEnabled && otherChannels.isNotEmpty()) {
                    val fallback = otherChannels.first()
                    retryAttempt = 0
                    isReconnecting = false
                    reconnectStatus = null
                    onSelectChannel(fallback)
                } else {
                    isReconnecting = false
                    showControls = true
                    errorMessage = "Señal no disponible (${error.errorCodeName}). Cambia a una señal de respaldo o reintenta."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val activity = context.findHostActivity()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    fun toggleFullscreen() {
        isFullscreen = !isFullscreen
        val activity = context.findHostActivity()
        activity?.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun manualReconnect() {
        errorMessage = null
        retryAttempt = 0
        isReconnecting = false
        reconnectStatus = "Restableciendo señal..."
        isBuffering = true
        streamNonce++
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        if (!isFullscreen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Cerrar reproductor",
                        tint = BroadcastWhite,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = BroadcastWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "SEÑAL ULTRA PRO • ${stabilityMode.label.uppercase()}",
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = NeonGreen,
                    )
                }
                LiveStatusPill(
                    label = if (isReconnecting) "RECON." else "EN VIVO",
                    isLive = !isReconnecting,
                )
            }
        }

        // Video viewport
        Box(
            modifier = (if (isFullscreen) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
            })
                .background(ObsidianBlack)
                .clickable { showControls = !showControls },
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = resizeModes[resizeModeIndex].first
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player != exoPlayer) view.player = exoPlayer
                    view.resizeMode = resizeModes[resizeModeIndex].first
                },
                modifier = Modifier.fillMaxSize(),
            )

            if ((isBuffering || isReconnecting) && errorMessage == null) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBlack.copy(alpha = 0.72f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        color = if (isReconnecting) WarningAmber else NeonGreen,
                        strokeWidth = 2.5.dp,
                    )
                    Text(
                        text = reconnectStatus ?: "Conectando señal estabilizada...",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        color = if (isReconnecting) WarningAmber else BroadcastWhite,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBlack.copy(alpha = 0.93f))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "SEÑAL CAÍDA TEMPORALMENTE",
                        style = MaterialTheme.typography.titleMedium,
                        color = LiveRed,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateWhite,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = ::manualReconnect,
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reintentar", fontWeight = FontWeight.Bold)
                        }
                        if (otherChannels.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onSelectChannel(otherChannels.first()) },
                                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Respaldo", color = BroadcastWhite)
                            }
                        }
                    }
                }
            }

            // Custom auto-hiding control bar
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls || errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBlack.copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                                tint = NeonGreen,
                            )
                        }
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else 1f
                            },
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Activar audio" else "Silenciar",
                                tint = BroadcastWhite,
                            )
                        }
                        IconButton(onClick = ::manualReconnect) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reconectar señal",
                                tint = NeonGreen,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AspectRatio,
                                contentDescription = "Formato: ${resizeModes[resizeModeIndex].second}",
                                tint = BroadcastWhite,
                            )
                        }
                        IconButton(onClick = ::toggleFullscreen) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                                contentDescription = if (isFullscreen) "Salir de pantalla completa" else "Pantalla completa",
                                tint = BroadcastWhite,
                            )
                        }
                    }
                }
            }
        }

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Ultra Pro Anti-Drop Engine Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = NeonGreenSoft.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(channel.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "Motor anti-cortes activo · Buffer ${stabilityMode.minBufferMs / 1000}s–${stabilityMode.maxBufferMs / 1000}s",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SlateWhite,
                                    )
                                }
                            }

                            // Stability Mode Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SignalStabilityMode.entries.forEach { mode ->
                                    val selected = stabilityMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { stabilityMode = mode },
                                        label = {
                                            Text(
                                                text = mode.label,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonGreen,
                                            selectedLabelColor = ObsidianBlack,
                                            containerColor = PitchSurfaceHigh,
                                            labelColor = SlateWhite,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("stability_mode_${mode.name.lowercase()}"),
                                    )
                                }
                            }

                            // Anti-drop toggles + manual reconnect
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable { autoReconnectEnabled = !autoReconnectEnabled }
                                        .testTag("toggle_auto_reconnect"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (autoReconnectEnabled) NeonGreenSoft else PitchSurfaceHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (autoReconnectEnabled) NeonGreen else PitchBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                    ) {
                                        Icon(
                                            Icons.Filled.Autorenew,
                                            contentDescription = null,
                                            tint = if (autoReconnectEnabled) NeonGreen else MutedAsh,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (autoReconnectEnabled) "ANTI-CORTES: ON" else "ANTI-CORTES: OFF",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = if (autoReconnectEnabled) NeonGreen else SlateWhite,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clickable { autoFailoverEnabled = !autoFailoverEnabled }
                                        .testTag("toggle_auto_failover"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (autoFailoverEnabled) WarningAmberSoft else PitchSurfaceHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (autoFailoverEnabled) WarningAmber else PitchBorder,
                                    ),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                    ) {
                                        Icon(
                                            Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = if (autoFailoverEnabled) WarningAmber else MutedAsh,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (autoFailoverEnabled) "RESPALDO: AUTO" else "RESPALDO: MANUAL",
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = if (autoFailoverEnabled) WarningAmber else SlateWhite,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (otherChannels.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Señales de respaldo (Tigo / FOX)",
                            subtitle = "Cambia al instante si una señal baja",
                        )
                    }
                    items(otherChannels, key = { "zap_${it.id}" }) { nextCh ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectChannel(nextCh) },
                            shape = RoundedCornerShape(14.dp),
                            color = PitchSurfaceElevated,
                            border = BorderStroke(1.dp, PitchBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nextCh.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${nextCh.countryCode} · ${nextCh.sourceLabel}", fontFamily = MonoFontFamily, fontSize = 10.sp, color = MutedAsh)
                                }
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir", tint = NeonGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
