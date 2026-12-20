package com.example.data.util

import com.example.data.model.SportChannel

object M3uParser {
    private val logoRegex = Regex("""tvg-logo="([^"]*)"""")
    private val groupRegex = Regex("""group-title="([^"]*)"""")
    private const val MAX_ENTRIES = 250

    /**
     * Parses standard #EXTINF M3U/M3U8 playlists containing authorized http/https streams.
     */
    fun parse(content: String, sourceLabel: String = "Lista M3U"): List<SportChannel> {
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
                        ?: "Canal ${channels.size + 1}"
                    channels += SportChannel(
                        name = channelName,
                        streamUrl = line,
                        groupTitle = pendingGroup,
                        logoUrl = pendingLogo,
                        countryCode = inferCountryCode(channelName, pendingGroup),
                        isVerified = false,
                        isEnabled = true,
                        sourceLabel = sourceLabel,
                    )
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = "Deportes"
                }
            }
        }
        return channels
    }

    private fun inferCountryCode(name: String, group: String): String {
        val text = "$name $group".lowercase()
        return when {
            "argentina" in text || "tyc" in text || "tnt" in text -> "AR"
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
