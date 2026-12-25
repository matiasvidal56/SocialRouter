package com.mat.dev.socialrouter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppleMapsParserTest {

    @Test
    fun shortTokenIsExtracted() {
        assertEquals(
            "V9LEs3yAfwWzaF",
            AppleMapsParser.shortToken("https://maps.apple/p/V9LEs3yAfwWzaF")
        )
        assertNull(AppleMapsParser.parse("https://maps.apple/p/V9LEs3yAfwWzaF"))
    }

    @Test
    fun placeCoordinateAndLabelBecomeGeoIntent() {
        val target = AppleMapsParser.parse(
            "https://maps.apple.com/place?coordinate=-32.0333,115.8333&q=Hoyts%20Garden%20City"
        )
        assertEquals(
            "geo:-32.0333,115.8333?q=-32.0333%2C115.8333%28Hoyts%20Garden%20City%29",
            target?.url
        )
        assertFalse(target!!.isDirections)
    }

    @Test
    fun searchQueryBecomesGeoSearch() {
        val target = AppleMapsParser.parse("https://maps.apple.com/?q=Kings%20Park%20Perth")
        assertEquals("geo:0,0?q=Kings%20Park%20Perth", target?.url)
    }

    @Test
    fun legacyDirectionsBecomeGoogleMapsDirections() {
        val target = AppleMapsParser.parse(
            "https://maps.apple.com/?saddr=East%20Perth&daddr=Kings%20Park&dirflg=w"
        )
        assertTrue(target!!.isDirections)
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=Kings%20Park" +
                "&origin=East%20Perth&travelmode=walking",
            target.url
        )
    }
}
