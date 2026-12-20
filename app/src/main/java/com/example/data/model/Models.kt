package com.example.data.model

enum class VexoraSection(val routeId: String, val title: String, val shortLabel: String) {
    HOME("home", "Inicio", "Inicio"),
    LIVE("live", "Fútbol en vivo", "En vivo"),
    AGENDA("agenda", "Agenda deportiva", "Agenda"),
    LEAGUES("leagues", "Ligas", "Ligas"),
    TODAY("today", "Partidos de hoy", "Hoy"),
    UPCOMING("upcoming", "Próximos partidos", "Próximos"),
    CHANNELS("channels", "Canales deportivos", "Canales"),
    FAVORITES("favorites", "Favoritos", "Favoritos"),
    SETTINGS("settings", "Configuración", "Ajustes"),
    ADMIN("admin", "Panel Admin", "Admin"),
    ABOUT("about", "Acerca de VEXORA", "Acerca"),
    PLAYER("player", "Reproductor", "Player"),
    LEAGUE_DETAIL("league_detail", "Detalle de liga", "Liga"),
}

enum class MatchStatus {
    LIVE,
    UPCOMING,
    FINISHED,
    POSTPONED,
}

data class LeagueInfo(
    val code: String,
    val name: String,
    val shortName: String,
    val countryName: String,
    val countryCode: String,
    val flagEmoji: String,
    val isInternational: Boolean = false,
)

data class MatchItem(
    val id: String,
    val leagueCode: String,
    val leagueName: String,
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val homeTeam: String,
    val homeShort: String,
    val homeLogo: String?,
    val homeScore: String?,
    val awayTeam: String,
    val awayShort: String,
    val awayLogo: String?,
    val awayScore: String?,
    val status: MatchStatus,
    val statusDetail: String,
    val displayClock: String,
    val startTimeIso: String,
    val startTimeEpochMs: Long,
    val venue: String?,
    val broadcasts: List<String>,
)

data class SportChannel(
    val id: Long = 0,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String? = null,
    val countryCode: String = "INT",
    val isVerified: Boolean = false,
    val isEnabled: Boolean = true,
    val sourceLabel: String = "Lista autorizada",
    val addedAtMs: Long = System.currentTimeMillis(),
)

enum class ChannelHealthState {
    UNKNOWN,
    CHECKING,
    ONLINE,
    OFFLINE,
}

data class ChannelHealthInfo(
    val state: ChannelHealthState = ChannelHealthState.UNKNOWN,
    val latencyMs: Long? = null,
    val httpCode: Int? = null,
    val checkedAtMs: Long = 0L,
)

