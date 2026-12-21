package com.example.data.repository

import android.content.Context
import com.example.data.local.AnnouncementEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.CachedMatchEntity
import com.example.data.local.ChannelEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SettingsStore
import com.example.data.local.VexoraDatabase
import com.example.data.model.AnnouncementItem
import com.example.data.model.AuditLogItem
import com.example.data.model.FavoriteRecord
import com.example.data.model.FavoriteType
import com.example.data.model.LeagueInfo
import com.example.data.model.MatchItem
import com.example.data.model.MatchStatus
import com.example.data.model.SportChannel
import com.example.data.model.VexoraLeagues
import com.example.data.remote.EspnApiService
import com.example.data.util.DateTimeHelper
import com.example.data.util.M3uParser
import com.example.data.util.SecurityHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

data class FetchResult(
    val matches: List<MatchItem>,
    val loadedLeagues: Int,
    val totalLeagues: Int,
    val failedLeagues: Int,
)

class VexoraRepository(private val context: Context) {
    private val db = VexoraDatabase.getInstance(context)
    val settingsStore = SettingsStore(context)

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val api: EspnApiService = Retrofit.Builder()
        .baseUrl("https://site.api.espn.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(EspnApiService::class.java)

    val cachedMatches: Flow<List<MatchItem>> = db.cachedMatchDao().observeAll().map { rows ->
        rows.map { it.toDomain() }
    }

    val favorites: Flow<List<FavoriteRecord>> = db.favoriteDao().observeAll().map { rows ->
        rows.map {
            FavoriteRecord(
                idKey = it.idKey,
                type = FavoriteType.entries.firstOrNull { t -> t.key == it.type } ?: FavoriteType.MATCH,
                label = it.label,
                subtitle = it.subtitle,
                flagEmoji = it.flagEmoji,
                extra = it.extra,
                createdAtMs = it.createdAtMs,
            )
        }
    }

    val channels: Flow<List<SportChannel>> = db.channelDao().observeAll().map { rows ->
        rows.map {
            SportChannel(
                id = it.id,
                name = it.name,
                streamUrl = it.streamUrl,
                groupTitle = it.groupTitle,
                logoUrl = it.logoUrl,
                countryCode = it.countryCode,
                isVerified = it.isVerified,
                isEnabled = it.isEnabled,
                sourceLabel = it.sourceLabel,
                addedAtMs = it.addedAtMs,
            )
        }
    }

    val reminders: Flow<Set<String>> = db.reminderDao().observeAll().map { rows ->
        rows.map { it.matchId }.toSet()
    }

    val announcements: Flow<List<AnnouncementItem>> = db.announcementDao().observeAll().map { rows ->
        rows.map {
            AnnouncementItem(
                id = it.id,
                title = it.title,
                body = it.body,
                priority = it.priority,
                createdAtMs = it.createdAtMs,
            )
        }
    }

    val auditLogs: Flow<List<AuditLogItem>> = db.auditLogDao().observeRecent().map { rows ->
        rows.map {
            AuditLogItem(
                id = it.id,
                action = it.action,
                detail = it.detail,
                timestampMs = it.timestampMs,
            )
        }
    }

    suspend fun fetchAllLeagues(dateYmd: String? = null): FetchResult = withContext(Dispatchers.IO) {
        val leagues = VexoraLeagues.all
        val outcomes = coroutineScope {
            leagues.map { league ->
                async { fetchSingleLeagueInternal(league, dateYmd) }
            }.awaitAll()
        }

        val allMatches = outcomes.flatMap { it.matches }
            .distinctBy { it.id }
            .sortedWith(
                compareBy<MatchItem> {
                    when (it.status) {
                        MatchStatus.LIVE -> 0
                        MatchStatus.UPCOMING -> 1
                        MatchStatus.FINISHED -> 2
                        MatchStatus.POSTPONED -> 3
                    }
                }.thenBy { it.startTimeEpochMs },
            )

        val loadedCount = outcomes.count { it.success }
        val failedCount = outcomes.size - loadedCount

        if (allMatches.isNotEmpty()) {
            val entities = allMatches.map { match ->
                val dateKey = dateYmd ?: DateTimeHelper.dateKeyYmd(match.startTimeEpochMs, "UTC")
                match.toEntity(dateKey)
            }
            db.cachedMatchDao().upsertAll(entities)
        }

        FetchResult(
            matches = allMatches,
            loadedLeagues = loadedCount,
            totalLeagues = leagues.size,
            failedLeagues = failedCount,
        )
    }

    suspend fun fetchLeagueMatches(league: LeagueInfo, dateYmd: String? = null): List<MatchItem> =
        withContext(Dispatchers.IO) {
            val result = fetchSingleLeagueInternal(league, dateYmd)
            if (result.matches.isNotEmpty()) {
                val dateKey = dateYmd ?: DateTimeHelper.todayYmd("UTC")
                db.cachedMatchDao().upsertAll(result.matches.map { it.toEntity(dateKey) })
            }
            result.matches
        }

    private suspend fun fetchSingleLeagueInternal(league: LeagueInfo, dateYmd: String?): SingleLeagueFetch {
        return try {
            val response = api.getScoreboard(league.code, dateYmd)
            val parsed = response.events.orEmpty().mapNotNull { event ->
                val comp = event.competitions?.firstOrNull() ?: return@mapNotNull null
                val competitors = comp.competitors.orEmpty()
                val home = competitors.firstOrNull { it.homeAway == "home" } ?: competitors.getOrNull(0)
                val away = competitors.firstOrNull { it.homeAway == "away" } ?: competitors.getOrNull(1)
                if (home == null || away == null) return@mapNotNull null

                val statusObj = comp.status ?: event.status
                val stateStr = statusObj?.type?.state?.lowercase().orEmpty()
                val completed = statusObj?.type?.completed == true
                val detail = statusObj?.type?.shortDetail ?: statusObj?.type?.description ?: ""
                val status = when {
                    stateStr == "in" -> MatchStatus.LIVE
                    completed || stateStr == "post" -> {
                        if ("postp" in detail.lowercase() || "canc" in detail.lowercase()) {
                            MatchStatus.POSTPONED
                        } else {
                            MatchStatus.FINISHED
                        }
                    }
                    else -> MatchStatus.UPCOMING
                }

                val isoDate = comp.date ?: event.date.orEmpty()
                val epochMs = DateTimeHelper.parseIsoToEpochMs(isoDate)
                val broadcastNames = comp.broadcasts.orEmpty()
                    .flatMap { it.names.orEmpty() }
                    .distinct()
                    .take(4)

                MatchItem(
                    id = event.id ?: "${league.code}_${home.team?.id}_${away.team?.id}",
                    leagueCode = league.code,
                    leagueName = league.name,
                    countryCode = league.countryCode,
                    countryName = league.countryName,
                    flagEmoji = league.flagEmoji,
                    homeTeam = home.team?.displayName ?: "Local",
                    homeShort = home.team?.shortDisplayName ?: home.team?.abbreviation ?: "LOC",
                    homeLogo = home.team?.logo,
                    homeScore = if (status == MatchStatus.UPCOMING) null else home.score,
                    awayTeam = away.team?.displayName ?: "Visitante",
                    awayShort = away.team?.shortDisplayName ?: away.team?.abbreviation ?: "VIS",
                    awayLogo = away.team?.logo,
                    awayScore = if (status == MatchStatus.UPCOMING) null else away.score,
                    status = status,
                    statusDetail = detail.ifBlank {
                        when (status) {
                            MatchStatus.LIVE -> "EN VIVO"
                            MatchStatus.FINISHED -> "Finalizado"
                            MatchStatus.POSTPONED -> "Postergado"
                            MatchStatus.UPCOMING -> "Programado"
                        }
                    },
                    displayClock = statusObj?.displayClock.orEmpty(),
                    startTimeIso = isoDate,
                    startTimeEpochMs = epochMs,
                    venue = comp.venue?.fullName,
                    broadcasts = broadcastNames,
                )
            }
            SingleLeagueFetch(matches = parsed, success = true)
        } catch (_: Exception) {
            SingleLeagueFetch(matches = emptyList(), success = false)
        }
    }

    suspend fun toggleFavorite(record: FavoriteRecord, currentlyFav: Boolean) {
        if (currentlyFav) {
            db.favoriteDao().deleteByKey(record.idKey)
        } else {
            db.favoriteDao().upsert(
                FavoriteEntity(
                    idKey = record.idKey,
                    type = record.type.key,
                    label = record.label,
                    subtitle = record.subtitle,
                    flagEmoji = record.flagEmoji,
                    extra = record.extra,
                ),
            )
        }
    }

    suspend fun saveReminder(match: MatchItem) {
        db.reminderDao().upsert(
            ReminderEntity(
                matchId = match.id,
                title = "${match.homeShort} vs ${match.awayShort}",
                leagueName = match.leagueName,
                kickoffEpochMs = match.startTimeEpochMs,
            ),
        )
    }

    suspend fun removeReminder(matchId: String) {
        db.reminderDao().deleteByMatchId(matchId)
    }

    suspend fun addChannel(channel: SportChannel): Result<Long> = runCatching {
        require(SecurityHelper.isValidStreamUrl(channel.streamUrl)) {
            "URL de transmisión inválida. Usa una dirección http o https autorizada."
        }
        val cleanName = SecurityHelper.sanitizeText(channel.name, 80)
        require(cleanName.isNotBlank()) { "El nombre del canal es obligatorio." }
        db.channelDao().insert(
            ChannelEntity(
                name = cleanName,
                streamUrl = channel.streamUrl.trim(),
                groupTitle = SecurityHelper.sanitizeText(channel.groupTitle, 40).ifBlank { "Deportes" },
                logoUrl = channel.logoUrl?.takeIf { SecurityHelper.isValidStreamUrl(it) },
                countryCode = channel.countryCode.ifBlank { "INT" },
                isVerified = channel.isVerified,
                isEnabled = channel.isEnabled,
                sourceLabel = SecurityHelper.sanitizeText(channel.sourceLabel, 50).ifBlank { "Manual" },
            ),
        )
    }

    data class TigoSyncSummary(val totalCount: Int, val guatemalaCount: Int, val foxCentralCount: Int)

    /**
     * Queries public iptv-org directories (Guatemala + Sports + Latin America)
     * so any available TigoSports.gt / Tigo Sports / FOX Central feed is found and ranked GT-first.
     */
    suspend fun syncTigoSportsFromPublicDirectories(): Result<TigoSyncSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val sources = listOf(
                com.example.data.local.SettingsStore.DEFAULT_GT_M3U_URL to "Tigo Sports GT · Ultra Pro",
                com.example.data.local.SettingsStore.DEFAULT_MX_M3U_URL to "FOX Central · Ultra Pro",
                com.example.data.local.SettingsStore.DEFAULT_SPORTS_M3U_URL to "Tigo Sports · Ultra Pro",
                com.example.data.local.SettingsStore.DEFAULT_LATAM_M3U_URL to "FOX Central · Ultra Pro",
            )
            val collected = mutableListOf<SportChannel>()
            sources.forEach { (url, defaultLabel) ->
                runCatching {
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "VexoraFutbolPro/2.0 (Android)")
                        .build()
                    okHttpClient.newCall(request).execute().use { response ->
                        if (response.isSuccessful) {
                            val text = response.body?.string().orEmpty()
                            if (text.isNotEmpty() && text.length <= MAX_M3U_BYTES) {
                                val parsed = M3uParser.parse(
                                    content = text,
                                    sourceLabel = defaultLabel,
                                    sportsOnly = true,
                                    tigoSportsOnly = true,
                                )
                                collected += parsed
                            }
                        }
                    }
                }
            }

