package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PinVerifyResult
import com.example.data.model.AnnouncementItem
import com.example.data.model.AppSettings
import com.example.data.model.AuditLogItem
import com.example.data.model.ChannelHealthInfo
import com.example.data.model.ChannelHealthState
import com.example.data.model.DataSyncStatus
import com.example.data.model.FavoriteRecord
import com.example.data.model.FavoriteType
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.data.model.VexoraSection
import com.example.data.repository.VexoraRepository
import com.example.data.util.ChannelHealthChecker
import com.example.data.util.DateTimeHelper
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

data class VexoraUiState(
    val currentSection: VexoraSection = VexoraSection.HOME,
    val previousSection: VexoraSection = VexoraSection.HOME,
    val matches: List<MatchItem> = emptyList(),
    val agendaMatches: List<MatchItem> = emptyList(),
    val isLoadingAgenda: Boolean = false,
    val selectedAgendaDateYmd: String = DateTimeHelper.todayYmd("AUTO"),
    val selectedLeague: LeagueInfo? = null,
    val leagueDetailMatches: List<MatchItem> = emptyList(),
    val isLoadingLeagueDetail: Boolean = false,
    val selectedCountryFilter: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val favorites: List<FavoriteRecord> = emptyList(),
    val reminderIds: Set<String> = emptySet(),
    val channels: List<SportChannel> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val auditLogs: List<AuditLogItem> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val syncStatus: DataSyncStatus = DataSyncStatus(),
    val activeChannel: SportChannel? = null,
    val isAdminUnlocked: Boolean = false,
    val adminAuthMessage: String? = null,
    val adminAuthIsError: Boolean = false,
    val isImportingM3u: Boolean = false,
    val channelHealth: Map<Long, ChannelHealthInfo> = emptyMap(),
    val isAnalyzingChannels: Boolean = false,
    val analyzeCheckedCount: Int = 0,
    val analyzeTotalCount: Int = 0,
) {
    val favoriteKeys: Set<String> get() = favorites.map { it.idKey }.toSet()

    val liveMatches: List<MatchItem> get() = matches.filter { it.status == MatchStatus.LIVE }

    val todayMatches: List<MatchItem>
        get() {
            val todayKey = DateTimeHelper.todayYmd(settings.timezoneId)
            return matches.filter {
                it.status == MatchStatus.LIVE ||
                    DateTimeHelper.dateKeyYmd(it.startTimeEpochMs, settings.timezoneId) == todayKey
            }
        }

    val upcomingMatches: List<MatchItem>
        get() = matches
            .filter { it.status == MatchStatus.UPCOMING }
            .sortedBy { it.startTimeEpochMs }

    val featuredMatch: MatchItem?
        get() {
            val pinned = settings.featuredMatchId?.let { id -> matches.firstOrNull { it.id == id } }
            return pinned ?: liveMatches.firstOrNull() ?: upcomingMatches.firstOrNull() ?: matches.firstOrNull()
        }

    val searchFilteredMatches: List<MatchItem>
        get() {
            val q = searchQuery.trim().lowercase()
            val byCountry = if (selectedCountryFilter.isNullOrBlank()) matches
            else matches.filter { it.countryCode == selectedCountryFilter || it.leagueCode == selectedCountryFilter }
            if (q.isBlank()) return byCountry
            return byCountry.filter { m ->
                m.homeTeam.lowercase().contains(q) ||
                    m.awayTeam.lowercase().contains(q) ||
                    m.leagueName.lowercase().contains(q) ||
                    m.countryName.lowercase().contains(q)
            }
        }
}

class VexoraViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {
    private val repository = VexoraRepository(application.applicationContext)

