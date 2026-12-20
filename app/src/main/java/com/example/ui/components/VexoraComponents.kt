package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.SportChannel
import com.example.data.util.DateTimeHelper
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DisplayFontFamily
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

@Composable
fun VexoraLogoBadge(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    showWordmark: Boolean = true,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, NeonGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                .background(ObsidianBlack),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vexora_icon_fg),
                contentDescription = "Logo VEXORA FUTBOL PRO",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (showWordmark) {
            Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "VEXORA",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 21.sp else 25.sp,
                        letterSpacing = 1.4.sp,
                        color = BroadcastWhite,
                    )
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(NeonGreen, Color(0xFF00D66C)),
                                ),
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "PRO",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = ObsidianBlack,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
                if (!compact) {
                    Text(
                        text = "ULTRA BROADCAST",
                        fontFamily = MonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.8.sp,
                        color = NeonGreen,
                    )
                }
            }
        }
    }
}

@Composable
fun LivePulseDot(
    modifier: Modifier = Modifier,
    color: Color = LiveRed,
    size: Dp = 8.dp,
) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
fun LiveStatusPill(
    label: String,
    isLive: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (isLive) LiveRedSoft else PitchSurfaceHigh
    val borderColor = if (isLive) LiveRed.copy(alpha = 0.75f) else PitchBorder
    val fg = if (isLive) LiveRed else SlateWhite

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (isLive) LivePulseDot(color = LiveRed, size = 6.dp)
        Text(
            text = label,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun TeamCrest(
    name: String,
    logoUrl: String?,
    size: Dp = 36.dp,
    glow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "FC" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (glow) Brush.radialGradient(listOf(NeonGreenSoft, PitchSurfaceHigh))
                else Brush.radialGradient(listOf(PitchSurfaceHigh, CarbonSurface)),
            )
            .border(
                width = if (glow) 1.5.dp else 1.dp,
                color = if (glow) NeonGreen.copy(alpha = 0.6f) else PitchBorder,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!logoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = logoUrl,
                contentDescription = "Escudo de $name",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                contentScale = ContentScale.Fit,
                error = {
                    Text(
                        text = initials,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.36f).sp,
                        color = NeonGreen,
                    )
                },
            )
        } else {
            Text(
                text = initials,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
                color = NeonGreen,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.verticalGradient(listOf(NeonGreen, Color(0xFF00B85A))),
                        ),
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BroadcastWhite,
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedAsh,
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 12.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonGreen,
                )
            }
        }
    }
}

