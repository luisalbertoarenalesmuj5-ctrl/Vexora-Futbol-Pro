package com.example.data.util

import com.example.data.model.SportChannel

object M3uParser {
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")
    private val tvgIdRegex = Regex("""tvg-id="([^"]*)"""")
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

    private val tigoSportsTokens = listOf(
        "tigo sport",
        "tigosport",
        "tigo_sport",
        "tigo-sport",
    )

    private val foxCentralTokens = listOf(
        "fox central",
        "foxcentral",
        "fox_central",
        "fox-central",
        "fox sports central",
        "foxsportscentral",
        "fox central america",
        "fox latin america",
        "foxlatinamerica",
        "fox latin",
        "foxlatin",
    )

    /**
     * Parses standard #EXTINF M3U/M3U8 playlists containing authorized http/https streams.
     * When [tigoSportsOnly] is true, scans the full playlist and returns Tigo Sports and FOX Central feeds.
     * When [sportsOnly] is true (and [tigoSportsOnly] is false), filters out non-sports channels.
     */
    fun parse(
        content: String,
        sourceLabel: String = "Tigo Sports · Ultra Pro",
        sportsOnly: Boolean = true,
        tigoSportsOnly: Boolean = false,
    ): List<SportChannel> {
        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val channels = mutableListOf<SportChannel>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String = "Deportes"
        var pendingTvgId: String = ""

        for (line in lines) {
            if (!tigoSportsOnly && channels.size >= MAX_ENTRIES) break
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)
                        ?.takeIf { SecurityHelper.isValidStreamUrl(it) }
                    pendingTvgId = tvgIdRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
                    pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)
                        ?.let { SecurityHelper.sanitizeText(it, 40) }
                        ?.takeIf { it.isNotBlank() }
                        ?: "Deportes"
                    val commaIndex = line.lastIndexOf(',')
                    pendingName = if (commaIndex >= 0 && commaIndex + 1 < line.length) {
                        SecurityHelper.sanitizeText(line.substring(commaIndex + 1), 80)
                    } else {
                        "Tigo Sports"
                    }
                }

                line.startsWith("#") -> continue

                SecurityHelper.isValidStreamUrl(line) -> {
                    val channelName = pendingName?.takeIf { it.isNotBlank() }
                        ?: "Canal Deportivo ${channels.size + 1}"
                    val isTigo = isTigoSportsChannel(channelName, pendingGroup, pendingTvgId, line)
                    val isFoxCentral = isFoxCentralChannel(channelName, pendingGroup, pendingTvgId, line)
                    val keep = when {
                        tigoSportsOnly -> isTigo || isFoxCentral
                        sportsOnly -> isSportsChannel(channelName, pendingGroup, line) || isFoxCentral
                        else -> true
                    }
                    if (keep) {
                        val resolvedGroup = when {
                            isFoxCentral -> "FOX Central"
                            isTigo -> "Tigo Sports"
                            else -> pendingGroup
                        }
                        val resolvedSource = when {
                            isFoxCentral -> "FOX Central · Ultra Pro"
                            tigoSportsOnly -> sourceLabel
                            else -> sourceLabel
                        }
                        channels += SportChannel(
                            name = channelName,
                            streamUrl = line,
                            groupTitle = resolvedGroup,
                            logoUrl = pendingLogo,
                            countryCode = inferCountryCode(channelName, pendingGroup, pendingTvgId),
                            isVerified = tigoSportsOnly || isFoxCentral || sourceLabel.contains("IPTV-ORG", ignoreCase = true),
                            isEnabled = true,
                            sourceLabel = resolvedSource,
                        )
                    }
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = "Deportes"
                    pendingTvgId = ""
                }
            }
        }

        // Prioritize Tigo Sports & FOX Central Guatemala / Central America, HTTPS, and HD feeds first
        val priorityCountries = setOf("GT", "SV", "HN", "CR", "PA", "NI")
        return channels
            .distinctBy { it.streamUrl }
            .sortedWith(
                compareByDescending<SportChannel> { it.groupTitle == "Tigo Sports" || it.groupTitle == "FOX Central" }
                    .thenByDescending { it.countryCode == "GT" || it.name.contains("guatemala", ignoreCase = true) || it.name.contains("central", ignoreCase = true) }
                    .thenByDescending { it.countryCode in priorityCountries }
                    .thenByDescending { it.streamUrl.startsWith("https://", ignoreCase = true) }
                    .thenByDescending { it.name.contains("HD", ignoreCase = true) || it.name.contains("1080", ignoreCase = true) }
                    .thenBy { it.name.lowercase() },
            )
    }

    private fun isTigoSportsChannel(name: String, group: String, tvgId: String, url: String): Boolean {
        val text = "$name $group $tvgId $url".lowercase()
        return tigoSportsTokens.any { it in text }
    }

    private fun isFoxCentralChannel(name: String, group: String, tvgId: String, url: String): Boolean {
        val text = "$name $group $tvgId $url".lowercase()
        return foxCentralTokens.any { it in text }
    }

    private fun isSportsChannel(name: String, group: String, url: String): Boolean {
        val text = "$name $group $url".lowercase()
        return sportsKeywords.any { it in text } || group.equals("sports", ignoreCase = true)
    }

    private fun inferCountryCode(name: String, group: String, tvgId: String): String {
        val idLower = tvgId.lowercase()
        val text = "$name $group $tvgId".lowercase()
        return when {
            idLower.endsWith(".bo") || "bolivia" in text -> "BO"
            idLower.endsWith(".py") || "paraguay" in text -> "PY"
            idLower.endsWith(".gt") || "guatemala" in text -> "GT"
            idLower.endsWith(".sv") || "el salvador" in text || "salvador" in text -> "SV"
            idLower.endsWith(".cr") || "costa rica" in text -> "CR"
            idLower.endsWith(".hn") || "honduras" in text -> "HN"
            idLower.endsWith(".pa") || "panama" in text || "panamá" in text -> "PA"
            idLower.endsWith(".ni") || "nicaragua" in text -> "NI"
            idLower.endsWith(".co") || "colombia" in text -> "CO"
            "argentina" in text || "tyc" in text -> "AR"
            "mexico" in text || "méxico" in text || "tudn" in text || "azteca" in text -> "MX"
            "ecuador" in text -> "EC"
            "chile" in text -> "CL"
            "españa" in text || "espana" in text || "spain" in text || "movistar" in text -> "ES"
            "uruguay" in text || "vtv" in text -> "UY"
            "peru" in text || "perú" in text -> "PE"
            "champions" in text || "uefa" in text || "europa" in text -> "UCL"
            else -> "INT"
        }
    }
}
