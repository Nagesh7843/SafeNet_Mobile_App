package com.safenet.android.engine.nsfw

import com.safenet.android.engine.dns.DnsFilterEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class NsfwKeywordEngineTest {

    private lateinit var filterEngine: DnsFilterEngine
    private lateinit var nsfwEngine: NsfwKeywordEngine

    @Before
    fun setUp() {
        filterEngine = DnsFilterEngine()
        nsfwEngine = NsfwKeywordEngine(filterEngine)
    }

    @Test
    fun testBlocksAdultDomainAndUrl() {
        val result = nsfwEngine.evaluateUrlOrText("https://www.pornhub.com/video/123")
        assertTrue(result.blocked)
        assertEquals(NsfwBlockType.ADULT_DOMAIN, result.type)
    }

    @Test
    fun testBlocksExplicitSearchQuery() {
        val result = nsfwEngine.evaluateUrlOrText("https://www.google.com/search?q=free+nsfw+porn+videos")
        assertTrue(result.blocked)
        assertEquals(NsfwBlockType.NSFW_KEYWORD, result.type)
    }

    @Test
    fun testAvoidsFalsePositivesOnBenignSubstrings() {
        val analytics = nsfwEngine.evaluateUrlOrText("https://analytics.google.com/analytics/web")
        assertFalse(analytics.blocked)

        val essex = nsfwEngine.evaluateUrlOrText("https://www.essex.ac.uk/courses")
        assertFalse(essex.blocked)
    }

    @Test
    fun testEducationalAllowlistOverridesKeywordCheck() {
        val wiki = nsfwEngine.evaluateUrlOrText("https://en.wikipedia.org/wiki/Human_sexuality")
        assertFalse(wiki.blocked)
    }

    @Test
    fun testBlocksSocialRedditNsfw() {
        nsfwEngine.socialNsfwBlockingEnabled = true
        val reddit = nsfwEngine.evaluateUrlOrText("https://www.reddit.com/r/nsfw/top")
        assertTrue(reddit.blocked)
        assertEquals(NsfwBlockType.SOCIAL_NSFW, reddit.type)
    }

    @Test
    fun testShortsAndReelsBlockingRespectsToggle() {
        nsfwEngine.shortsReelsBlockingEnabled = false
        assertFalse(nsfwEngine.evaluateUrlOrText("https://www.youtube.com/shorts/abc123").blocked)

        nsfwEngine.shortsReelsBlockingEnabled = true
        val res = nsfwEngine.evaluateUrlOrText("https://www.youtube.com/shorts/abc123")
        assertTrue(res.blocked)
        assertEquals(NsfwBlockType.SHORTS_REELS, res.type)
    }

    @Test
    fun testCustomKeywordBlocking() {
        assertTrue(nsfwEngine.addCustomKeyword("distractingsite"))
        val res = nsfwEngine.evaluateUrlOrText("https://example.org/search?q=distractingsite")
        assertTrue(res.blocked)
        assertEquals(NsfwBlockType.CUSTOM_KEYWORD, res.type)

        nsfwEngine.removeCustomKeyword("distractingsite")
        assertFalse(nsfwEngine.evaluateUrlOrText("https://example.org/search?q=distractingsite").blocked)
    }
}