            val priorityCountries = setOf("GT", "SV", "HN", "CR", "PA", "NI")
            val merged = collected
                .distinctBy { it.streamUrl }
                .map { ch ->
                    when {
                        ch.groupTitle == "FOX Central" -> ch
                        ch.countryCode == "GT" || ch.name.contains("guatemala", ignoreCase = true) ->
                            ch.copy(sourceLabel = "Tigo Sports GT · Ultra Pro")
                        else -> ch
                    }
                }
                .sortedWith(
                    compareByDescending<SportChannel> { it.countryCode == "GT" || it.name.contains("guatemala", ignoreCase = true) }
                        .thenByDescending { it.groupTitle == "Tigo Sports" || it.groupTitle == "FOX Central" }
                        .thenByDescending { it.countryCode in priorityCountries }
                        .thenByDescending { it.streamUrl.startsWith("https://", ignoreCase = true) }
                        .thenByDescending { it.name.contains("HD", ignoreCase = true) || it.name.contains("1080", ignoreCase = true) }
                        .thenBy { it.name.lowercase() },
                )

            require(merged.isNotEmpty()) {
                "No se encontraron señales públicas de Tigo Sports ni FOX Central en iptv-org en este momento."
            }

            db.channelDao().deleteAll()
            db.channelDao().insertAll(merged.map { it.toEntity() })
            val gtCount = merged.count { it.countryCode == "GT" || it.name.contains("guatemala", ignoreCase = true) }
            val foxCount = merged.count { it.groupTitle == "FOX Central" }
            logAdminAction(
                "SYNC_TIGO_FOX",
                "${merged.size} señales (${gtCount} GT, ${foxCount} FOX Central)",
            )
            TigoSyncSummary(totalCount = merged.size, guatemalaCount = gtCount, foxCentralCount = foxCount)
        }
    }

    suspend fun importM3uFromUrl(
        rawUrl: String,
        replaceExisting: Boolean = false,
        sportsOnly: Boolean = true,
        tigoSportsOnly: Boolean = false,
        sourceLabel: String = "Deportes M3U",
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = rawUrl.trim()
            require(SecurityHelper.isValidStreamUrl(trimmed)) {
                "Introduce una URL M3U válida (https:// o http://)."
            }
            val request = Request.Builder()
                .url(trimmed)
                .header("User-Agent", "VexoraFutbolPro/2.0 (Android)")
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                require(response.isSuccessful) { "No se pudo descargar la lista (HTTP ${response.code})." }
                val body = response.body ?: error("Respuesta vacía del servidor.")
                val contentLength = body.contentLength()
                require(contentLength <= MAX_M3U_BYTES) { "La lista M3U supera el límite seguro de 5 MB." }
                val text = body.string()
                require(text.length <= MAX_M3U_BYTES) { "La lista M3U supera el límite seguro de 5 MB." }
                val isOfficialSports = trimmed.contains("iptv-org.github.io/iptv/categories/sports", ignoreCase = true)
                val label = when {
                    tigoSportsOnly -> "Tigo Sports · Ultra Pro"
                    isOfficialSports -> "IPTV-ORG Deportes"
                    else -> sourceLabel
                }
                val parsed = M3uParser.parse(
                    content = text,
                    sourceLabel = label,
                    sportsOnly = if (isOfficialSports && !tigoSportsOnly) false else sportsOnly,
                    tigoSportsOnly = tigoSportsOnly,
                )
                require(parsed.isNotEmpty()) {
                    if (tigoSportsOnly) "No se encontraron señales de Tigo Sports en la lista."
                    else "No se encontraron canales deportivos válidos en la lista M3U."
                }
                if (replaceExisting) {
                    db.channelDao().deleteAll()
                }
                db.channelDao().insertAll(parsed.map { it.toEntity() })
                if (!isOfficialSports) {
                    settingsStore.setLastM3uUrl(trimmed)
                }
                logAdminAction(
                    if (tigoSportsOnly) "IMPORT_TIGO_SPORTS" else "IMPORT_M3U_SPORTS",
                    "${parsed.size} canales cargados ($label)",
                )
                parsed.size
            }
        }
    }

    suspend fun importM3uFromContent(
        content: String,
        sourceLabel: String = "Tigo Sports · Archivo",
        replaceExisting: Boolean = true,
        sportsOnly: Boolean = true,
        tigoSportsOnly: Boolean = false,
    ): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(content.length <= MAX_M3U_BYTES) { "El archivo supera el límite seguro de 5 MB." }
                val parsed = M3uParser.parse(
                    content = content,
                    sourceLabel = sourceLabel,
                    sportsOnly = sportsOnly,
                    tigoSportsOnly = tigoSportsOnly,
                )
                require(parsed.isNotEmpty()) { "No se encontraron canales deportivos válidos (#EXTINF + URL http/https)." }
                if (replaceExisting) {
                    db.channelDao().deleteAll()
                }
                db.channelDao().insertAll(parsed.map { it.toEntity() })
                logAdminAction("IMPORT_M3U_FILE", "${parsed.size} canales cargados ($sourceLabel)")
                parsed.size
            }
        }

    suspend fun toggleChannelEnabled(id: Long, enabled: Boolean) {
        db.channelDao().setEnabled(id, enabled)
        logAdminAction("CHANNEL_TOGGLE", "Canal #$id -> ${if (enabled) "activo" else "deshabilitado"}")
    }

    suspend fun toggleChannelVerified(id: Long, verified: Boolean) {
        db.channelDao().setVerified(id, verified)
        logAdminAction("CHANNEL_VERIFY", "Canal #$id -> ${if (verified) "verificado" else "sin verificar"}")
    }

    suspend fun deleteChannel(id: Long) {
        db.channelDao().deleteById(id)
        logAdminAction("CHANNEL_DELETE", "Canal #$id eliminado")
    }

    suspend fun addAnnouncement(title: String, body: String, priority: String) {
        val cleanTitle = SecurityHelper.sanitizeText(title, 80)
        val cleanBody = SecurityHelper.sanitizeText(body, 220)
        if (cleanTitle.isBlank() || cleanBody.isBlank()) return
        db.announcementDao().insert(
            AnnouncementEntity(title = cleanTitle, body = cleanBody, priority = priority),
        )
        logAdminAction("ANNOUNCEMENT_ADD", cleanTitle)
    }

    suspend fun deleteAnnouncement(id: Long) {
        db.announcementDao().deleteById(id)
        logAdminAction("ANNOUNCEMENT_DELETE", "Aviso #$id eliminado")
    }

    suspend fun logAdminAction(action: String, detail: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                action = SecurityHelper.sanitizeText(action, 40),
                detail = SecurityHelper.sanitizeText(detail, 180),
            ),
        )
    }

    suspend fun clearAuditLogs() {
        db.auditLogDao().clearAll()
    }

    suspend fun clearMatchCache() {
        db.cachedMatchDao().clearAll()
    }

    private fun MatchItem.toEntity(dateKey: String) = CachedMatchEntity(
        id = id,
        leagueCode = leagueCode,
        leagueName = leagueName,
        countryCode = countryCode,
        countryName = countryName,
        flagEmoji = flagEmoji,
        homeTeam = homeTeam,
        homeShort = homeShort,
        homeLogo = homeLogo,
        homeScore = homeScore,
        awayTeam = awayTeam,
        awayShort = awayShort,
        awayLogo = awayLogo,
        awayScore = awayScore,
        status = status.name,
        statusDetail = statusDetail,
        displayClock = displayClock,
        startTimeIso = startTimeIso,
        startTimeEpochMs = startTimeEpochMs,
        venue = venue,
        broadcastsJoined = broadcasts.joinToString("|"),
        dateKey = dateKey,
    )

    private fun CachedMatchEntity.toDomain() = MatchItem(
        id = id,
        leagueCode = leagueCode,
        leagueName = leagueName,
        countryCode = countryCode,
        countryName = countryName,
        flagEmoji = flagEmoji,
        homeTeam = homeTeam,
        homeShort = homeShort,
        homeLogo = homeLogo,
        homeScore = homeScore,
        awayTeam = awayTeam,
        awayShort = awayShort,
        awayLogo = awayLogo,
        awayScore = awayScore,
        status = MatchStatus.entries.firstOrNull { it.name == status } ?: MatchStatus.UPCOMING,
        statusDetail = statusDetail,
        displayClock = displayClock,
        startTimeIso = startTimeIso,
        startTimeEpochMs = startTimeEpochMs,
        venue = venue,
        broadcasts = if (broadcastsJoined.isBlank()) emptyList() else broadcastsJoined.split("|"),
    )

    private fun SportChannel.toEntity() = ChannelEntity(
        name = name,
        streamUrl = streamUrl,
        groupTitle = groupTitle,
        logoUrl = logoUrl,
        countryCode = countryCode,
        isVerified = isVerified,
        isEnabled = isEnabled,
        sourceLabel = sourceLabel,
    )

    private data class SingleLeagueFetch(
        val matches: List<MatchItem>,
        val success: Boolean,
    )

    private companion object {
        const val MAX_M3U_BYTES = 5 * 1024 * 1024
    }
}
