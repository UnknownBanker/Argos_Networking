package com.argos.networking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigationCatalogTest {
    @Test
    fun navigationRouteIdsAreUniqueAcrossAllGroups() {
        val routes = AppNavigationCatalog.groups.flatMap { it.second }.map { it.first }

        assertTrue(routes.isNotEmpty())
        assertTrue(routes.all { it.isNotBlank() })
        assertEquals("Duplicate navigation route IDs found", routes.size, routes.toSet().size)
    }

    @Test
    fun navigationTitlesAreUniqueAcrossAllGroups() {
        val titles = AppNavigationCatalog.groups.flatMap { it.second }.map { it.second }

        assertTrue(titles.all { it.isNotBlank() })
        assertEquals("Duplicate navigation titles found", titles.size, titles.toSet().size)
    }

    @Test
    fun everyNavigationGroupHasAUniqueNonBlankTitle() {
        val groupTitles = AppNavigationCatalog.groups.map { it.first }

        assertTrue(groupTitles.all { it.isNotBlank() })
        assertEquals(groupTitles.size, groupTitles.toSet().size)
        assertFalse(AppNavigationCatalog.groups.any { it.second.isEmpty() })
    }

    @Test
    fun everyNavigationGroupAndDestinationHasAnAppIconMapping() {
        val labels = AppNavigationCatalog.groups.map { it.first } +
            AppNavigationCatalog.groups.flatMap { group -> group.second.map { it.second } }

        labels.distinct().forEach { title ->
            assertTrue(
                "Missing icon mapping for navigation label: $title",
                appIconForTool(title).isNotBlank()
            )
        }
    }

    @Test
    fun expectedCoreToolsRemainReachableFromNavigationCatalog() {
        val routes = AppNavigationCatalog.groups.flatMap { it.second }.toMap()

        assertEquals("VLSM Calculator", routes["vlsm"])
        assertEquals("FLSM Calculator", routes["flsm"])
        assertEquals("Route Summarization", routes["summary"])
        assertEquals("IPv6 Calculator", routes["ipv6"])
        assertEquals("Subnet Calculator", routes["subnet"])
        assertFalse("IP Address Lookup must remain a standalone bottom-navigation destination", routes.containsKey("ip_lookup"))
    }
}