    private val _currentSection = MutableStateFlow(VexoraSection.HOME)
    private val _previousSection = MutableStateFlow(VexoraSection.HOME)
    private val _selectedCountryFilter = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchActive = MutableStateFlow(false)
    private val _selectedAgendaDateYmd = MutableStateFlow(DateTimeHelper.todayYmd("AUTO"))
    private val _agendaMatches = MutableStateFlow<List<MatchItem>>(emptyList())
    private val _isLoadingAgenda = MutableStateFlow(false)
    private val _selectedLeague = MutableStateFlow<LeagueInfo?>(null)
    private val _leagueDetailMatches = MutableStateFlow<List<MatchItem>>(emptyList())
    private val _isLoadingLeagueDetail = MutableStateFlow(false)
    private val _syncStatus = MutableStateFlow(DataSyncStatus())
    private val _activeChannel = MutableStateFlow<SportChannel?>(null)
    private val _isAdminUnlocked = MutableStateFlow(false)
    private val _adminAuthMessage = MutableStateFlow<String?>(null)
    private val _adminAuthIsError = MutableStateFlow(false)
    private val _isImportingM3u = MutableStateFlow(false)
    private val _channelHealth = MutableStateFlow<Map<Long, ChannelHealthInfo>>(emptyMap())
    private val _isAnalyzingChannels = MutableStateFlow(false)
    private val _analyzeProgress = MutableStateFlow(0 to 0)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var autoRefreshJob: Job? = null
    private var adminTimeoutJob: Job? = null
    private var analyzeChannelsJob: Job? = null

    private data class NavState(
        val current: VexoraSection,
        val previous: VexoraSection,
        val countryFilter: String?,
        val searchQuery: String,
        val isSearchActive: Boolean,
        val activeChannel: SportChannel?,
    )

    private data class AgendaState(
        val dateYmd: String,
        val matches: List<MatchItem>,
        val isLoading: Boolean,
        val selectedLeague: LeagueInfo?,
        val leagueMatches: List<MatchItem>,
        val isLoadingLeague: Boolean,
    )

    private data class SecurityState(
        val unlocked: Boolean,
        val msg: String?,
        val isError: Boolean,
        val importingM3u: Boolean,
        val channelHealth: Map<Long, ChannelHealthInfo> = emptyMap(),
        val isAnalyzing: Boolean = false,
        val checkedCount: Int = 0,
        val totalCount: Int = 0,
    )

    private val navFlow = combine(
        _currentSection,
        _previousSection,
        _selectedCountryFilter,
        _searchQuery,
        _isSearchActive,
    ) { cur, prev, country, query, searchActive ->
        NavState(cur, prev, country, query, searchActive, null)
    }.combine(_activeChannel) { nav, ch -> nav.copy(activeChannel = ch) }

    private val agendaFlow = combine(
        _selectedAgendaDateYmd,
        _agendaMatches,
        _isLoadingAgenda,
        _selectedLeague,
        _leagueDetailMatches,
    ) { date, matches, loading, league, leagueMatches ->
        AgendaState(date, matches, loading, league, leagueMatches, false)
    }.combine(_isLoadingLeagueDetail) { st, loadingLeague ->
        st.copy(isLoadingLeague = loadingLeague)
    }

    private val healthFlow = combine(
        _channelHealth,
        _isAnalyzingChannels,
        _analyzeProgress,
    ) { map, running, prog ->
        Triple(map, running, prog)
    }

    private val securityFlow = combine(
        _isAdminUnlocked,
        _adminAuthMessage,
        _adminAuthIsError,
        _isImportingM3u,
    ) { unlocked, msg, isErr, importing ->
        SecurityState(unlocked, msg, isErr, importing)
    }.combine(healthFlow) { sec, health ->
        sec.copy(
            channelHealth = health.first,
            isAnalyzing = health.second,
            checkedCount = health.third.first,
            totalCount = health.third.second,
        )
    }

    private val dbFlow = combine(
        repository.cachedMatches,
        repository.favorites,
        repository.reminders,
        repository.channels,
        repository.announcements,
    ) { matches, favs, rems, chs, anns ->
        DbBundle(matches, favs, rems, chs, anns)
    }

    private data class DbBundle(
        val matches: List<MatchItem>,
        val favorites: List<FavoriteRecord>,
        val reminders: Set<String>,
        val channels: List<SportChannel>,
        val announcements: List<AnnouncementItem>,
    )

