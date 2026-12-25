package com.mat.dev.socialrouter

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class AppleMapsTarget(
    val url: String,
    val isDirections: Boolean
)

/**
 * Clean-room Apple Maps URL parser/converter based on observed URL formats.
 * It contains no code copied from Mapple or any other GPL project.
 */
object AppleMapsParser {

    private val appleHosts = setOf("maps.apple", "maps.apple.com", "www.maps.apple.com")

    fun isAppleMapsUrl(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull()
        return host in appleHosts
    }

    fun shortToken(url: String): String? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (uri.host?.lowercase() != "maps.apple") return null
        val parts = uri.path.orEmpty().trim('/').split('/').filter { it.isNotBlank() }
        return if (parts.size >= 2 && parts[0] == "p") parts[1] else null
    }

    fun parse(url: String): AppleMapsTarget? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (uri.host?.lowercase() !in appleHosts) return null
        if (shortToken(url) != null) return null

        val query = parseQuery(uri.rawQuery)
        val path = uri.path.orEmpty().lowercase()

        val destination = firstNonBlank(
            query["daddr"],
            query["destination"],
            query["address"],
            query["q"],
            query["name"],
            query["coordinate"],
            query["ll"]
        )
        val origin = firstNonBlank(query["saddr"], query["origin"], query["source"])
        val isDirections = path.contains("directions") || query.containsKey("daddr")

        if (isDirections) {
            if (destination.isNullOrBlank()) return null
            val params = mutableListOf("api=1", "destination=${encode(destination)}")
            if (!origin.isNullOrBlank()) params.add("origin=${encode(origin)}")
            travelMode(query["dirflg"])?.let { params.add("travelmode=$it") }
            return AppleMapsTarget(
                url = "https://www.google.com/maps/dir/?" + params.joinToString("&"),
                isDirections = true
            )
        }

        val coordinate = firstNonBlank(query["coordinate"], query["ll"], query["center"])
        val label = firstNonBlank(query["q"], query["name"], query["address"])
        val placeId = firstNonBlank(query["placeid"], query["place_id"], query["auid"])

        if (!coordinate.isNullOrBlank() && isCoordinate(coordinate)) {
            val queryValue = if (!label.isNullOrBlank() && label != coordinate) {
                "$coordinate($label)"
            } else {
                coordinate
            }
            return AppleMapsTarget(
                url = "geo:$coordinate?q=${encode(queryValue)}",
                isDirections = false
            )
        }

        if (!label.isNullOrBlank()) {
            if (!placeId.isNullOrBlank()) {
                return AppleMapsTarget(
                    url = "https://www.google.com/maps/search/?api=1" +
                        "&query=${encode(label)}&query_place_id=${encode(placeId)}",
                    isDirections = false
                )
            }
            return AppleMapsTarget(
                url = "geo:0,0?q=${encode(label)}",
                isDirections = false
            )
        }

        return null
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&')
            .mapNotNull { part ->
                if (part.isBlank()) return@mapNotNull null
                val pieces = part.split('=', limit = 2)
                val key = decode(pieces[0]).lowercase()
                val value = if (pieces.size == 2) decode(pieces[1]) else ""
                key to value
            }
            .toMap()
    }

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    private fun isCoordinate(value: String): Boolean {
        val parts = value.split(',')
        if (parts.size != 2) return false
        val latitude = parts[0].trim().toDoubleOrNull() ?: return false
        val longitude = parts[1].trim().toDoubleOrNull() ?: return false
        return latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    private fun travelMode(dirflg: String?): String? = when (dirflg?.lowercase()) {
        "d" -> "driving"
        "w" -> "walking"
        "r" -> "transit"
        else -> null
    }
}