data class AnnouncementItem(
    val id: Long = 0,
    val title: String,
    val body: String,
    val priority: String = "INFO",
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class AuditLogItem(
    val id: Long = 0,
    val action: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

enum class FavoriteType(val key: String) {
    MATCH("match"),
    LEAGUE("league"),
    CHANNEL("channel"),
    TEAM("team"),
}

data class FavoriteRecord(
    val idKey: String,
    val type: FavoriteType,
    val label: String,
    val subtitle: String,
    val flagEmoji: String,
    val extra: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class TimeZoneOption(
    val id: String,
    val label: String,
    val flagEmoji: String,
)

data class AppSettings(
    val timezoneId: String = "AUTO",
    val autoRefreshSeconds: Int = 60,
    val notificationsEnabled: Boolean = true,
    val featuredMatchId: String? = null,
    val lastM3uUrl: String = "",
    val hasAdminPin: Boolean = false,
)

data class DataSyncStatus(
    val isRefreshing: Boolean = false,
    val lastUpdatedMs: Long? = null,
    val loadedLeaguesCount: Int = 0,
    val totalLeaguesCount: Int = VexoraLeagues.all.size,
    val sourceMessage: String = "Conectando con fuente deportiva...",
    val hasError: Boolean = false,
    val isFromCache: Boolean = false,
)

object VexoraLeagues {
    val all: List<LeagueInfo> = listOf(
        LeagueInfo(
            code = "arg.1",
            name = "Liga Profesional Argentina",
            shortName = "Liga AR",
            countryName = "Argentina",
            countryCode = "AR",
            flagEmoji = "\uD83C\uDDE6\uD83C\uDDF7",
        ),
        LeagueInfo(
            code = "mex.1",
            name = "Liga MX",
            shortName = "Liga MX",
            countryName = "México",
            countryCode = "MX",
            flagEmoji = "\uD83C\uDDF2\uD83C\uDDFD",
        ),
        LeagueInfo(
            code = "ecu.1",
            name = "LigaPro Ecuador",
            shortName = "LigaPro",
            countryName = "Ecuador",
            countryCode = "EC",
            flagEmoji = "\uD83C\uDDEA\uD83C\uDDE8",
        ),
        LeagueInfo(
            code = "chi.1",
            name = "Primera División Chile",
            shortName = "Chile",
            countryName = "Chile",
            countryCode = "CL",
            flagEmoji = "\uD83C\uDDE8\uD83C\uDDF1",
        ),
        LeagueInfo(
            code = "esp.1",
            name = "LaLiga EA Sports",
            shortName = "LaLiga",
            countryName = "España",
            countryCode = "ES",
            flagEmoji = "\uD83C\uDDEA\uD83C\uDDF8",
        ),
        LeagueInfo(
            code = "uru.1",
            name = "Primera División Uruguay",
            shortName = "Uruguay",
            countryName = "Uruguay",
            countryCode = "UY",
            flagEmoji = "\uD83C\uDDFA\uD83C\uDDFE",
        ),
        LeagueInfo(
            code = "bol.1",
            name = "División Profesional Bolivia",
            shortName = "Bolivia",
            countryName = "Bolivia",
            countryCode = "BO",
            flagEmoji = "\uD83C\uDDE7\uD83C\uDDF4",
        ),
        LeagueInfo(
            code = "per.1",
            name = "Liga 1 Perú",
            shortName = "Liga 1",
            countryName = "Perú",
            countryCode = "PE",
            flagEmoji = "\uD83C\uDDF5\uD83C\uDDEA",
        ),
        LeagueInfo(
            code = "uefa.champions",
            name = "UEFA Champions League",
            shortName = "Champions",
            countryName = "Europa",
            countryCode = "UCL",
            flagEmoji = "\uD83C\uDFC6",
            isInternational = true,
        ),
        LeagueInfo(
            code = "uefa.europa",
            name = "UEFA Europa League",
            shortName = "Europa Lg",
            countryName = "Europa",
            countryCode = "UEL",
            flagEmoji = "\uD83C\uDF0D",
            isInternational = true,
        ),
        LeagueInfo(
            code = "conmebol.libertadores",
            name = "CONMEBOL Libertadores",
            shortName = "Libertadores",
            countryName = "Sudamérica",
            countryCode = "CON",
            flagEmoji = "\u26BD",
            isInternational = true,
        ),
        LeagueInfo(
            code = "eng.1",
            name = "Premier League",
            shortName = "Premier",
            countryName = "Inglaterra",
            countryCode = "GB",
            flagEmoji = "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC65\uDB40\uDC6E\uDB40\uDC67\uDB40\uDC7F",
            isInternational = true,
        ),
        LeagueInfo(
            code = "ita.1",
            name = "Serie A Italia",
            shortName = "Serie A",
            countryName = "Italia",
            countryCode = "IT",
            flagEmoji = "\uD83C\uDDEE\uD83C\uDDF9",
            isInternational = true,
        ),
        LeagueInfo(
            code = "bra.1",
            name = "Brasileirão Série A",
            shortName = "Brasil",
            countryName = "Brasil",
            countryCode = "BR",
            flagEmoji = "\uD83C\uDDE7\uD83C\uDDF7",
            isInternational = true,
        ),
    )

    fun byCode(code: String): LeagueInfo = all.firstOrNull { it.code == code }
        ?: LeagueInfo(code, code.uppercase(), code.uppercase(), "Internacional", "INT", "\u26BD", true)

    val timeZones: List<TimeZoneOption> = listOf(
        TimeZoneOption("AUTO", "Automática del dispositivo", "\uD83D\uDCF1"),
        TimeZoneOption("America/Argentina/Buenos_Aires", "Argentina (ART)", "\uD83C\uDDE6\uD83C\uDDF7"),
        TimeZoneOption("America/Mexico_City", "México (CST)", "\uD83C\uDDF2\uD83C\uDDFD"),
        TimeZoneOption("America/Guayaquil", "Ecuador (ECT)", "\uD83C\uDDEA\uD83C\uDDE8"),
        TimeZoneOption("America/Santiago", "Chile (CLT)", "\uD83C\uDDE8\uD83C\uDDF1"),
        TimeZoneOption("Europe/Madrid", "España (CET)", "\uD83C\uDDEA\uD83C\uDDF8"),
        TimeZoneOption("America/Montevideo", "Uruguay (UYT)", "\uD83C\uDDFA\uD83C\uDDFE"),
        TimeZoneOption("America/La_Paz", "Bolivia (BOT)", "\uD83C\uDDE7\uD83C\uDDF4"),
        TimeZoneOption("America/Lima", "Perú (PET)", "\uD83C\uDDF5\uD83C\uDDEA"),
        TimeZoneOption("UTC", "Tiempo Universal (UTC)", "\uD83C\uDF10"),
    )
}