    val uiState: StateFlow<VexoraUiState> = combine(
        navFlow,
        agendaFlow,
        securityFlow,
        dbFlow,
        combine(repository.auditLogs, repository.settingsStore.settingsFlow, _syncStatus) { logs, settings, sync ->
            Triple(logs, settings, sync)
        },
    ) { nav, agenda, sec, db, meta ->
        VexoraUiState(
            currentSection = nav.current,
            previousSection = nav.previous,
            matches = db.matches,
            agendaMatches = agenda.matches,
            isLoadingAgenda = agenda.isLoading,
            selectedAgendaDateYmd = agenda.dateYmd,
            selectedLeague = agenda.selectedLeague,
            leagueDetailMatches = agenda.leagueMatches,
            isLoadingLeagueDetail = agenda.isLoadingLeague,
            selectedCountryFilter = nav.countryFilter,
            searchQuery = nav.searchQuery,
            isSearchActive = nav.isSearchActive,
            favorites = db.favorites,
            reminderIds = db.reminders,
            channels = db.channels,
            announcements = db.announcements,
            auditLogs = meta.first,
            settings = meta.second,
            syncStatus = meta.third,
            activeChannel = nav.activeChannel,
            isAdminUnlocked = sec.unlocked,
            adminAuthMessage = sec.msg,
            adminAuthIsError = sec.isError,
            isImportingM3u = sec.importingM3u,
            channelHealth = sec.channelHealth,
            isAnalyzingChannels = sec.isAnalyzing,
            analyzeCheckedCount = sec.checkedCount,
            analyzeTotalCount = sec.totalCount,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = VexoraUiState(),
    )

    init {
        NotificationHelper.ensureChannel(application.applicationContext)
        refreshAllMatches(isManual = false)
        syncSportsChannels(isManual = false)
        startAutoRefreshObserver()
    }

    fun syncSportsChannels(isManual: Boolean = true) {
        viewModelScope.launch {
            _isImportingM3u.value = true
            val url = com.example.data.local.SettingsStore.DEFAULT_SPORTS_M3U_URL
            val result = repository.importM3uFromUrl(
                rawUrl = url,
                replaceExisting = true,
                sportsOnly = true,
                tigoSportsOnly = true,
                sourceLabel = "Tigo Sports · Ultra Pro",
            )
            _isImportingM3u.value = false
            result.onSuccess { count ->
                if (isManual) emitMessage("$count señales Tigo Sports (GT / Central primero)")
            }.onFailure {
                if (isManual) emitMessage(it.message ?: "No se pudieron cargar las señales de Tigo Sports")
            }
        }
    }

    fun syncAllSportsChannels() {
        viewModelScope.launch {
            _isImportingM3u.value = true
            val url = com.example.data.local.SettingsStore.DEFAULT_SPORTS_M3U_URL
            val result = repository.importM3uFromUrl(
                rawUrl = url,
                replaceExisting = false,
                sportsOnly = true,
                tigoSportsOnly = false,
                sourceLabel = "IPTV-ORG Deportes",
            )
            _isImportingM3u.value = false
            result.onSuccess { count ->
                emitMessage("$count canales deportivos añadidos (Tigo Sports primero)")
            }.onFailure {
                emitMessage(it.message ?: "No se pudo cargar la lista de deportes")
            }
        }
    }

    private fun startAutoRefreshObserver() {
        viewModelScope.launch {
            repository.settingsStore.settingsFlow.collect { settings ->
                autoRefreshJob?.cancel()
                val interval = settings.autoRefreshSeconds
                if (interval > 0) {
                    autoRefreshJob = viewModelScope.launch {
                        while (isActive) {
                            delay(interval * 1000L)
                            refreshAllMatches(isManual = false)
                        }
                    }
                }
            }
        }
    }

    fun navigateTo(section: VexoraSection) {
        if (section != _currentSection.value) {
            if (_currentSection.value != VexoraSection.PLAYER) {
                _previousSection.value = _currentSection.value
            }
            _currentSection.value = section
            if (section == VexoraSection.AGENDA && _agendaMatches.value.isEmpty()) {
                selectAgendaDate(_selectedAgendaDateYmd.value)
            }
        }
    }

    fun navigateBack() {
        val current = _currentSection.value
        when {
            current == VexoraSection.PLAYER -> {
                _activeChannel.value = null
                _currentSection.value = _previousSection.value.takeIf { it != VexoraSection.PLAYER }
                    ?: VexoraSection.CHANNELS
            }
            current == VexoraSection.LEAGUE_DETAIL -> {
                _currentSection.value = VexoraSection.LEAGUES
            }
            current != VexoraSection.HOME -> {
                _currentSection.value = VexoraSection.HOME
            }
        }
    }

    fun openLeagueDetail(league: LeagueInfo) {
        _selectedLeague.value = league
        _previousSection.value = _currentSection.value
        _currentSection.value = VexoraSection.LEAGUE_DETAIL
        _isLoadingLeagueDetail.value = true
        viewModelScope.launch {
            val loaded = repository.fetchLeagueMatches(league)
            _leagueDetailMatches.value = loaded
            _isLoadingLeagueDetail.value = false
        }
    }

    fun selectCountryFilter(code: String?) {
        _selectedCountryFilter.value = if (_selectedCountryFilter.value == code) null else code
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun refreshAllMatches(isManual: Boolean = true) {
        if (_syncStatus.value.isRefreshing) return
        viewModelScope.launch {
            _syncStatus.value = _syncStatus.value.copy(
                isRefreshing = true,
                sourceMessage = "Actualizando marcadores en directo...",
            )
            val result = repository.fetchAllLeagues()
            val now = System.currentTimeMillis()
            val hasNetworkData = result.loadedLeagues > 0
            _syncStatus.value = DataSyncStatus(
                isRefreshing = false,
                lastUpdatedMs = if (hasNetworkData) now else _syncStatus.value.lastUpdatedMs,
                loadedLeaguesCount = result.loadedLeagues,
                totalLeaguesCount = result.totalLeagues,
                sourceMessage = when {
                    result.loadedLeagues == result.totalLeagues ->
                        "Fuente deportiva conectada (${result.matches.size} partidos)"
                    result.loadedLeagues > 0 ->
                        "${result.loadedLeagues}/${result.totalLeagues} ligas activas (${result.matches.size} partidos)"
                    else ->
                        "Sin conexión con el servidor deportivo. Mostrando caché local."
                },
                hasError = !hasNetworkData,
                isFromCache = !hasNetworkData,
            )
            if (isManual) {
                emitMessage(
                    if (hasNetworkData) "Marcadores actualizados (${result.matches.size} partidos)"
                    else "Sin conexión. Revisa tu red e intenta de nuevo.",
                )
            }
        }
    }

    fun selectAgendaDate(dateYmd: String) {
        _selectedAgendaDateYmd.value = dateYmd
        _isLoadingAgenda.value = true
        viewModelScope.launch {
            val result = repository.fetchAllLeagues(dateYmd = dateYmd)
            _agendaMatches.value = result.matches
            _isLoadingAgenda.value = false
        }
    }

    fun toggleMatchFavorite(match: MatchItem) {
        val key = "match_${match.id}"
        val exists = uiState.value.favoriteKeys.contains(key)
        viewModelScope.launch {
            repository.toggleFavorite(
                FavoriteRecord(
                    idKey = key,
                    type = FavoriteType.MATCH,
                    label = "${match.homeShort} vs ${match.awayShort}",
                    subtitle = match.leagueName,
                    flagEmoji = match.flagEmoji,
                    extra = match.id,
                ),
                currentlyFav = exists,
            )
            emitMessage(if (exists) "Partido eliminado de favoritos" else "Partido guardado en favoritos")
        }
    }

    fun toggleLeagueFavorite(league: LeagueInfo) {
        val key = "league_${league.code}"
        val exists = uiState.value.favoriteKeys.contains(key)
        viewModelScope.launch {
            repository.toggleFavorite(
                FavoriteRecord(
                    idKey = key,
                    type = FavoriteType.LEAGUE,
                    label = league.name,
                    subtitle = league.countryName,
                    flagEmoji = league.flagEmoji,
                    extra = league.code,
                ),
                currentlyFav = exists,
            )
            emitMessage(if (exists) "Liga quitada de favoritos" else "${league.shortName} añadida a favoritos")
        }
    }

    fun toggleChannelFavorite(channel: SportChannel) {
        val key = "channel_${channel.id}"
        val exists = uiState.value.favoriteKeys.contains(key)
        viewModelScope.launch {
            repository.toggleFavorite(
                FavoriteRecord(
                    idKey = key,
                    type = FavoriteType.CHANNEL,
                    label = channel.name,
                    subtitle = channel.groupTitle,
                    flagEmoji = VexoraLeagues.all.firstOrNull { it.countryCode == channel.countryCode }?.flagEmoji
                        ?: "\uD83D\uDCFA",
                    extra = channel.streamUrl,
                ),
                currentlyFav = exists,
            )
            emitMessage(if (exists) "Canal quitado de favoritos" else "Canal guardado en favoritos")
        }
    }

    fun toggleReminder(match: MatchItem) {
        val ctx = getApplication<Application>().applicationContext
        val alreadySet = uiState.value.reminderIds.contains(match.id)
        viewModelScope.launch {
            if (alreadySet) {
                NotificationHelper.cancelMatchReminder(ctx, match.id)
                repository.removeReminder(match.id)
                emitMessage("Recordatorio cancelado")
            } else {
                if (!uiState.value.settings.notificationsEnabled) {
                    emitMessage("Activa las notificaciones en Configuración primero")
                    return@launch
                }
                NotificationHelper.scheduleMatchReminder(
                    context = ctx,
                    matchId = match.id,
                    title = "${match.homeTeam} vs ${match.awayTeam}",
                    leagueName = match.leagueName,
                    kickoffEpochMs = match.startTimeEpochMs,
                )
                repository.saveReminder(match)
                emitMessage("Recordatorio activado para ${match.homeShort} vs ${match.awayShort}")
            }
        }
    }

    fun sendTestNotification() {
        val ctx = getApplication<Application>().applicationContext
        if (!NotificationHelper.hasNotificationPermission(ctx)) {
            emitMessage("Concede el permiso de notificaciones del sistema")
            return
        }
        NotificationHelper.showImmediateNotification(
            context = ctx,
            title = "VEXORA FUTBOL PRO",
            body = "Alertas de partidos activadas correctamente.",
        )
        emitMessage("Notificación de prueba enviada")
    }

    fun openPlayer(channel: SportChannel) {
        _activeChannel.value = channel
        if (_currentSection.value != VexoraSection.PLAYER) {
            _previousSection.value = _currentSection.value
        }
        _currentSection.value = VexoraSection.PLAYER
    }

    fun addManualChannel(name: String, url: String, group: String, countryCode: String, verified: Boolean = false) {
        viewModelScope.launch {
            val result = repository.addChannel(
                SportChannel(
                    name = name,
                    streamUrl = url,
                    groupTitle = group.ifBlank { "Deportes" },
                    countryCode = countryCode.ifBlank { "INT" },
                    isVerified = verified,
                    sourceLabel = if (verified) "Admin" else "Manual",
                ),
            )
            result.onSuccess {
                if (_isAdminUnlocked.value) {
                    repository.logAdminAction("CHANNEL_ADD", "Canal añadido: $name")
                }
                emitMessage("Canal autorizado agregado")
            }.onFailure {
                emitMessage(it.message ?: "No se pudo agregar el canal")
            }
        }
    }

    fun importM3uFromUrl(url: String) {
        viewModelScope.launch {
            _isImportingM3u.value = true
            val result = repository.importM3uFromUrl(
                rawUrl = url,
                replaceExisting = false,
                sportsOnly = true,
                tigoSportsOnly = false,
                sourceLabel = "URL M3U Deportes",
            )
            _isImportingM3u.value = false
            result.onSuccess { count ->
                emitMessage("$count canales deportivos añadidos (sin borrar los otros)")
            }.onFailure {
                emitMessage(it.message ?: "Error al importar la lista M3U")
            }
        }
    }

    fun importM3uFromUri(uri: Uri) {
        viewModelScope.launch {
            _isImportingM3u.value = true
            val textResult = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("No se pudo leer el archivo seleccionado.")
                }
            }
            textResult.onSuccess { content ->
                val result = repository.importM3uFromContent(
                    content = content,
                    sourceLabel = "Archivo M3U Deportes",
                    replaceExisting = false,
                    sportsOnly = true,
                    tigoSportsOnly = false,
                )
                result.onSuccess { count ->
                    emitMessage("$count canales deportivos añadidos (solo deportes)")
                }.onFailure {
                    emitMessage(it.message ?: "Archivo M3U inválido")
                }
            }.onFailure {
                emitMessage(it.message ?: "Error leyendo el archivo")
            }
            _isImportingM3u.value = false
        }
    }

