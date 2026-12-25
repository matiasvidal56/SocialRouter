package com.mat.dev.socialrouter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppleMapsCacheTest {

    @Test
    fun leastRecentlyUsedEntryIsEvicted() {
        val cache = AppleMapsCache(maxEntries = 2)
        cache.put(entry("a", 1_000))
        cache.put(entry("b", 2_000))
        cache.get("a", nowMillis = 3_000)
        cache.put(entry("c", 4_000))

        assertEquals(2, cache.size())
        assertNull(cache.get("b", nowMillis = 5_000))
        assertEquals("geo:a", cache.get("a", nowMillis = 5_000)?.targetUrl)
        assertEquals("geo:c", cache.get("c", nowMillis = 5_000)?.targetUrl)
    }

    @Test
    fun expiredEntryIsRemoved() {
        val cache = AppleMapsCache(maxEntries = 50, ttlMillis = 1_000)
        cache.put(entry("old", 1_000))
        assertNull(cache.get("old", nowMillis = 2_001))
    }

    private fun entry(token: String, time: Long) = AppleMapsCacheEntry(
        token = token,
        targetUrl = "geo:$token",
        resolvedUrl = "https://maps.apple.com/?q=$token",
        createdAtMillis = time,
        lastUsedAtMillis = time
    )
}
