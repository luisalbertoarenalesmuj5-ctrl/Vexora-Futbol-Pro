package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnnouncementItem
import com.example.data.model.MatchItem
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.data.model.VexoraSection
import com.example.data.util.DateTimeHelper
import com.example.ui.VexoraUiState
import com.example.ui.components.CountryFlagPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HeroFeaturedCard
import com.example.ui.components.LiveChannelMiniCard
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MatchCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated
import com.example.ui.theme.SlateWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberSoft

@Composable
fun HomeScreen(
    state: VexoraUiState,
    onRefresh: () -> Unit,
    onNavigate: (VexoraSection) -> Unit,
    onSelectCountry: (String?) -> Unit,
    onMatchDetail: (MatchItem) -> Unit,
    onPlayChannel: (SportChannel) -> Unit,
    onToggleFavorite: (MatchItem) -> Unit,
    onToggleReminder: (MatchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tz = state.settings.timezoneId
    val filteredMatches = state.searchFilteredMatches
    val liveCount = state.liveMatches.size
    val todayList = filteredMatches.take(8)
    val upcomingList = state.upcomingMatches.take(5)
    val spotlightChannels = state.channels.filter { it.isEnabled }.take(8)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Ultra Pro Live Sync Ticker
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PitchSurfaceElevated)
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.syncStatus.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = NeonGreen,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        LivePulseDot(
                            color = if (state.syncStatus.hasError) WarningAmber else NeonGreen,
                            size = 7.dp,
                        )
                    }
                    Text(
                        text = buildString {
                            append(state.syncStatus.sourceMessage)
                            state.syncStatus.lastUpdatedMs?.let {
                                append(" · ")
                                append(DateTimeHelper.formatMatchTime(it, tz))
                            }
                        },
                        fontFamily = MonoFontFamily,
                        fontSize = 10.sp,
                        color = SlateWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Actualizar partidos",
                    tint = NeonGreen,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        val topAnnouncement = state.announcements.firstOrNull()
        if (topAnnouncement != null) {
            item { AnnouncementBanner(topAnnouncement) }
        }

        // Hero Featured Match
        val featured = state.featuredMatch
        if (featured != null) {
            item {
                HeroFeaturedCard(
                    match = featured,
                    timezoneId = tz,
                    isFavorite = state.favoriteKeys.contains("match_${featured.id}"),
                    isReminded = state.reminderIds.contains(featured.id),
                    onToggleFavorite = { onToggleFavorite(featured) },
                    onToggleReminder = { onToggleReminder(featured) },
                    onWatchChannels = { onNavigate(VexoraSection.CHANNELS) },
                    onOpenDetail = { onMatchDetail(featured) },
                )
            }
        }

        // Quick Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickStatCard(
                    label = "EN VIVO",
                    value = liveCount.toString(),
                    accent = if (liveCount > 0) LiveRed else NeonGreen,
                    icon = Icons.Outlined.LiveTv,
                    onClick = { onNavigate(VexoraSection.LIVE) },
                    modifier = Modifier.weight(1f),
                )
                QuickStatCard(
                    label = "HOY",
                    value = state.todayMatches.size.toString(),
                    accent = NeonGreen,
                    icon = Icons.Outlined.CalendarMonth,
                    onClick = { onNavigate(VexoraSection.TODAY) },
                    modifier = Modifier.weight(1f),
                )
                QuickStatCard(
                    label = "PRÓXIMOS",
                    value = state.upcomingMatches.size.toString(),
                    accent = BroadcastWhite,
                    icon = Icons.Outlined.Schedule,
                    onClick = { onNavigate(VexoraSection.UPCOMING) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Live Sports Channels Carousel (one-tap ExoPlayer zap!)
        if (spotlightChannels.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Tigo Sports y FOX Central",
                        subtitle = "Señal Ultra Pro anti-cortes",
                        actionLabel = "Ver todos",
                        onActionClick = { onNavigate(VexoraSection.CHANNELS) },
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(spotlightChannels, key = { "home_ch_${it.id}" }) { ch ->
                            LiveChannelMiniCard(
                                channel = ch,
                                onClick = { onPlayChannel(ch) },
                            )
                        }
                    }
                }
            }
        }

        // Countries & Competitions Flags Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Países y ligas",
                    actionLabel = "Ver todas",
                    onActionClick = { onNavigate(VexoraSection.LEAGUES) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        CountryFlagPill(
                            flagEmoji = "\u26BD",
                            label = "Todas",
                            selected = state.selectedCountryFilter == null,
                            onClick = { onSelectCountry(null) },
                        )
                    }
                    items(VexoraLeagues.all, key = { it.code }) { league ->
                        CountryFlagPill(
                            flagEmoji = league.flagEmoji,
                            label = league.shortName,
                            selected = state.selectedCountryFilter == league.code,
                            onClick = { onSelectCountry(league.code) },
                        )
                    }
                }
            }
        }

        // Agenda del día
        item {
            SectionHeader(
                title = "Agenda futbolística",
                subtitle = "Horarios en ${DateTimeHelper.resolveTimeZone(tz).id}",
                actionLabel = "Agenda",
                onActionClick = { onNavigate(VexoraSection.AGENDA) },
            )
        }

        if (todayList.isEmpty()) {
            item {
                if (state.syncStatus.isRefreshing) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(color = NeonGreen)
                            Text(
                                text = "Cargando partidos de 14 competiciones...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedAsh,
                            )
                        }
                    }
                } else {
                    EmptyStateView(
                        title = "Sin partidos para este filtro",
                        message = "No hay encuentros disponibles en esta selección. Cambia la competición o actualiza la agenda.",
                        actionLabel = "Actualizar",
                        onAction = onRefresh,
                    )
                }
            }
        } else {
            items(todayList, key = { it.id }) { match ->
                MatchCard(
                    match = match,
                    timezoneId = tz,
                    isFavorite = state.favoriteKeys.contains("match_${match.id}"),
                    isReminded = state.reminderIds.contains(match.id),
                    onToggleFavorite = { onToggleFavorite(match) },
                    onToggleReminder = { onToggleReminder(match) },
                    onClick = { onMatchDetail(match) },
                )
            }
        }

        if (upcomingList.isNotEmpty() && state.selectedCountryFilter == null) {
            item {
                SectionHeader(
                    title = "Próximos partidos",
                    actionLabel = "Ver más",
                    onActionClick = { onNavigate(VexoraSection.UPCOMING) },
                )
            }
            items(upcomingList, key = { "up_${it.id}" }) { match ->
                MatchCard(
                    match = match,
                    timezoneId = tz,
                    isFavorite = state.favoriteKeys.contains("match_${match.id}"),
                    isReminded = state.reminderIds.contains(match.id),
                    onToggleFavorite = { onToggleFavorite(match) },
                    onToggleReminder = { onToggleReminder(match) },
                    onClick = { onMatchDetail(match) },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickStatCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(82.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(1.dp, PitchBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedAsh,
                    maxLines = 1,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = value,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = accent,
            )
        }
    }
}

@Composable
private fun AnnouncementBanner(announcement: AnnouncementItem) {
    val isAlert = announcement.priority == "ALERT"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isAlert) WarningAmberSoft else NeonGreenSoft,
        border = BorderStroke(
            1.dp,
            if (isAlert) WarningAmber.copy(alpha = 0.6f) else NeonGreen.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Campaign,
                contentDescription = "Aviso",
                tint = if (isAlert) WarningAmber else NeonGreen,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = BroadcastWhite,
                )
                Text(
                    text = announcement.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateWhite,
                )
            }
        }
    }
}
