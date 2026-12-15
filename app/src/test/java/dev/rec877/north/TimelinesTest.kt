package dev.rec877.north

import dev.rec877.north.ui.PollDraft
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class TimelinesTest {
    private fun post(id: String, minute: Int) = Post(id = id, createdAt = "2026-12-01T00:%02d:00Z".format(minute))

    @Test fun followersFeedMergesNewestFirstAcrossPages() = runBlocking {
        val calls = ArrayList<String>()
        val feed = FollowersFeed("me", listOf("a", "b", "gone"), pageSize = 3) { handle, cursor ->
            synchronized(calls) { calls.add("$handle:$cursor") }
            when ("$handle:$cursor") {
                "a:null" -> PostPage(listOf(post("a9", 9), post("a5", 5)), "2")
                "a:2" -> PostPage(listOf(post("a1", 1)))
                "b:null" -> PostPage(listOf(post("b7", 7), post("b3", 3)))
                else -> throw ApiException(404, "")
            }
        }
        val first = feed.next()
        assertEquals(listOf("a9", "b7", "a5"), first.items.map { it.id })
        assertNotNull(first.nextCursor)
        val second = feed.next()
        assertEquals(listOf("b3", "a1"), second.items.map { it.id })
        assertNull(second.nextCursor)
        assertEquals(listOf("a:2", "a:null", "b:null", "gone:null"), calls.sorted())
    }

    @Test fun followersFeedDoesNotHideRateLimits() {
        val feed = FollowersFeed("me", listOf("a")) { _, _ -> throw ApiException(429, "") }
        assertThrows(ApiException::class.java) { runBlocking { feed.next() } }
    }

    @Test fun homeTabsSurviveSaving() {
        val tabs = listOf(HomeTab.RANDOM, HomeTab.ofList(NorthList(id = "42", name = "友だち", owner = User(handle = "x"))))
        val back = Json.decodeFromString<List<HomeTab>>(Json.encodeToString(tabs))
        assertEquals(tabs, back)
        assertEquals("42", back[1].listId)
        assertNull(back[0].listId)
    }

    @Test fun collectibleBadgesDecodeAndExpandInOrder() {
        val page = Json { ignoreUnknownKeys = true }.decodeFromString<BadgePage>(
            """{"items":[
                {"key":"post-10","displayOrder":1},
                {"key":"coin:1","displayOrder":0,"extraDisplayOrders":[2],
                 "collectible":{"id":"1","name":"ANARCHY","rarity":"RARE","symbol":"img","tone":"blue","imageUrl":"/api/x"}}]}"""
        )
        val shown = page.items.inDisplayOrder()
        assertEquals(listOf("coin:1", "post-10", "coin:1"), shown.map { it.key })
        assertEquals("ANARCHY", badgeDef(shown[0])?.name)
    }

    @Test fun pollNeedsTwoOptionsAndAValidPeriod() {
        val d = PollDraft()
        assertNull(d.toInput())
        d.attach(); d.setOption(0, " はい "); assertFalse(d.valid)
        d.setOption(2, "いいえ"); assertTrue(d.valid)
        assertEquals(PollInput(listOf("はい", "いいえ"), 1440), d.toInput())
        d.days = "8"; assertFalse(d.valid)
        d.days = ""; d.minutes = "4"; assertFalse(d.valid)
        d.minutes = "5"; assertTrue(d.valid)
        d.clear(); assertNull(d.toInput())
    }
}
