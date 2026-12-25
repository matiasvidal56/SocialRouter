package com.mat.dev.socialrouter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppleShortLinkResolverTest {

    @Test
    fun stopsAtFirstParseableLocation() {
        var requests = 0
        val resolver = AppleShortLinkResolver(
            client = RedirectClient {
                requests++
                "https://maps.apple.com/place?coordinate=-32.0,115.8&q=Hoyts"
            }
        )

        assertEquals(
            "https://maps.apple.com/place?coordinate=-32.0,115.8&q=Hoyts",
            resolver.resolve("https://maps.apple/p/token")
        )
        assertEquals(1, requests)
    }

    @Test
    fun returnsNullWhenNoLocationHeader() {
        val resolver = AppleShortLinkResolver(client = RedirectClient { null })
        assertNull(resolver.resolve("https://maps.apple/p/token"))
    }
}
