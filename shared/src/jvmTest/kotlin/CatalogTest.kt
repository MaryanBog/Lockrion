package com.lockrion.app
import org.junit.Test
import org.junit.Assert.*
class CatalogTest {
    private val all = projects(false)
    @Test fun destinations() {
        assertEquals(5,all.map { it.link }.distinct().size)
        assertEquals(4,all.count { it.link.startsWith("https://play.google.com/") })
        assertEquals("https://lockrion.itch.io/hullhaven",all.first().link)
    }
    @Test fun localeKeepsIds() {
        assertEquals(all.map { it.link }, projects(true).map { it.link })
        assertEquals(journal(false).map { it.key },journal(true).map { it.key })
    }
    @Test fun savedItems() {
        val s=toggle(emptySet(),"corekit")
        assertEquals("corekit",visible(all,s,true).single().id)
        assertTrue(toggle(s,"corekit").isEmpty())
    }
    @Test fun allProjectsVisibleByDefault() {
        for (ru in listOf(false,true)) {
            val items = visible(projects(ru),emptySet(),false)
            assertEquals(5,items.size)
            val game = items.single { it.id=="onlysex" }
            assertEquals("https://play.google.com/store/apps/details?id=com.onlysex.app",game.link)
            assertEquals(listOf(game),visible(items,setOf(game.id),true))
        }
    }
    @Test fun journalLinks() {
        assertTrue(journal(false).all { entry -> all.any { it.id==entry.project } })
    }
}
