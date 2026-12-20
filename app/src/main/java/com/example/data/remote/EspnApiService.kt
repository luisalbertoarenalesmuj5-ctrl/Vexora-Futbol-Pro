package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface EspnApiService {
    @GET("apis/site/v2/sports/soccer/{league}/scoreboard")
    suspend fun getScoreboard(
        @Path("league") leagueCode: String,
        @Query("dates") dateYmd: String? = null,
    ): EspnScoreboardResponse
}

@JsonClass(generateAdapter = true)
data class EspnScoreboardResponse(
    val events: List<EspnEvent>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnEvent(
    val id: String? = null,
    val date: String? = null,
    val name: String? = null,
    val shortName: String? = null,
    val competitions: List<EspnCompetition>? = null,
    val status: EspnStatus? = null,
)

@JsonClass(generateAdapter = true)
data class EspnCompetition(
    val id: String? = null,
    val date: String? = null,
    val venue: EspnVenue? = null,
    val competitors: List<EspnCompetitor>? = null,
    val broadcasts: List<EspnBroadcast>? = null,
    val status: EspnStatus? = null,
)

@JsonClass(generateAdapter = true)
data class EspnVenue(
    val fullName: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnCompetitor(
    val homeAway: String? = null,
    val score: String? = null,
    val team: EspnTeam? = null,
)

@JsonClass(generateAdapter = true)
data class EspnTeam(
    val id: String? = null,
    val displayName: String? = null,
    val shortDisplayName: String? = null,
    val abbreviation: String? = null,
    val logo: String? = null,
)

@JsonClass(generateAdapter = true)
data class EspnBroadcast(
    val names: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class EspnStatus(
    val clock: Double? = null,
    val displayClock: String? = null,
    val type: EspnStatusType? = null,
)

@JsonClass(generateAdapter = true)
data class EspnStatusType(
    val state: String? = null,
    val completed: Boolean? = null,
    val description: String? = null,
    val shortDetail: String? = null,
)
