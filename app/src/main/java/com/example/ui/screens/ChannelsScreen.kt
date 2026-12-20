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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.ui.VexoraUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.CarbonSurface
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

@Composable
fun ChannelsScreen(
    state: VexoraUiState,
    onPlayChannel: (SportChannel) -> Unit,
    onSyncSportsChannels: () -> Unit,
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

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportM3uUri(uri)
    }

    val enabledChannels = state.channels.filter { it.isEnabled }
    val groups = remember(enabledChannels) {
        enabledChannels.map { it.groupTitle }.distinct().sorted()
    }
    val visibleChannels = remember(enabledChannels, selectedGroup, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        enabledChannels.filter { ch ->
            (selectedGroup == null || ch.groupTitle == selectedGroup) &&
                (q.isBlank() || ch.name.lowercase().contains(q) || ch.groupTitle.lowercase().contains(q))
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
                title = "Canales deportivos en vivo",
                subtitle = "${enabledChannels.size} canales solo de deportes · Fuente IPTV-ORG",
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
                        contentDescription = "Solo canales deportivos",
                        tint = NeonGreen,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "Mostrando únicamente canales deportivos desde iptv-org (sports.m3u). Los demás canales se eliminan al sincronizar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateWhite,
                    )
                }
            }
        }

        // Action Buttons: Sync Sports / Import URL / Pick File / Add Manual
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSyncSportsChannels,
                    enabled = !state.isImportingM3u,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = ObsidianBlack,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_sports_m3u_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Recargar lista solo deportes (IPTV-ORG)", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showM3uDialog = true },
                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_m3u_url_button"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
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
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Archivo", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite, maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = { showManualDialog = true },
                    border = BorderStroke(1.dp, PitchBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_manual_channel_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Agregar canal deportivo manualmente", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite)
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
                EmptyStateView(
                    title = "Sin canales cargados",
                    message = "Importa tu lista M3U/M3U8 autorizada desde una URL o archivo local, o agrega un canal HLS para abrirlo en el reproductor nativo.",
                    showArtwork = true,
                )
            }
        } else {
            items(visibleChannels, key = { it.id }) { channel ->
                ChannelRowCard(
                    channel = channel,
                    isFavorite = state.favoriteKeys.contains("channel_${channel.id}"),
                    onPlay = { onPlayChannel(channel) },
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
private fun ChannelRowCard(
    channel: SportChannel,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val flag = VexoraLeagues.all.firstOrNull { it.countryCode == channel.countryCode }?.flagEmoji ?: "\uD83D\uDCFA"
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .testTag("channel_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (channel.isVerified) NeonGreen.copy(alpha = 0.45f) else PitchBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                Text(
                    text = "${channel.groupTitle} · ${channel.sourceLabel}",
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    color = MutedAsh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                    .background(NeonGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Reproducir ${channel.name}",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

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
            Text("Importar lista M3U autorizada", style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce la URL HTTPS/HTTP de tu lista M3U/M3U8 con permisos de reproducción.",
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
                Text("Importar", fontWeight = FontWeight.Bold)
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
