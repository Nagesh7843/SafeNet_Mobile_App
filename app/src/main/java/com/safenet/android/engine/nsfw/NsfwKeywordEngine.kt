package com.safenet.android.engine.nsfw

import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.domain.model.FilterAction
import com.safenet.android.engine.dns.DnsFilterEngine
import com.safenet.android.engine.dns.DnsTrie
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArraySet

enum class NsfwBlockType(val label: String) {
    NONE("Allowed"),
    ADULT_DOMAIN("Adult / Pornography Domain"),
    NSFW_KEYWORD("NSFW Keyword / Search Query"),
    SOCIAL_NSFW("Social Media NSFW / Reddit"),
    SHORTS_REELS("Shorts & Reels Distraction"),
    CUSTOM_KEYWORD("Custom Blocked Keyword")
}

data class NsfwMatchResult(
    val blocked: Boolean,
    val type: NsfwBlockType = NsfwBlockType.NONE,
    val matchedTerm: String? = null,
    val reason: String? = null
)

/**
 * High-speed on-device NSFW URL, Search Query, Social NSFW, and Shorts/Reels classifier.
 * Used by SafeNetAccessibilityService to inspect browser URL bars and app screens in real time.
 */
class NsfwKeywordEngine(
    private val filterEngine: DnsFilterEngine
) {
    @Volatile
    var keywordBlockingEnabled: Boolean = true

    @Volatile
    var socialNsfwBlockingEnabled: Boolean = true

    @Volatile
    var shortsReelsBlockingEnabled: Boolean = false

    private val customKeywords = CopyOnWriteArraySet<String>()

    // Unambiguous adult brands & explicit phrases (safe for substring matching in URLs/queries)
    private val explicitSubstrings = listOf(
        "pornhub", "xvideos", "xnxx", "xhamster", "youporn", "redtube", "chaturbate",
        "stripchat", "onlyfans", "bongacams", "livejasmin", "brazzers", "spankbang",
        "eporner", "youjizz", "tube8", "spankwire", "hqporner", "daftsex", "tnaflix",
        "thumbzilla", "porntube", "sunporno", "cliphunter", "yespornplease", "porndig",
        "empflix", "gotporn", "perverzija", "xmoviesforyou", "camsoda", "myfreecams",
        "streamate", "jerkmate", "liveprivates", "flirt4free", "camwhores", "fansly",
        "manyvids", "clips4sale", "naughtyamerica", "realitykings", "bangbros",
        "evilangel", "digitalplayground", "adultfriendfinder", "ashleymadison",
        "rule34", "gelbooru", "e-hentai", "nhentai", "tsumino", "hanime", "hentaihaven",
        "fapello", "coomer.party", "coomer.su", "kemono.party", "kemono.su", "erome",
        "motherless", "heavy-r", "pornmd", "nudevista", "redgifs", "missav", "javhd",
        "javlibrary", "javbus", "javdb", "supjav", "jable.tv", "blowjob", "handjob",
        "deepthroat", "creampie", "gangbang", "bukkake", "camgirl", "camwhore",
        "sexvideo", "xxxvideo", "xxxporn", "hotporn", "hentai", "nsfw", "porn", "xxx"
    )

    // Token-boundary keywords (avoids false positives like "analytics", "sussex", "canal")
    private val tokenKeywords = setOf(
        "sex", "nude", "nudes", "naked", "boob", "boobs", "tits", "titties",
        "pussy", "cock", "dick", "penis", "vagina", "anal", "milf", "dilf",
        "fetish", "bdsm", "erotica", "erotic", "escort", "escorts", "incest",
        "cum", "cumshot", "horny", "slut", "whore", "fap", "masturbate",
        "orgasm", "threesome", "lesbian", "gayporn", "shemale", "femboy",
        "upskirt", "voyeur", "cuckold", "bbw", "pawg", "onlyfan", "cam4", "beeg"
    )

    // Reddit / social media NSFW route patterns
    private val socialNsfwPaths = listOf(
        "reddit.com/r/nsfw",
        "reddit.com/r/gonewild",
        "reddit.com/r/porn",
        "reddit.com/r/hentai",
        "reddit.com/r/realgirls",
        "reddit.com/r/nsfw_gifs",
        "reddit.com/r/ecchi",
        "reddit.com/r/rule34",
        "reddit.com/r/boobs",
        "reddit.com/r/ass",
        "reddit.com/r/pawg",
        "reddit.com/r/milf",
        "reddit.com/r/sex",
        "reddit.com/r/holdthemoan",
        "reddit.com/r/collegesluts",
        "reddit.com/r/adorableporn",
        "reddit.com/over18"
    )

    // Short-form Reels & Shorts distraction patterns
    private val shortsReelsPatterns = listOf(
        "youtube.com/shorts",
        "m.youtube.com/shorts",
        "youtu.be/shorts",
        "instagram.com/reels",
        "instagram.com/reel/",
        "facebook.com/reel",
        "m.facebook.com/reel",
        "fb.watch",
        "tiktok.com/@",
        "tiktok.com/foryou",
        "tiktok.com/discover"
    )

    private val tokenSplitRegex = Regex("[^a-z0-9]+")

    fun addCustomKeyword(keyword: String): Boolean {
        val clean = keyword.trim().lowercase()
        if (clean.length < 2) return false
        return customKeywords.add(clean)
    }

    fun removeCustomKeyword(keyword: String) {
        customKeywords.remove(keyword.trim().lowercase())
    }

    fun getCustomKeywords(): List<String> = customKeywords.sorted()

    fun replaceCustomKeywords(keywords: Collection<String>) {
        customKeywords.clear()
        for (kw in keywords) {
            val clean = kw.trim().lowercase()
            if (clean.length >= 2) customKeywords.add(clean)
        }
    }

    /**
     * Evaluates a browser URL, address bar text, or search input for NSFW/blocked content.
     */
    fun evaluateUrlOrText(rawInput: String): NsfwMatchResult {
        val trimmed = rawInput.trim()
        if (trimmed.length < 3) return NsfwMatchResult(blocked = false)

        val decoded = safeUrlDecode(trimmed).lowercase()

        // 1. Extract potential domain host if it looks like a URL or domain
        val host = extractHost(decoded)
        if (host != null) {
            // Allowlist overrides everything (protects Wikipedia, NIH, MayoClinic, etc.)
            if (filterEngine.isAllowlisted(host)) {
                return NsfwMatchResult(blocked = false)
            }

            // Check DNS trie directly (catches domains even if DoH/proxy was attempted)
            val eval = filterEngine.evaluate(host)
            if (eval.action == FilterAction.BLOCK_SINKHOLE || eval.action == FilterAction.BLOCK_NXDOMAIN) {
                return NsfwMatchResult(
                    blocked = true,
                    type = NsfwBlockType.ADULT_DOMAIN,
                    matchedTerm = host,
                    reason = "Blocked domain (${eval.matchedCategory?.title ?: "Adult"})"
                )
            }
        }

        // 2. Check Shorts / Reels Blocker
        if (shortsReelsBlockingEnabled) {
            for (pattern in shortsReelsPatterns) {
                if (decoded.contains(pattern)) {
                    return NsfwMatchResult(
                        blocked = true,
                        type = NsfwBlockType.SHORTS_REELS,
                        matchedTerm = pattern,
                        reason = "Short-form video Reels/Shorts blocked by Focus Mode"
                    )
                }
            }
        }

        // 3. Check Social / Reddit NSFW paths
        if (socialNsfwBlockingEnabled) {
            for (path in socialNsfwPaths) {
                if (decoded.contains(path)) {
                    return NsfwMatchResult(
                        blocked = true,
                        type = NsfwBlockType.SOCIAL_NSFW,
                        matchedTerm = path,
                        reason = "NSFW subreddit / adult social route blocked"
                    )
                }
            }
        }

        // 4. Check NSFW Keywords & Custom Keywords
        if (keywordBlockingEnabled) {
            // Check custom keywords first
            val tokens = decoded.split(tokenSplitRegex).filter { it.isNotEmpty() }.toSet()
            for (custom in customKeywords) {
                if (tokens.contains(custom) || (custom.length >= 4 && decoded.contains(custom))) {
                    return NsfwMatchResult(
                        blocked = true,
                        type = NsfwBlockType.CUSTOM_KEYWORD,
                        matchedTerm = custom,
                        reason = "Matched custom blocked keyword: '$custom'"
                    )
                }
            }

            // Skip generic keyword check if adult categories are all disabled by admin
            val adultFilterActive =
                filterEngine.isCategoryEnabled(DomainCategory.ADULT) ||
                filterEngine.isCategoryEnabled(DomainCategory.PORNOGRAPHY) ||
                filterEngine.isCategoryEnabled(DomainCategory.EXPLICIT_SEXUAL)

            if (adultFilterActive) {
                for (term in explicitSubstrings) {
                    if (decoded.contains(term)) {
                        return NsfwMatchResult(
                            blocked = true,
                            type = NsfwBlockType.NSFW_KEYWORD,
                            matchedTerm = term,
                            reason = "Matched explicit NSFW term: '$term'"
                        )
                    }
                }

                for (token in tokens) {
                    if (tokenKeywords.contains(token)) {
                        return NsfwMatchResult(
                            blocked = true,
                            type = NsfwBlockType.NSFW_KEYWORD,
                            matchedTerm = token,
                            reason = "Matched NSFW keyword: '$token'"
                        )
                    }
                }
            }
        }

        return NsfwMatchResult(blocked = false)
    }

    private fun extractHost(lowerInput: String): String? {
        if (lowerInput.contains(' ') && !lowerInput.startsWith("http")) return null
        val withoutScheme = lowerInput
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
        val hostPart = withoutScheme.substringBefore('/').substringBefore('?').substringBefore(':')
        if (!hostPart.contains('.')) return null
        val normalized = DnsTrie.normalizeDomain(hostPart)
        return if (normalized.isNotEmpty() && !normalized.contains(' ')) normalized else null
    }

    private fun safeUrlDecode(input: String): String {
        return try {
            URLDecoder.decode(input.replace("+", " "), "UTF-8")
        } catch (e: Exception) {
            input
        }
    }
}