    fun toggleChannelEnabled(channel: SportChannel) {
        viewModelScope.launch {
            repository.toggleChannelEnabled(channel.id, !channel.isEnabled)
        }
    }

    fun toggleChannelVerified(channel: SportChannel) {
        viewModelScope.launch {
            repository.toggleChannelVerified(channel.id, !channel.isVerified)
        }
    }

    fun deleteChannel(channel: SportChannel) {
        viewModelScope.launch {
            repository.deleteChannel(channel.id)
            _channelHealth.update { it - channel.id }
            emitMessage("Canal eliminado")
        }
    }

    fun analyzeChannels(targetChannels: List<SportChannel>) {
        if (targetChannels.isEmpty()) {
            emitMessage("No hay canales visibles para analizar")
            return
        }
        analyzeChannelsJob?.cancel()
        val total = targetChannels.size
        _isAnalyzingChannels.value = true
        _analyzeProgress.value = 0 to total

        // Reset checked state for target channels to UNKNOWN before batch probes
        _channelHealth.update { current ->
            val updated = current.toMutableMap()
            targetChannels.forEach { ch ->
                updated[ch.id] = ChannelHealthInfo(state = ChannelHealthState.UNKNOWN)
            }
            updated
        }

        analyzeChannelsJob = viewModelScope.launch {
            val semaphore = Semaphore(8)
            val checkedCounter = AtomicInteger(0)
            val onlineCounter = AtomicInteger(0)
            val offlineCounter = AtomicInteger(0)

            try {
                coroutineScope {
                    targetChannels.map { channel ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                _channelHealth.update { it + (channel.id to ChannelHealthInfo(state = ChannelHealthState.CHECKING)) }
                                val result = ChannelHealthChecker.checkStream(channel.streamUrl)
                                _channelHealth.update { it + (channel.id to result) }
                                if (result.state == ChannelHealthState.ONLINE) onlineCounter.incrementAndGet()
                                else offlineCounter.incrementAndGet()
                                val done = checkedCounter.incrementAndGet()
                                _analyzeProgress.value = done to total
                            }
                        }
                    }.awaitAll()
                }
                emitMessage("Análisis listo: ${onlineCounter.get()} en vivo · ${offlineCounter.get()} caídos")
            } finally {
                _isAnalyzingChannels.value = false
            }
        }
    }

    fun stopChannelAnalysis() {
        analyzeChannelsJob?.cancel()
        analyzeChannelsJob = null
        _isAnalyzingChannels.value = false
        _channelHealth.update { current ->
            current.mapValues { (_, info) ->
                if (info.state == ChannelHealthState.CHECKING) ChannelHealthInfo(state = ChannelHealthState.UNKNOWN)
                else info
            }
        }
        emitMessage("Análisis detenido")
    }

    fun analyzeSingleChannel(channel: SportChannel) {
        viewModelScope.launch {
            _channelHealth.update { it + (channel.id to ChannelHealthInfo(state = ChannelHealthState.CHECKING)) }
            val result = ChannelHealthChecker.checkStream(channel.streamUrl)
            _channelHealth.update { it + (channel.id to result) }
            val label = if (result.state == ChannelHealthState.ONLINE) {
                "EN VIVO (${result.latencyMs ?: 0} ms)"
            } else {
                "CAÍDO" + (result.httpCode?.let { " (HTTP $it)" } ?: "")
            }
            emitMessage("${channel.name}: $label")
        }
    }

    fun addAnnouncement(title: String, body: String, priority: String) {
        viewModelScope.launch {
            repository.addAnnouncement(title, body, priority)
            emitMessage("Aviso publicado en Inicio")
        }
    }

    fun deleteAnnouncement(id: Long) {
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
            emitMessage("Aviso eliminado")
        }
    }

    fun pinFeaturedMatch(matchId: String?) {
        viewModelScope.launch {
            repository.settingsStore.setFeaturedMatchId(matchId)
            repository.logAdminAction("FEATURED_MATCH", matchId ?: "automático")
            emitMessage(if (matchId == null) "Destacado en modo automático" else "Partido destacado en Inicio")
        }
    }

    fun setTimezone(tzId: String) {
        viewModelScope.launch {
            repository.settingsStore.setTimezone(tzId)
            emitMessage("Zona horaria actualizada")
        }
    }

    fun setAutoRefreshSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.settingsStore.setAutoRefreshSeconds(seconds)
            emitMessage(
                if (seconds == 0) "Actualización automática desactivada"
                else "Actualización automática cada ${seconds}s",
            )
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.settingsStore.setNotificationsEnabled(enabled)
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearMatchCache()
            refreshAllMatches(isManual = true)
        }
    }

    // --- Admin Security ---
    fun setupAdminPin(pin: String, confirmPin: String) {
        val clean = pin.trim()
        if (clean.length < 4 || clean.length > 8 || !clean.all { it.isDigit() }) {
            _adminAuthMessage.value = "El PIN debe tener entre 4 y 8 dígitos numéricos."
            _adminAuthIsError.value = true
            return
        }
        if (clean != confirmPin.trim()) {
            _adminAuthMessage.value = "Los PIN no coinciden."
            _adminAuthIsError.value = true
            return
        }
        viewModelScope.launch {
            repository.settingsStore.setupAdminPin(clean)
            repository.logAdminAction("ADMIN_PIN_CREATED", "PIN seguro configurado con SHA-256 + sal")
            unlockAdminSession()
        }
    }

    fun verifyAdminPin(pin: String) {
        viewModelScope.launch {
            when (val res = repository.settingsStore.verifyAdminPin(pin.trim())) {
                PinVerifyResult.Success -> {
                    repository.logAdminAction("ADMIN_LOGIN", "Sesión administrativa autorizada")
                    unlockAdminSession()
                }
                PinVerifyResult.NotConfigured -> {
                    _adminAuthMessage.value = "Configura primero un PIN seguro."
                    _adminAuthIsError.value = true
                }
                is PinVerifyResult.Invalid -> {
                    _adminAuthMessage.value = "PIN incorrecto. Intentos restantes: ${res.remainingAttempts}"
                    _adminAuthIsError.value = true
                }
                is PinVerifyResult.LockedOut -> {
                    _adminAuthMessage.value = "Acceso bloqueado temporalmente (${res.secondsRemaining}s)."
                    _adminAuthIsError.value = true
                }
            }
        }
    }

    fun lockAdminPanel() {
        adminTimeoutJob?.cancel()
        _isAdminUnlocked.value = false
        _adminAuthMessage.value = null
        _adminAuthIsError.value = false
    }

    fun resetAdminPin() {
        viewModelScope.launch {
            repository.settingsStore.clearAdminPin()
            repository.logAdminAction("ADMIN_PIN_RESET", "PIN administrativo restablecido")
            lockAdminPanel()
            emitMessage("PIN restablecido. Configura uno nuevo en Panel Admin.")
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            repository.clearAuditLogs()
            emitMessage("Registro de auditoría limpiado")
        }
    }

    private fun unlockAdminSession() {
        _isAdminUnlocked.value = true
        _adminAuthMessage.value = null
        _adminAuthIsError.value = false
        adminTimeoutJob?.cancel()
        adminTimeoutJob = viewModelScope.launch {
            delay(10 * 60 * 1000L) // Auto-lock after 10 min inactivity
            _isAdminUnlocked.value = false
            emitMessage("Sesión de administrador bloqueada por seguridad")
        }
    }

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
