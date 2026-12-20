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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.VexoraLeagues
import com.example.ui.VexoraUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LiveStatusPill
import com.example.ui.components.MatchCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated

@Composable
fun LeaguesScreen(
    state: VexoraUiState,
    onOpenLeague: (LeagueInfo) -> Unit,
    onToggleLeagueFavorite: (LeagueInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val national = VexoraLeagues.all.filter { !it.isInternational }
    val international = VexoraLeagues.all.filter { it.isInternational }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Ligas nacionales",
                subtitle = "Argentina · México · Ecuador · Chile · España · Uruguay · Bolivia · Perú",
            )
        }
        items(national, key = { it.code }) { league ->
            LeagueRowCard(
                league = league,
                matchCount = state.matches.count { it.leagueCode == league.code },
                liveCount = state.matches.count { it.leagueCode == league.code && it.status == MatchStatus.LIVE },
                isFavorite = state.favoriteKeys.contains("league_${league.code}"),
                onClick = { onOpenLeague(league) },
                onToggleFavorite = { onToggleLeagueFavorite(league) },
            )
        }

        item { Spacer(Modifier.height(6.dp)) }
        item {
            SectionHeader(
                title = "Competiciones internacionales",
                subtitle = "Champions League · Europa League · Libertadores · Top Ligas",
            )
        }
        items(international, key = { it.code }) { league ->
            LeagueRowCard(
                league = league,
                matchCount = state.matches.count { it.leagueCode == league.code },
                liveCount = state.matches.count { it.leagueCode == league.code && it.status == MatchStatus.LIVE },
                isFavorite = state.favoriteKeys.contains("league_${league.code}"),
                onClick = { onOpenLeague(league) },
                onToggleFavorite = { onToggleLeagueFavorite(league) },
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LeagueRowCard(
    league: LeagueInfo,
    matchCount: Int,
    liveCount: Int,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (liveCount > 0) NeonGreen.copy(alpha = 0.45f) else PitchBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = league.flagEmoji, fontSize = 28.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = league.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = BroadcastWhite,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = league.countryName.uppercase(),
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MutedAsh,
                    )
                    if (matchCount > 0) {
                        Text(
                            text = "• $matchCount partidos",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonGreen,
                        )
                    }
                }
            }
            if (liveCount > 0) {
                LiveStatusPill(label = "$liveCount VIVO", isLive = true)
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Quitar liga favorita" else "Añadir liga favorita",
                    tint = if (isFavorite) NeonGreen else MutedAsh,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Abrir liga",
                tint = MutedAsh,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(20.dp),
            )
        }
    }
}

@Composable
fun LeagueDetailScreen(
    league: LeagueInfo,
    state: VexoraUiState,
    onBack: () -> Unit,
    onToggleLeagueFavorite: (LeagueInfo) -> Unit,
    onToggleMatchFavorite: (MatchItem) -> Unit,
    onToggleReminder: (MatchItem) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFav = state.favoriteKeys.contains("league_${league.code}")
    val list = state.leagueDetailMatches.ifEmpty {
        state.matches.filter { it.leagueCode == league.code }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver a ligas",
                            tint = BroadcastWhite,
                        )
                    }
                    Text(text = league.flagEmoji, fontSize = 30.sp, modifier = Modifier.padding(end = 10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(league.name, style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
                        Text(league.countryName, style = MaterialTheme.typography.bodySmall, color = NeonGreen)
                    }
                    IconButton(onClick = { onToggleLeagueFavorite(league) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFav) "Quitar de favoritos" else "Añadir a favoritos",
                            tint = if (isFav) NeonGreen else MutedAsh,
                        )
                    }
                }
            }
        }

        if (state.isLoadingLeagueDetail && list.isEmpty()) {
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
        } else if (list.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Sin partidos hoy en ${league.shortName}",
                    message = "Actualmente no hay encuentros publicados para esta competición en la jornada.",
                    actionLabel = "Reintentar",
                    onAction = onRefresh,
                )
            }
        } else {
            items(list, key = { it.id }) { match ->
                MatchCard(
                    match = match,
                    timezoneId = state.settings.timezoneId,
                    isFavorite = state.favoriteKeys.contains("match_${match.id}"),
                    isReminded = state.reminderIds.contains(match.id),
                    onToggleFavorite = { onToggleMatchFavorite(match) },
                    onToggleReminder = { onToggleReminder(match) },
                    onClick = {},
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
