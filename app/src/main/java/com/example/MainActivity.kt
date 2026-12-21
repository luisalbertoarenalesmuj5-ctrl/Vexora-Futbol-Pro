package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MatchItem
import com.example.data.model.VexoraLeagues
import com.example.data.model.VexoraSection
import com.example.ui.VexoraUiState
import com.example.ui.VexoraViewModel
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MatchDetailSheet
import com.example.ui.components.VexoraLogoBadge
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeagueDetailScreen
import com.example.ui.screens.LeaguesScreen
import com.example.ui.screens.MatchListScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.vexoraTextFieldColors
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
import com.example.ui.theme.SlateWhite
import com.example.ui.theme.VexoraTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            VexoraTheme {
                VexoraAppRoot()
            }
        }
    }
}

private data class NavEntry(
    val section: VexoraSection,
    val label: String,
    val icon: ImageVector,
)

private val drawerEntries = listOf(
    NavEntry(VexoraSection.HOME, "Inicio", Icons.Filled.Home),
    NavEntry(VexoraSection.LIVE, "Fútbol en vivo", Icons.Filled.LiveTv),
    NavEntry(VexoraSection.AGENDA, "Agenda deportiva", Icons.Filled.CalendarMonth),
    NavEntry(VexoraSection.LEAGUES, "Ligas", Icons.Filled.EmojiEvents),
    NavEntry(VexoraSection.TODAY, "Partidos de hoy", Icons.Filled.Today),
    NavEntry(VexoraSection.UPCOMING, "Próximos partidos", Icons.Filled.Schedule),
    NavEntry(VexoraSection.CHANNELS, "Canales deportivos", Icons.Outlined.Tv),
    NavEntry(VexoraSection.FAVORITES, "Favoritos", Icons.Filled.Star),
    NavEntry(VexoraSection.SETTINGS, "Configuración", Icons.Filled.Settings),
    NavEntry(VexoraSection.ADMIN, "Panel Admin seguro", Icons.Filled.AdminPanelSettings),
    NavEntry(VexoraSection.ABOUT, "Acerca de VEXORA", Icons.Filled.Info),
)

private val bottomNavEntries = listOf(
    NavEntry(VexoraSection.HOME, "Inicio", Icons.Filled.Home),
    NavEntry(VexoraSection.LIVE, "En vivo", Icons.Filled.LiveTv),
    NavEntry(VexoraSection.AGENDA, "Agenda", Icons.Filled.CalendarMonth),
    NavEntry(VexoraSection.LEAGUES, "Ligas", Icons.Filled.EmojiEvents),
    NavEntry(VexoraSection.CHANNELS, "Canales", Icons.Outlined.Tv),
)

