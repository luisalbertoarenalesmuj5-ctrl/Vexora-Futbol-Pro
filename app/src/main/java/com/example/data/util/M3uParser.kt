package com.example.data.util

import com.example.data.model.SportChannel

object M3uParser {
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")
    private const val MAX_ENTRIES = 800

    private val sportsKeywords = listOf(
        "sport", "deport", "fútbol", "futbol", "soccer", "football",
        "liga", "espn", "fox sport", "tnt sport", "tyc", "tudn", "dazn",
        "bein", "sky sport", "eurosport", "dsports", "directv", "gol",
        "win sport", "tvn sport", "claro sport", "tigo sport", "star sport",
        "arena sport", "super sport", "movistar", "eleven", "sportv",
        "nba", "nfl", "mlb", "nhl", "f1", "formula", "moto", "gp",
        "tennis", "atp", "wta", "golf", "box", "ufc", "mma", "wwe",
        "fight", "racing", "rally", "cycling", "ciclismo", "rugby",
        "cricket", "hockey", "volley", "basket", "baloncesto", "olimpic",
        "olympic", "stadium", "arena", "match", "champions", "uefa",
        "conmebol", "concacaf", "fifa", "copa", "torneo",
    )

    /**
     * Parses standard #EXTINF M3U/M3U8 playlists containing authorized http/https streams.
     * When [sportsOnly] is true, filters out non-sports channels strictly.
     */
    fun parse(
        content: String,
        sourceLabel: String = "Lista M3U Deportes",
        sportsOnly: Boolean = true,
    ): List<SportChannel> {
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val channels = mutableListOf<SportChannel>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String = "Deportes"

        for (line in lines) {
            if (channels.size >= MAX_ENTRIES) break
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)
                        ?.takeIf { SecurityHelper.isValidStreamUrl(it) }
                    pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)
                        ?.let { SecurityHelper.sanitizeText(it, 40) }
                        ?.takeIf { it.isNotBlank() }
                        ?: "Deportes"
                    val commaIndex = line.lastIndexOf(',')
                    pendingName = if (commaIndex >= 0 && commaIndex + 1 < line.length) {
                        SecurityHelper.sanitizeText(line.substring(commaIndex + 1), 80)
                    } else {
                        "Canal Deportivo"
                    }
                }

                line.startsWith("#") -> continue

                SecurityHelper.isValidStreamUrl(line) -> {
                    val channelName = pendingName?.takeIf { it.isNotBlank() }
                        ?: "Canal Deportivo ${channels.size + 1}"
                    val isSports = !sportsOnly || isSportsChannel(channelName, pendingGroup, line)
                    if (isSports) {
                        channels += SportChannel(
                            name = channelName,
                            streamUrl = line,
                            groupTitle = pendingGroup,
                            logoUrl = pendingLogo,
                            countryCode = inferCountryCode(channelName, pendingGroup),
                            isVerified = sourceLabel.contains("IPTV-ORG", ignoreCase = true),
                            isEnabled = true,
                            sourceLabel = sourceLabel,
                        )
                    }
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = "Deportes"
                }
            }
        }
        return channels.distinctBy { it.streamUrl }
    }

    private fun isSportsChannel(name: String, group: String, url: String): Boolean {
        val text = "$name $group $url".lowercase()
        return sportsKeywords.any { it in text } || group.equals("sports", ignoreCase = true)
    }

    private fun inferCountryCode(name: String, group: String): String {
        val text = "$name $group".lowercase()
        return when {
            "argentina" in text || "tyc" in text -> "AR"
            "mexico" in text || "méxico" in text || "tudn" in text || "azteca" in text -> "MX"
            "ecuador" in text -> "EC"
            "chile" in text -> "CL"
            "españa" in text || "espana" in text || "spain" in text || "movistar" in text -> "ES"
            "uruguay" in text || "vtv" in text -> "UY"
            "bolivia" in text -> "BO"
            "peru" in text || "perú" in text -> "PE"
            "champions" in text || "uefa" in text || "europa" in text -> "UCL"
            else -> "INT"
        }
    }
}
