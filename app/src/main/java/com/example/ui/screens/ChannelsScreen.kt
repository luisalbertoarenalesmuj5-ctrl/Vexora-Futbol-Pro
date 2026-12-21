package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.ChannelHealthInfo
import com.example.data.model.ChannelHealthState
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.ui.VexoraUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LivePulseDot
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.LiveRed
import com.example.ui.theme.LiveRedSoft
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

private enum class HealthFilter {
    ALL,
    ONLINE,
    OFFLINE,
}

@Composable
fun ChannelsScreen(
    state: VexoraUiState,
    onPlayChannel: (SportChannel) -> Unit,
    onSyncSportsChannels: () -> Unit,
    onSyncAllSports: () -> Unit,
    onAnalyzeChannels: (List<SportChannel>) -> Unit,
    onStopAnalyzeChannels: () -> Unit,
    onAnalyzeSingleChannel: (SportChannel) -> Unit,
    onAddManualChannel: (name: String, url: String, group: String, countryCode: String) -> Unit,
    onImportM3uUrl: (String) -> Unit,
    onImportM3uUri: (android.net.Uri) -> Unit,
    onToggleFavorite: (SportChannel) -> Unit,
    onDeleteChannel: (SportChannel) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showM3uDialog by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var healthFilter by remember { mutableStateOf(HealthFilter.ALL) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportM3uUri(uri)
    }

    val enabledChannels = state.channels.filter { it.isEnabled }
    val groups = remember(enabledChannels) {
        enabledChannels.map { it.groupTitle }.distinct().sorted()
    }
    val groupFilteredChannels = remember(enabledChannels, selectedGroup, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        enabledChannels.filter { ch ->
            (selectedGroup == null || ch.groupTitle == selectedGroup) &&
                (q.isBlank() || ch.name.lowercase().contains(q) || ch.groupTitle.lowercase().contains(q))
        }
    }
    val onlineCount = remember(enabledChannels, state.channelHealth) {
        enabledChannels.count { state.channelHealth[it.id]?.state == ChannelHealthState.ONLINE }
    }
    val offlineCount = remember(enabledChannels, state.channelHealth) {
        enabledChannels.count { state.channelHealth[it.id]?.state == ChannelHealthState.OFFLINE }
    }
    val hasHealthResults = onlineCount > 0 || offlineCount > 0 || state.isAnalyzingChannels

    val visibleChannels = remember(groupFilteredChannels, healthFilter, state.channelHealth) {
        when (healthFilter) {
            HealthFilter.ALL -> groupFilteredChannels
            HealthFilter.ONLINE -> groupFilteredChannels.filter {
                state.channelHealth[it.id]?.state == ChannelHealthState.ONLINE
            }
            HealthFilter.OFFLINE -> groupFilteredChannels.filter {
                state.channelHealth[it.id]?.state == ChannelHealthState.OFFLINE
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("channels_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Tigo Sports en vivo",
                subtitle = "${enabledChannels.size} señales Tigo Sports · Ultra Pro anti-cortes",
            )
        }

        // Security / Source banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NeonGreenSoft,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "Solo Tigo Sports",
                        tint = NeonGreen,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "Mostrando exclusivamente señales de Tigo Sports con motor anti-cortes, buffer inteligente y reconexión automática.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateWhite,
                    )
                }
            }
        }

        // Action Buttons: Sync Sports / Import URL / Pick File / Add Manual
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSyncSportsChannels,
                        enabled = !state.isImportingM3u && !state.isAnalyzingChannels,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonGreen,
                            contentColor = ObsidianBlack,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sync_sports_m3u_button"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Solo Tigo Sports", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onSyncAllSports,
                        enabled = !state.isImportingM3u && !state.isAnalyzingChannels,
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sync_all_sports_button"),
                    ) {
                        Text("+ Todos deportes", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite, maxLines = 1)
                    }
                }

                // Live / Down Channel Analyzer Button
                Button(
                    onClick = {
                        if (state.isAnalyzingChannels) {
                            onStopAnalyzeChannels()
                        } else {
                            healthFilter = HealthFilter.ALL
                            onAnalyzeChannels(groupFilteredChannels)
                        }
                    },
                    enabled = enabledChannels.isNotEmpty() && !state.isImportingM3u,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isAnalyzingChannels) LiveRedSoft else PitchSurfaceElevated,
                        contentColor = if (state.isAnalyzingChannels) LiveRed else NeonGreen,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (state.isAnalyzingChannels) LiveRed.copy(alpha = 0.7f) else NeonGreen.copy(alpha = 0.7f),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("analyze_channels_button"),
                ) {
                    if (state.isAnalyzingChannels) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = LiveRed,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Detener análisis (${state.analyzeCheckedCount}/${state.analyzeTotalCount})",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    } else {
                        Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Analizador de canales: En vivo / Caído",
                            style = MaterialTheme.typography.labelLarge,
                            color = BroadcastWhite,
                            maxLines = 1,
                        )
                    }
                }

                if (hasHealthResults) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.isAnalyzingChannels && state.analyzeTotalCount > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    (state.analyzeCheckedCount.toFloat() / state.analyzeTotalCount.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = NeonGreen,
                                trackColor = PitchSurfaceHigh,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HealthFilterPill(
                                label = "EN VIVO",
                                count = onlineCount,
                                selected = healthFilter == HealthFilter.ONLINE,
                                accentColor = NeonGreen,
                                softColor = NeonGreenSoft,
                                showPulse = onlineCount > 0,
                                onClick = {
                                    healthFilter = if (healthFilter == HealthFilter.ONLINE) HealthFilter.ALL else HealthFilter.ONLINE
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_status_online"),
                            )
                            HealthFilterPill(
                                label = "CAÍDOS",
                                count = offlineCount,
                                selected = healthFilter == HealthFilter.OFFLINE,
                                accentColor = LiveRed,
                                softColor = LiveRedSoft,
                                showPulse = false,
                                onClick = {
                                    healthFilter = if (healthFilter == HealthFilter.OFFLINE) HealthFilter.ALL else HealthFilter.OFFLINE
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_status_offline"),
                            )
                            HealthFilterPill(
                                label = "TODOS",
                                count = groupFilteredChannels.size,
                                selected = healthFilter == HealthFilter.ALL,
                                accentColor = BroadcastWhite,
                                softColor = PitchSurfaceElevated,
                                showPulse = false,
                                onClick = { healthFilter = HealthFilter.ALL },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("filter_status_all"),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showM3uDialog = true },
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_m3u_url_button"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("URL M3U", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        border = BorderStroke(1.dp, PitchBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_m3u_file_button"),
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Archivo", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { showManualDialog = true },
                        border = BorderStroke(1.dp, PitchBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_manual_channel_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Manual", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite, maxLines = 1)
                    }
                }
            }
        }

        if (state.isImportingM3u) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PitchSurfaceElevated)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NeonGreen, strokeWidth = 2.dp)
                    Text("Analizando lista M3U autorizada...", style = MaterialTheme.typography.bodyMedium, color = BroadcastWhite)
                }
            }
        }

        // Groups Filter
        if (groups.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                            label = { Text("Todos (${enabledChannels.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGreen,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = PitchSurfaceElevated,
                                labelColor = SlateWhite,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                    items(groups, key = { it }) { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = if (selectedGroup == group) null else group },
                            label = { Text(group, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonGreen,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = PitchSurfaceElevated,
                                labelColor = SlateWhite,
                            ),
                            modifier = Modifier.height(48.dp),
                        )
                    }
                }
            }
        }

        if (visibleChannels.isEmpty()) {
            item {
                val (emptyTitle, emptyMsg) = when {
                    enabledChannels.isEmpty() -> "Sin canales cargados" to
                        "Importa un archivo M3U/M3U8 autorizado o agrega un canal HLS para abrirlo en el reproductor nativo."
                    healthFilter == HealthFilter.ONLINE -> "Sin canales en vivo aún" to
                        "No hay canales confirmados en línea con el filtro actual. Ejecuta el analizador para comprobar su estado."
                    healthFilter == HealthFilter.OFFLINE -> "Sin canales caídos" to
                        "Ningún canal analizado ha fallado por ahora."
                    else -> "Sin resultados" to "No hay canales que coincidan con tu búsqueda o filtro."
                }
                EmptyStateView(
                    title = emptyTitle,
                    message = emptyMsg,
                    showArtwork = enabledChannels.isEmpty(),
                )
            }
        } else {
            items(visibleChannels, key = { it.id }) { channel ->
                ChannelRowCard(
                    channel = channel,
                    health = state.channelHealth[channel.id],
                    isFavorite = state.favoriteKeys.contains("channel_${channel.id}"),
                    onPlay = { onPlayChannel(channel) },
                    onCheckHealth = { onAnalyzeSingleChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    onDelete = { onDeleteChannel(channel) },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showM3uDialog) {
        ImportM3uDialog(
            initialUrl = state.settings.lastM3uUrl,
            onDismiss = { showM3uDialog = false },
            onConfirm = { url ->
                showM3uDialog = false
                onImportM3uUrl(url)
            },
        )
    }

    if (showManualDialog) {
        AddChannelDialog(
            onDismiss = { showManualDialog = false },
            onConfirm = { name, url, group, country ->
                showManualDialog = false
                onAddManualChannel(name, url, group, country)
            },
        )
    }
}

@Composable
private fun HealthFilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    softColor: androidx.compose.ui.graphics.Color,
    showPulse: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else softColor,
        border = BorderStroke(
            1.dp,
            if (selected) accentColor else accentColor.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            if (showPulse) {
                LivePulseDot(
                    color = if (selected) ObsidianBlack else accentColor,
                    size = 6.dp,
                )
            }
            Text(
                text = "$label ($count)",
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (selected) ObsidianBlack else accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChannelRowCard(
    channel: SportChannel,
    health: ChannelHealthInfo?,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onCheckHealth: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val flag = VexoraLeagues.all.firstOrNull { it.countryCode == channel.countryCode }?.flagEmoji ?: "\uD83D\uDCFA"
    val borderColor = when (health?.state) {
        ChannelHealthState.ONLINE -> NeonGreen.copy(alpha = 0.7f)
        ChannelHealthState.OFFLINE -> LiveRed.copy(alpha = 0.7f)
        ChannelHealthState.CHECKING -> WarningAmber.copy(alpha = 0.6f)
        else -> if (channel.isVerified) NeonGreen.copy(alpha = 0.45f) else PitchBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PitchSurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (!channel.logoUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = channel.logoUrl,
                        contentDescription = channel.name,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        error = {
                            Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonGreen)
                        },
                    )
                } else {
                    Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonGreen)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(flag, fontSize = 13.sp)
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = BroadcastWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (channel.isVerified) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "Canal verificado",
                            tint = NeonGreen,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChannelHealthBadge(
                        health = health,
                        onClick = onCheckHealth,
                        modifier = Modifier.testTag("channel_status_badge_${channel.id}"),
                    )
                    Text(
                        text = channel.groupTitle,
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = MutedAsh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }

            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Favorito",
                    tint = if (isFavorite) NeonGreen else MutedAsh,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Eliminar canal",
                    tint = LiveRed.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (health?.state == ChannelHealthState.OFFLINE) LiveRedSoft else NeonGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Reproducir ${channel.name}",
                    tint = if (health?.state == ChannelHealthState.OFFLINE) LiveRed else ObsidianBlack,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ChannelHealthBadge(
    health: ChannelHealthInfo?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = health?.state ?: ChannelHealthState.UNKNOWN
    val (bg, fg, border, label) = when (state) {
        ChannelHealthState.ONLINE -> Quad(
            NeonGreenSoft,
            NeonGreen,
            NeonGreen.copy(alpha = 0.6f),
            if (health?.latencyMs != null) "EN VIVO · ${health.latencyMs}ms" else "EN VIVO",
        )
        ChannelHealthState.OFFLINE -> Quad(
            LiveRedSoft,
            LiveRed,
            LiveRed.copy(alpha = 0.6f),
            if (health?.httpCode != null) "CAÍDO · ${health.httpCode}" else "CAÍDO",
        )
        ChannelHealthState.CHECKING -> Quad(
            WarningAmberSoft,
            WarningAmber,
            WarningAmber.copy(alpha = 0.6f),
            "PROBANDO...",
        )
        ChannelHealthState.UNKNOWN -> Quad(
            PitchSurfaceHigh,
            SlateWhite,
            PitchBorder,
            "PROBAR",
        )
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            when (state) {
                ChannelHealthState.ONLINE -> LivePulseDot(color = NeonGreen, size = 5.dp)
                ChannelHealthState.OFFLINE -> Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(LiveRed),
                )
                ChannelHealthState.CHECKING -> CircularProgressIndicator(
                    modifier = Modifier.size(9.dp),
                    color = WarningAmber,
                    strokeWidth = 1.5.dp,
                )
                ChannelHealthState.UNKNOWN -> Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(MutedAsh),
                )
            }
            Text(
                text = label,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun ImportM3uDialog(
    initialUrl: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text("Agregar URL M3U (solo deportes)", style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pega cualquier enlace IPTV M3U/M3U8. Solo se importarán canales de deportes y NO borrará tus señales actuales de Tigo Sports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedAsh,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL de lista M3U") },
                    placeholder = { Text("https://ejemplo.com/lista.m3u") },
                    singleLine = true,
                    colors = vexoraTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(url) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
            ) {
                Text("Agregar deportes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = SlateWhite)
            }
        },
    )
}

@Composable
private fun AddChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, group: String, country: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Deportes") }
    var country by remember { mutableStateOf("INT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text("Nuevo canal autorizado", style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del canal") },
                    singleLine = true,
                    colors = vexoraTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL HLS (.m3u8) o MP4") },
                    placeholder = { Text("https://.../stream.m3u8") },
                    singleLine = true,
                    colors = vexoraTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = group,
                        onValueChange = { group = it },
                        label = { Text("Categoría") },
                        singleLine = true,
                        colors = vexoraTextFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it.uppercase().take(3) },
                        label = { Text("País") },
                        singleLine = true,
                        colors = vexoraTextFieldColors(),
                        modifier = Modifier.width(92.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, url, group, country) },
                enabled = name.isNotBlank() && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = SlateWhite)
            }
        },
    )
}

@Composable
fun vexoraTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NeonGreen,
    unfocusedBorderColor = PitchBorder,
    focusedLabelColor = NeonGreen,
    unfocusedLabelColor = MutedAsh,
    focusedTextColor = BroadcastWhite,
    unfocusedTextColor = BroadcastWhite,
    cursorColor = NeonGreen,
)