@Composable
fun VexoraAppRoot(vm: VexoraViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedMatchForDetail by remember { mutableStateOf<MatchItem?>(null) }

    LaunchedEffect(Unit) {
        vm.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back handling for drawer & secondary destinations
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && state.currentSection != VexoraSection.HOME) {
        vm.navigateBack()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = state.currentSection != VexoraSection.PLAYER,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = CarbonSurface,
                drawerContentColor = BroadcastWhite,
                modifier = Modifier.width(300.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    VexoraLogoBadge(
                        size = 44.dp,
                        showWordmark = true,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                    HorizontalDivider(
                        color = PitchBorder,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    drawerEntries.forEach { entry ->
                        val selected = state.currentSection == entry.section ||
                            (entry.section == VexoraSection.LEAGUES && state.currentSection == VexoraSection.LEAGUE_DETAIL)
                        NavigationDrawerItem(
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                vm.navigateTo(entry.section)
                            },
                            icon = {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = entry.label,
                                    tint = if (selected) ObsidianBlack else NeonGreen,
                                )
                            },
                            label = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(entry.label, style = MaterialTheme.typography.titleSmall)
                                    if (entry.section == VexoraSection.LIVE && state.liveMatches.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            LivePulseDot(color = if (selected) ObsidianBlack else LiveRed, size = 6.dp)
                                            Text(
                                                text = state.liveMatches.size.toString(),
                                                fontFamily = MonoFontFamily,
                                                color = if (selected) ObsidianBlack else LiveRed,
                                            )
                                        }
                                    }
                                }
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = NeonGreen,
                                selectedTextColor = ObsidianBlack,
                                unselectedContainerColor = Color.Transparent,
                                unselectedTextColor = BroadcastWhite,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("drawer_item_${entry.section.routeId}"),
                        )
                    }
                }
            }
        },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack),
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val isPlayer = state.currentSection == VexoraSection.PLAYER

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen && !isPlayer) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        contentColor = BroadcastWhite,
                        modifier = Modifier
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .border(width = 1.dp, color = PitchBorder),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        bottomNavEntries.forEach { entry ->
                            val selected = state.currentSection == entry.section
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(entry.section) },
                                icon = {
                                    Icon(entry.icon, contentDescription = entry.label)
                                },
                                label = { Text(entry.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = NeonGreen,
                                    indicatorColor = NeonGreen,
                                    unselectedIconColor = MutedAsh,
                                    unselectedTextColor = MutedAsh,
                                ),
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = ObsidianBlack,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = PitchSurfaceElevated,
                                contentColor = BroadcastWhite,
                                actionColor = NeonGreen,
                                shape = RoundedCornerShape(14.dp),
                            )
                        }
                    },
                    topBar = {
                        if (!isPlayer) {
                            VexoraTopBar(
                                state = state,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleSearch = { vm.setSearchActive(!state.isSearchActive) },
                                onSearchQueryChange = vm::updateSearchQuery,
                                onRefresh = { vm.refreshAllMatches(isManual = true) },
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen && !isPlayer) {
                            NavigationBar(
                                containerColor = CarbonSurface,
                                contentColor = BroadcastWhite,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                bottomNavEntries.forEach { entry ->
                                    val selected = state.currentSection == entry.section ||
                                        (entry.section == VexoraSection.LEAGUES && state.currentSection == VexoraSection.LEAGUE_DETAIL)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { vm.navigateTo(entry.section) },
                                        icon = {
                                            Icon(entry.icon, contentDescription = entry.label)
                                        },
                                        label = {
                                            Text(
                                                text = entry.label,
                                                maxLines = 1,
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ObsidianBlack,
                                            selectedTextColor = NeonGreen,
                                            indicatorColor = NeonGreen,
                                            unselectedIconColor = MutedAsh,
                                            unselectedTextColor = MutedAsh,
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${entry.section.routeId}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        AnimatedContent(
                            targetState = state.currentSection,
                            transitionSpec = {
                                (fadeIn() + slideInHorizontally { it / 18 }) togetherWith
                                    (fadeOut() + slideOutHorizontally { -it / 18 })
                            },
                            label = "vexora_section_transition",
                        ) { section ->
                            when (section) {
                                VexoraSection.HOME -> HomeScreen(
                                    state = state,
                                    onRefresh = { vm.refreshAllMatches(true) },
                                    onNavigate = vm::navigateTo,
                                    onSelectCountry = vm::selectCountryFilter,
                                    onMatchDetail = { selectedMatchForDetail = it },
                                    onPlayChannel = vm::openPlayer,
                                    onToggleFavorite = vm::toggleMatchFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                )
                                VexoraSection.LIVE -> MatchListScreen(
                                    title = "Fútbol en vivo",
                                    subtitle = "${state.liveMatches.size} partidos en curso ahora",
                                    matches = state.liveMatches,
                                    state = state,
                                    emptyTitle = "No hay partidos en vivo",
                                    emptyMessage = "En este momento no hay encuentros en juego. Revisa Agenda deportiva o Próximos partidos.",
                                    onRefresh = { vm.refreshAllMatches(true) },
                                    onOpenLeague = vm::openLeagueDetail,
                                    onToggleFavorite = vm::toggleMatchFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                )
                                VexoraSection.AGENDA -> AgendaScreen(
                                    state = state,
                                    onSelectDate = vm::selectAgendaDate,
                                    onRefresh = { vm.refreshAllMatches(true) },
                                    onOpenLeague = vm::openLeagueDetail,
                                    onToggleFavorite = vm::toggleMatchFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                )
                                VexoraSection.LEAGUES -> LeaguesScreen(
                                    state = state,
                                    onOpenLeague = vm::openLeagueDetail,
                                    onToggleLeagueFavorite = vm::toggleLeagueFavorite,
                                )
                                VexoraSection.LEAGUE_DETAIL -> {
                                    val league = state.selectedLeague
                                    if (league != null) {
                                        LeagueDetailScreen(
                                            league = league,
                                            state = state,
                                            onBack = vm::navigateBack,
                                            onToggleLeagueFavorite = vm::toggleLeagueFavorite,
                                            onToggleMatchFavorite = vm::toggleMatchFavorite,
                                            onToggleReminder = vm::toggleReminder,
                                            onRefresh = { vm.openLeagueDetail(league) },
                                        )
                                    }
                                }
                                VexoraSection.TODAY -> MatchListScreen(
                                    title = "Partidos de hoy",
                                    subtitle = "${state.todayMatches.size} encuentros programados hoy",
                                    matches = state.todayMatches,
                                    state = state,
                                    emptyTitle = "Sin partidos hoy",
                                    emptyMessage = "Actualiza para verificar la programación de hoy en todas las ligas.",
                                    onRefresh = { vm.refreshAllMatches(true) },
                                    onOpenLeague = vm::openLeagueDetail,
                                    onToggleFavorite = vm::toggleMatchFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                )
                                VexoraSection.UPCOMING -> MatchListScreen(
                                    title = "Próximos partidos",
                                    subtitle = "Horarios en tu zona horaria local",
                                    matches = state.upcomingMatches,
                                    state = state,
                                    emptyTitle = "Sin próximos encuentros",
                                    emptyMessage = "No hay partidos próximos cargados todavía. Prueba a actualizar o revisa otra fecha en Agenda.",
                                    onRefresh = { vm.refreshAllMatches(true) },
                                    onOpenLeague = vm::openLeagueDetail,
                                    onToggleFavorite = vm::toggleMatchFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                )
                                VexoraSection.CHANNELS -> ChannelsScreen(
                                    state = state,
                                    onPlayChannel = vm::openPlayer,
                                    onSyncSportsChannels = { vm.syncSportsChannels(true) },
                                    onSyncAllSports = vm::syncAllSportsChannels,
                                    onAnalyzeChannels = vm::analyzeChannels,
                                    onStopAnalyzeChannels = vm::stopChannelAnalysis,
                                    onAnalyzeSingleChannel = vm::analyzeSingleChannel,
                                    onAddManualChannel = { n, u, g, c -> vm.addManualChannel(n, u, g, c) },
                                    onImportM3uUrl = vm::importM3uFromUrl,
                                    onImportM3uUri = vm::importM3uFromUri,
                                    onToggleFavorite = vm::toggleChannelFavorite,
                                    onDeleteChannel = vm::deleteChannel,
                                )
                                VexoraSection.FAVORITES -> FavoritesScreen(
                                    state = state,
                                    onOpenLeague = vm::openLeagueDetail,
                                    onPlayChannel = vm::openPlayer,
                                    onToggleMatchFavorite = vm::toggleMatchFavorite,
                                    onToggleLeagueFavorite = vm::toggleLeagueFavorite,
                                    onToggleChannelFavorite = vm::toggleChannelFavorite,
                                    onToggleReminder = vm::toggleReminder,
                                    onRefresh = { vm.refreshAllMatches(true) },
                                )
                                VexoraSection.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onSetTimezone = vm::setTimezone,
                                    onSetAutoRefresh = vm::setAutoRefreshSeconds,
                                    onSetNotificationsEnabled = vm::setNotificationsEnabled,
                                    onSendTestNotification = vm::sendTestNotification,
                                    onClearCache = vm::clearCache,
                                    onOpenAdmin = { vm.navigateTo(VexoraSection.ADMIN) },
                                )
                                VexoraSection.ADMIN -> AdminScreen(
                                    state = state,
                                    onSetupPin = vm::setupAdminPin,
                                    onVerifyPin = vm::verifyAdminPin,
                                    onLock = vm::lockAdminPanel,
                                    onResetPin = vm::resetAdminPin,
                                    onAddAnnouncement = vm::addAnnouncement,
                                    onDeleteAnnouncement = vm::deleteAnnouncement,
                                    onPinFeaturedMatch = vm::pinFeaturedMatch,
                                    onToggleChannelEnabled = vm::toggleChannelEnabled,
                                    onToggleChannelVerified = vm::toggleChannelVerified,
                                    onDeleteChannel = vm::deleteChannel,
                                    onClearAuditLogs = vm::clearAuditLogs,
                                )
                                VexoraSection.ABOUT -> AboutScreen()
                                VexoraSection.PLAYER -> {
                                    val channel = state.activeChannel
                                    if (channel != null) {
                                        PlayerScreen(
                                            channel = channel,
                                            allChannels = state.channels,
                                            onSelectChannel = vm::openPlayer,
                                            onBack = vm::navigateBack,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val detailMatch = selectedMatchForDetail
    if (detailMatch != null) {
        MatchDetailSheet(
            match = detailMatch,
            timezoneId = state.settings.timezoneId,
            isFavorite = state.favoriteKeys.contains("match_${detailMatch.id}"),
            isReminded = state.reminderIds.contains(detailMatch.id),
            onDismiss = { selectedMatchForDetail = null },
            onToggleFavorite = { vm.toggleMatchFavorite(detailMatch) },
            onToggleReminder = { vm.toggleReminder(detailMatch) },
            onOpenLeague = {
                selectedMatchForDetail = null
                vm.openLeagueDetail(VexoraLeagues.byCode(detailMatch.leagueCode))
            },
            onWatchChannels = {
                selectedMatchForDetail = null
                vm.navigateTo(VexoraSection.CHANNELS)
            },
        )
    }
}

@Composable
private fun VexoraTopBar(
    state: VexoraUiState,
    onOpenDrawer: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CarbonSurface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("menu_drawer_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Abrir menú lateral",
                        tint = BroadcastWhite,
                    )
                }
                VexoraLogoBadge(size = 32.dp, showWordmark = true, compact = true)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("search_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (state.isSearchActive) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = "Buscar equipos o ligas",
                        tint = if (state.isSearchActive) NeonGreen else BroadcastWhite,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_top_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Actualizar marcadores",
                        tint = NeonGreen,
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.isSearchActive) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Buscar equipo, liga o país...", color = MutedAsh) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NeonGreen) },
                singleLine = true,
                colors = vexoraTextFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
                    .testTag("global_search_input"),
            )
        }
        HorizontalDivider(color = PitchBorder, thickness = 1.dp)
    }
}