@Composable
fun HeroFeaturedCard(
    match: MatchItem,
    timezoneId: String,
    isFavorite: Boolean,
    isReminded: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleReminder: () -> Unit,
    onWatchChannels: () -> Unit,
    onOpenDetail: () -> Unit = onWatchChannels,
    modifier: Modifier = Modifier,
) {
    val isLive = match.status == MatchStatus.LIVE
    val homeNum = match.homeScore?.toIntOrNull()
    val awayNum = match.awayScore?.toIntOrNull()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("hero_featured_card"),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLive) NeonGreen.copy(alpha = 0.8f) else PitchBorder,
        ),
        color = CarbonSurface,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_stadium),
                contentDescription = "Estadio destacado",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.52f,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.45f),
                                ObsidianBlack.copy(alpha = 0.84f),
                                ObsidianBlack.copy(alpha = 0.97f),
                            ),
                        ),
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    NeonGreen.copy(alpha = if (isLive) 0.18f else 0.10f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.35f),
                                radius = size.width * 0.55f,
                            ),
                        )
                    },
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = match.flagEmoji, fontSize = 15.sp)
                        Text(
                            text = match.leagueName.uppercase(),
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = NeonGreen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LiveStatusPill(
                        label = when (match.status) {
                            MatchStatus.LIVE -> match.displayClock.ifBlank { "EN VIVO" }
                            MatchStatus.FINISHED -> "FINAL"
                            MatchStatus.POSTPONED -> "POST."
                            MatchStatus.UPCOMING -> DateTimeHelper.formatMatchDateShort(match.startTimeEpochMs, timezoneId).uppercase()
                        },
                        isLive = isLive,
                    )
                }

                // Cinematic Scoreboard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TeamCrest(name = match.homeTeam, logoUrl = match.homeLogo, size = 56.dp, glow = isLive)
                        Text(
                            text = match.homeShort,
                            style = MaterialTheme.typography.titleMedium,
                            color = BroadcastWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        if (match.status == MatchStatus.UPCOMING) {
                            Text(
                                text = DateTimeHelper.formatMatchTime(match.startTimeEpochMs, timezoneId),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp,
                                color = NeonGreen,
                            )
                            Text(
                                text = "HORA LOCAL",
                                fontFamily = MonoFontFamily,
                                fontSize = 9.sp,
                                color = SlateWhite,
                                letterSpacing = 1.2.sp,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = match.homeScore ?: "-",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 52.sp,
                                    color = if (homeNum != null && awayNum != null && homeNum < awayNum) SlateWhite else BroadcastWhite,
                                )
                                Text(
                                    text = ":",
                                    fontFamily = DisplayFontFamily,
                                    fontSize = 36.sp,
                                    color = NeonGreen,
                                )
                                Text(
                                    text = match.awayScore ?: "-",
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 52.sp,
                                    color = if (homeNum != null && awayNum != null && awayNum < homeNum) SlateWhite else BroadcastWhite,
                                )
                            }
                            Text(
                                text = match.statusDetail,
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = if (isLive) NeonGreen else SlateWhite,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TeamCrest(name = match.awayTeam, logoUrl = match.awayLogo, size = 56.dp, glow = isLive)
                        Text(
                            text = match.awayShort,
                            style = MaterialTheme.typography.titleMedium,
                            color = BroadcastWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Venue + broadcast micro line
                if (!match.venue.isNullOrBlank() || match.broadcasts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = buildString {
                                if (!match.venue.isNullOrBlank()) append(match.venue)
                                if (!match.venue.isNullOrBlank() && match.broadcasts.isNotEmpty()) append("  •  ")
                                if (match.broadcasts.isNotEmpty()) append(match.broadcasts.joinToString(" · "))
                            },
                            fontFamily = MonoFontFamily,
                            fontSize = 10.sp,
                            color = MutedAsh,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onWatchChannels,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonGreen,
                                contentColor = ObsidianBlack,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_watch_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Ver canales en vivo",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(text = "EN VIVO", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = onOpenDetail,
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(text = "DETALLE", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite)
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onToggleReminder,
                            modifier = Modifier.testTag("hero_remind_button"),
                        ) {
                            Icon(
                                imageVector = if (isReminded) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                                contentDescription = if (isReminded) "Quitar recordatorio" else "Activar recordatorio",
                                tint = if (isReminded) NeonGreen else SlateWhite,
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("hero_favorite_button"),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                                tint = if (isFavorite) NeonGreen else SlateWhite,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchCard(
    match: MatchItem,
    timezoneId: String,
    isFavorite: Boolean,
    isReminded: Boolean,
    onToggleFavorite: () -> Unit,
    onToggleReminder: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = match.status == MatchStatus.LIVE
    val homeNum = match.homeScore?.toIntOrNull()
    val awayNum = match.awayScore?.toIntOrNull()
    val homeWinning = homeNum != null && awayNum != null && homeNum > awayNum
    val awayWinning = homeNum != null && awayNum != null && awayNum > homeNum

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("match_card_${match.id}"),
        shape = RoundedCornerShape(18.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLive) NeonGreen.copy(alpha = 0.55f) else PitchBorder,
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Left neon rail for live matches
            if (isLive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(listOf(LiveRed, NeonGreen)),
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isLive) 16.dp else 14.dp,
                        end = 14.dp,
                        top = 12.dp,
                        bottom = 8.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header: Flag + League + Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = match.flagEmoji, fontSize = 14.sp)
                        Text(
                            text = match.leagueName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = SlateWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    LiveStatusPill(
                        label = when (match.status) {
                            MatchStatus.LIVE -> match.displayClock.ifBlank { "EN VIVO" }
                            MatchStatus.FINISHED -> "FT"
                            MatchStatus.POSTPONED -> "POST."
                            MatchStatus.UPCOMING -> DateTimeHelper.formatMatchDateShort(match.startTimeEpochMs, timezoneId)
                        },
                        isLive = isLive,
                    )
                }

                // Teams + Score / Kickoff
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TeamCrest(name = match.homeTeam, logoUrl = match.homeLogo, size = 30.dp)
                            Text(
                                text = match.homeTeam,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (awayWinning) FontWeight.Normal else FontWeight.SemiBold,
                                color = if (awayWinning) SlateWhite else BroadcastWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TeamCrest(name = match.awayTeam, logoUrl = match.awayLogo, size = 30.dp)
                            Text(
                                text = match.awayTeam,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (homeWinning) FontWeight.Normal else FontWeight.SemiBold,
                                color = if (homeWinning) SlateWhite else BroadcastWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    if (match.status == MatchStatus.UPCOMING) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonGreenSoft)
                                .border(1.dp, NeonGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = DateTimeHelper.formatMatchTime(match.startTimeEpochMs, timezoneId),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = NeonGreen,
                                )
                                Text(
                                    text = "LOCAL",
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    color = SlateWhite,
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Text(
                                text = match.homeScore ?: "0",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                color = when {
                                    isLive && homeWinning -> NeonGreen
                                    awayWinning -> MutedAsh
                                    else -> BroadcastWhite
                                },
                            )
                            Text(
                                text = match.awayScore ?: "0",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                color = when {
                                    isLive && awayWinning -> NeonGreen
                                    homeWinning -> MutedAsh
                                    else -> BroadcastWhite
                                },
                            )
                        }
                    }
                }

                HorizontalDivider(color = PitchBorder.copy(alpha = 0.6f), thickness = 0.5.dp)

                // Footer meta + actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (match.broadcasts.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PitchSurfaceHigh)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = match.broadcasts.first(),
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NeonGreen,
                                    maxLines = 1,
                                )
                            }
                        }
                        Text(
                            text = match.venue ?: match.countryName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAsh,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (match.status == MatchStatus.UPCOMING) {
                            IconButton(onClick = onToggleReminder) {
                                Icon(
                                    imageVector = if (isReminded) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                                    contentDescription = if (isReminded) "Quitar recordatorio" else "Recordar partido",
                                    tint = if (isReminded) NeonGreen else MutedAsh,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavorite) "Quitar favorito" else "Añadir favorito",
                                tint = if (isFavorite) NeonGreen else MutedAsh,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveChannelMiniCard(
    channel: SportChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(1.dp, PitchBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PitchSurfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!channel.logoUrl.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(5.dp),
                            contentScale = ContentScale.Fit,
                            error = {
                                Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                            },
                        )
                    } else {
                        Icon(Icons.Filled.LiveTv, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                    }
                }
                LiveStatusPill(label = "HD", isLive = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = BroadcastWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = channel.groupTitle,
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = NeonGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailSheet(
    match: MatchItem,
    timezoneId: String,
    isFavorite: Boolean,
    isReminded: Boolean,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleReminder: () -> Unit,
    onOpenLeague: () -> Unit,
    onWatchChannels: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isLive = match.status == MatchStatus.LIVE

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = BroadcastWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(match.flagEmoji, fontSize = 18.sp)
                    Text(match.leagueName, style = MaterialTheme.typography.titleSmall, color = NeonGreen)
                }
                LiveStatusPill(
                    label = if (isLive) match.displayClock.ifBlank { "EN VIVO" } else match.statusDetail,
                    isLive = isLive,
                )
            }

            // Big scoreboard
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, if (isLive) NeonGreen.copy(alpha = 0.5f) else PitchBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeamCrest(name = match.homeTeam, logoUrl = match.homeLogo, size = 56.dp, glow = isLive)
                        Text(match.homeTeam, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, textAlign = TextAlign.Center, maxLines = 2)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                        if (match.status == MatchStatus.UPCOMING) {
                            Text(
                                text = DateTimeHelper.formatMatchTime(match.startTimeEpochMs, timezoneId),
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 38.sp,
                                color = NeonGreen,
                            )
                            Text(
                                text = DateTimeHelper.formatMatchDateShort(match.startTimeEpochMs, timezoneId),
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp,
                                color = SlateWhite,
                            )
                        } else {
                            Text(
                                text = "${match.homeScore ?: "0"} - ${match.awayScore ?: "0"}",
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 44.sp,
                                color = if (isLive) NeonGreen else BroadcastWhite,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeamCrest(name = match.awayTeam, logoUrl = match.awayLogo, size = 56.dp, glow = isLive)
                        Text(match.awayTeam, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }

            // Match details metadata grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailInfoRow(Icons.Outlined.Schedule, "Horario local", "${DateTimeHelper.formatMatchDateShort(match.startTimeEpochMs, timezoneId)} • ${DateTimeHelper.formatMatchTime(match.startTimeEpochMs, timezoneId)} (${DateTimeHelper.resolveTimeZone(timezoneId).id})")
                DetailInfoRow(Icons.Filled.Stadium, "Estadio", match.venue ?: "Por confirmar")
                DetailInfoRow(Icons.Filled.EmojiEvents, "Competición", "${match.leagueName} (${match.countryName})")
                if (match.broadcasts.isNotEmpty()) {
                    DetailInfoRow(Icons.Filled.LiveTv, "TV oficial", match.broadcasts.joinToString(" · "))
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onWatchChannels()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("VER CANALES", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenLeague()
                    },
                    border = BorderStroke(1.dp, PitchBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Text("LIGA", style = MaterialTheme.typography.labelLarge, color = BroadcastWhite)
                }
                IconButton(onClick = onToggleReminder) {
                    Icon(
                        imageVector = if (isReminded) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                        contentDescription = "Recordatorio",
                        tint = if (isReminded) NeonGreen else SlateWhite,
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorito",
                        tint = if (isFavorite) NeonGreen else SlateWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PitchSurfaceHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
        Column {
            Text(label.uppercase(), fontFamily = MonoFontFamily, fontSize = 9.sp, color = MutedAsh)
            Text(value, style = MaterialTheme.typography.bodySmall, color = BroadcastWhite)
        }
    }
}

@Composable
fun CountryFlagPill(
    flagEmoji: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) NeonGreen else PitchSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) NeonGreen else PitchBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text(text = flagEmoji, fontSize = 16.sp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ObsidianBlack else BroadcastWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    showArtwork: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showArtwork) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_matches),
                contentDescription = title,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(160.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = BroadcastWhite,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedAsh,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = ObsidianBlack,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = actionLabel,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
