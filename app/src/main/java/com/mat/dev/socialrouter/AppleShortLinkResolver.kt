package com.mat.dev.socialrouter

import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

fun interface RedirectClient {
    /** Returns the Location header for one request, or null if there is none. */
    fun location(url: String): String?
}

class HttpRedirectClient : RedirectClient {
    override fun location(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 3_000
                readTimeout = 3_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) SocialRouter")
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
            }
            // Reading the response code triggers the request. We only need the
            // redirect Location header, so do not download the response body.
            connection.responseCode
            connection.getHeaderField("Location")
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

/**
 * Resolves an opaque Apple Maps short link with the minimum network work:
 * one GET, no HEAD preflight, and stop at the first parseable Location.
 */
class AppleShortLinkResolver(
    private val client: RedirectClient = HttpRedirectClient(),
    private val maxHops: Int = 3
) {
    fun resolve(shortUrl: String): String? {
        var current = shortUrl
        repeat(maxHops) {
            if (AppleMapsParser.parse(current) != null) return current
            val location = client.location(current) ?: return null
            current = runCatching { URI(current).resolve(location).toString() }
                .getOrElse { location }
            if (AppleMapsParser.parse(current) != null) return current
        }
        return current.takeIf { AppleMapsParser.parse(it) != null }
    }
}
