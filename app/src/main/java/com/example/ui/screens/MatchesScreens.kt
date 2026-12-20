package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FavoriteType
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchItem
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.data.util.DateTimeHelper
import com.example.ui.VexoraUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MatchCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated
import com.example.ui.theme.SlateWhite

@Composable
fun MatchListScreen(
    title: String,
    subtitle: String,
    matches: List<MatchItem>,
    state: VexoraUiState,
    emptyTitle: String,
    emptyMessage: String,
    isLoading: Boolean = false,
    onRefresh: () -> Unit,
    onOpenLeague: (LeagueInfo) -> Unit,
    onToggleFavorite: (MatchItem) -> Unit,
    onToggleReminder: (MatchItem) -> Unit,
    headerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val tz = state.settings.timezoneId
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = title, subtitle = subtitle)
        }
        if (headerContent != null) {
            item { headerContent() }
        }
        if (isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            }
        } else if (matches.isEmpty()) {
            item {
                EmptyStateView(
                    title = emptyTitle,
                    message = emptyMessage,
                    actionLabel = "Actualizar",
                    onAction = onRefresh,
                )
            }
        } else {
            items(matches, key = { it.id }) { match ->
                MatchCard(
                    match = match,
                    timezoneId = tz,
                    isFavorite = state.favoriteKeys.contains("match_${match.id}"),
                    isReminded = state.reminderIds.contains(match.id),
                    onToggleFavorite = { onToggleFavorite(match) },
                    onToggleReminder = { onToggleReminder(match) },
                    onClick = { onOpenLeague(VexoraLeagues.byCode(match.leagueCode)) },
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun AgendaScreen(
    state: VexoraUiState,
    onSelectDate: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenLeague: (LeagueInfo) -> Unit,
    onToggleFavorite: (MatchItem) -> Unit,
    onToggleReminder: (MatchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tz = state.settings.timezoneId
    val days = remember(tz) { DateTimeHelper.buildAgendaDays(tz, daysBefore = 1, daysAfter = 6) }
    val selectedMatches = state.agendaMatches.ifEmpty { state.matches }

    MatchListScreen(
        title = "Agenda deportiva",
        subtitle = "Zona horaria: ${DateTimeHelper.resolveTimeZone(tz).id}",
        matches = selectedMatches,
        state = state,
        emptyTitle = "Sin partidos programados",
        emptyMessage = "No se encontraron partidos para la fecha seleccionada en nuestras competiciones.",
        isLoading = state.isLoadingAgenda,
        onRefresh = { onSelectDate(state.selectedAgendaDateYmd) },
        onOpenLeague = onOpenLeague,
        onToggleFavorite = onToggleFavorite,
        onToggleReminder = onToggleReminder,
        headerContent = {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days, key = { it.apiDateYmd }) { day ->
                    val selected = state.selectedAgendaDateYmd == day.apiDateYmd
                    Surface(
                        modifier = Modifier
                            .height(68.dp)
                            .clickable { onSelectDate(day.apiDateYmd) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) NeonGreen else PitchSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) NeonGreen else PitchBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = day.shortDayName,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ObsidianBlack else MutedAsh,
                            )
                            Text(
                                text = day.dayNumber,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                color = if (selected) ObsidianBlack else BroadcastWhite,
                            )
                        }
                    }
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
fun FavoritesScreen(
    state: VexoraUiState,
    onOpenLeague: (LeagueInfo) -> Unit,
    onPlayChannel: (SportChannel) -> Unit,
    onToggleMatchFavorite: (MatchItem) -> Unit,
    onToggleLeagueFavorite: (LeagueInfo) -> Unit,
    onToggleChannelFavorite: (SportChannel) -> Unit,
    onToggleReminder: (MatchItem) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Partidos", "Ligas", "Canales")

    val favMatchIds = state.favorites.filter { it.type == FavoriteType.MATCH }.map { it.extra }.toSet()
    val favLeagueCodes = state.favorites.filter { it.type == FavoriteType.LEAGUE }.map { it.extra }.toSet()
    val favChannelUrls = state.favorites.filter { it.type == FavoriteType.CHANNEL }.map { it.extra }.toSet()

    val favMatches = state.matches.filter { it.id in favMatchIds }
    val favLeagues = VexoraLeagues.all.filter { it.code in favLeagueCodes }
    val favChannels = state.channels.filter { it.streamUrl in favChannelUrls }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Favoritos",
                subtitle = "${state.favorites.size} elementos guardados en tu dispositivo",
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonGreen,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = PitchSurfaceElevated,
                            labelColor = SlateWhite,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTab == index,
                            borderColor = PitchBorder,
                            selectedBorderColor = NeonGreen,
                        ),
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (favMatches.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Sin partidos favoritos",
                            message = "Toca la estrella en cualquier encuentro para seguirlo aquí.",
                            actionLabel = "Actualizar",
                            onAction = onRefresh,
                        )
                    }
                } else {
                    items(favMatches, key = { it.id }) { match ->
                        MatchCard(
                            match = match,
                            timezoneId = state.settings.timezoneId,
                            isFavorite = true,
                            isReminded = state.reminderIds.contains(match.id),
                            onToggleFavorite = { onToggleMatchFavorite(match) },
                            onToggleReminder = { onToggleReminder(match) },
                            onClick = { onOpenLeague(VexoraLeagues.byCode(match.leagueCode)) },
                        )
                    }
                }
            }
            1 -> {
                if (favLeagues.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Sin ligas favoritas",
                            message = "Marca tus competiciones preferidas desde la sección Ligas.",
                            showArtwork = false,
                        )
                    }
                } else {
                    items(favLeagues, key = { it.code }) { league ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLeague(league) },
                            shape = RoundedCornerShape(16.dp),
                            color = PitchSurfaceElevated,
                            border = BorderStroke(1.dp, PitchBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(text = league.flagEmoji, fontSize = 26.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(league.name, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                    Text(league.countryName, style = MaterialTheme.typography.bodySmall, color = MutedAsh)
                                }
                                IconButton(onClick = { onToggleLeagueFavorite(league) }) {
                                    Icon(Icons.Filled.Star, contentDescription = "Quitar liga", tint = NeonGreen)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                if (favChannels.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Sin canales favoritos",
                            message = "Guarda canales autorizados desde Canales deportivos.",
                            showArtwork = false,
                        )
                    }
                } else {
                    items(favChannels, key = { it.id }) { channel ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayChannel(channel) },
                            shape = RoundedCornerShape(16.dp),
                            color = PitchSurfaceElevated,
                            border = BorderStroke(1.dp, PitchBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir", tint = NeonGreen, modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(channel.name, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(channel.groupTitle, style = MaterialTheme.typography.bodySmall, color = MutedAsh)
                                }
                                IconButton(onClick = { onToggleChannelFavorite(channel) }) {
                                    Icon(Icons.Filled.Star, contentDescription = "Quitar canal", tint = NeonGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
