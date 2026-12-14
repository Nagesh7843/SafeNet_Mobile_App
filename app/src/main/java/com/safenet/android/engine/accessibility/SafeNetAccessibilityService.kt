package com.safenet.android.engine.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.safenet.android.SafeNetApplication
import com.safenet.android.domain.model.BlockEvent
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.domain.model.SecurityEvent
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.BlockedActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Device-wide Accessibility Blocker & Anti-Uninstall Tamper Guard.
 *
 * 1. Inspects browser URL bars and search queries for NSFW keywords, domains, Reddit NSFW, and Shorts/Reels.
 * 2. Prevents casual uninstallation, Force Stop, Clear Data, or VPN/Accessibility disabling when locked.
 */
class SafeNetAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastBlockedTimestamp = 0L

    @Volatile
    private var serviceConnectedAtMs = 0L

    @Volatile
    private var lastSafeNetContextSeenMs = 0L

    companion object {
        @Volatile
        var isServiceConnected: Boolean = false
            private set

        private const val BLOCK_COOLDOWN_MS = 1200L
        private const val SAFENET_CONTEXT_WINDOW_MS = 8000L

        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.chrome.canary",
            "org.mozilla.firefox",
            "org.mozilla.firefox_beta",
            "org.mozilla.focus",
            "com.sec.android.app.sbrowser",
            "com.microsoft.emmx",
            "com.brave.browser",
            "com.opera.browser",
            "com.opera.mini.native",
            "com.opera.gx",
            "com.duckduckgo.mobile.android",
            "com.UCMobile.intl",
            "com.kiwibrowser.browser",
            "com.vivaldi.browser",
            "org.torproject.torbrowser"
        )

        private val SOCIAL_VIDEO_PACKAGES = setOf(
            "com.google.android.youtube",
            "com.instagram.android",
            "com.reddit.frontpage",
            "com.zhiliaoapp.musically",
            "com.ss.android.ugc.trill",
            "com.facebook.katana"
        )

        private val BROWSER_URL_BAR_IDS = listOf(
            "com.android.chrome:id/url_bar",
            "com.microsoft.emmx:id/url_bar",
            "com.brave.browser:id/url_bar",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.opera.browser:id/url_field",
            "com.duckduckgo.mobile.android:id/omnibarTextInput",
            "com.vivaldi.browser:id/url_bar"
        )

    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceConnected = true
        serviceConnectedAtMs = System.currentTimeMillis()
    }

    override fun onDestroy() {
        isServiceConnected = false
        super.onDestroy()
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val root = rootInActiveWindow ?: return

        try {
            when {
                BROWSER_PACKAGES.contains(pkg) -> inspectBrowserScreen(pkg, root)
                SOCIAL_VIDEO_PACKAGES.contains(pkg) -> inspectSocialVideoApp(pkg, root)
                TamperDetectionPolicy.shouldMonitorPackage(pkg) -> inspectSettingsTamper(pkg, root)
            }
        } catch (e: Exception) {
            android.util.Log.w("SafeNetAccessibility", "Inspection error: ${e.message}")
        }
    }

    private fun inspectBrowserScreen(pkg: String, root: AccessibilityNodeInfo) {
        val app = SafeNetApplication.instance
        val nsfwEngine = app.nsfwKeywordEngine

        // 1. Check known URL bar IDs first for fast extraction
        for (urlBarId in BROWSER_URL_BAR_IDS) {
            val nodes = root.findAccessibilityNodeInfosByViewId(urlBarId)
            if (!nodes.isNullOrEmpty()) {
                for (node in nodes) {
                    val text = node.text?.toString() ?: continue
                    val match = nsfwEngine.evaluateUrlOrText(text)
                    if (match.blocked) {
                        triggerNsfwBlock(
                            target = text.take(120),
                            reason = match.reason ?: "Blocked NSFW URL or keyword",
                            categoryLabel = match.type.label
                        )
                        return
                    }
                }
            }
        }

        // 2. Fallback scan of EditText / WebView / visible address nodes (bounded depth)
        val collectedTexts = mutableListOf<String>()
        collectBrowserCandidateTexts(root, collectedTexts, depth = 0)
        for (candidate in collectedTexts) {
            val match = nsfwEngine.evaluateUrlOrText(candidate)
            if (match.blocked) {
                triggerNsfwBlock(
                    target = candidate.take(120),
                    reason = match.reason ?: "Blocked NSFW content in browser ($pkg)",
                    categoryLabel = match.type.label
                )
                return
            }
        }
    }

    private fun inspectSocialVideoApp(pkg: String, root: AccessibilityNodeInfo) {
        val app = SafeNetApplication.instance
        val lockMgr = app.strictLockManager
        val nsfwEngine = app.nsfwKeywordEngine

        // TikTok full block when Shorts & Reels Blocker is ON
        if (lockMgr.isShortsReelsBlockingEnabled &&
            (pkg == "com.zhiliaoapp.musically" || pkg == "com.ss.android.ugc.trill")
        ) {
            triggerNsfwBlock(
                target = "TikTok",
                reason = "Short-form video apps & Reels are blocked by Focus Mode.",
                categoryLabel = "Shorts & Reels Blocker"
            )
            return
        }

        val texts = mutableListOf<String>()
        collectNodeTexts(root, texts, depth = 0, maxNodes = 40)

        // YouTube Shorts / Instagram Reels detection
        if (lockMgr.isShortsReelsBlockingEnabled) {
            if (pkg == "com.google.android.youtube") {
                val hasShortsView = root.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/reel_recycler")
                    ?.isNotEmpty() == true ||
                    texts.any { it.equals("Shorts", ignoreCase = true) && hasSelectedShortsTab(root) }
                if (hasShortsView) {
                    triggerNsfwBlock(
                        target = "YouTube Shorts",
                        reason = "YouTube Shorts blocked by Shorts & Reels Focus Mode.",
                        categoryLabel = "Shorts & Reels Blocker"
                    )
                    return
                }
            } else if (pkg == "com.instagram.android") {
                val hasReelsView = root.findAccessibilityNodeInfosByViewId("com.instagram.android:id/clips_viewer_view_pager")
                    ?.isNotEmpty() == true
                if (hasReelsView) {
                    triggerNsfwBlock(
                        target = "Instagram Reels",
                        reason = "Instagram Reels blocked by Shorts & Reels Focus Mode.",
                        categoryLabel = "Shorts & Reels Blocker"
                    )
                    return
                }
            }
        }

        // Reddit / Social NSFW check
        if (nsfwEngine.socialNsfwBlockingEnabled) {
            for (text in texts) {
                if (text.contains("/r/nsfw", ignoreCase = true) ||
                    text.contains("r/gonewild", ignoreCase = true) ||
                    text.contains("r/porn", ignoreCase = true) ||
                    text.contains("r/hentai", ignoreCase = true) ||
                    (pkg == "com.reddit.frontpage" && nsfwEngine.evaluateUrlOrText(text).blocked)
                ) {
                    triggerNsfwBlock(
                        target = text.take(100),
                        reason = "NSFW social content blocked by SafeNet.",
                        categoryLabel = "Social NSFW Blocker"
                    )
                    return
                }
            }
        }
    }

    private fun hasSelectedShortsTab(root: AccessibilityNodeInfo): Boolean {
        val nodes = root.findAccessibilityNodeInfosByText("Shorts") ?: return false
        return nodes.any { it.isSelected }
    }

    private fun inspectSettingsTamper(pkg: String, root: AccessibilityNodeInfo) {
        val app = SafeNetApplication.instance
        val lockMgr = app.strictLockManager

        if (!lockMgr.isAntiUninstallEnabled && !lockMgr.isHardLockoutActive()) return
        if (lockMgr.isTemporarySettingsUnlocked() && !lockMgr.isHardLockoutActive()) return
        // Allow initial Device Admin activation prompt only while Device Admin is not yet active
        if (!app.dpcManager.isAdminActive() && lockMgr.isWithinDeviceAdminActivationWindow()) return
        // Allow 4s grace window immediately after user enables Accessibility Service
        if (System.currentTimeMillis() - serviceConnectedAtMs < 4000L) return

        val texts = mutableListOf<String>()
        collectNodeTexts(root, texts, depth = 0, maxNodes = 220)
        // Native C++ depth-unlimited fallback lookups for deep OEM Settings trees (e.g. Vivo/OriginUI App Info)
        listOf("SafeNet", "Uninstall", "Force stop", "Deactivate", "Turn off", "Clear data")
            .forEach { query ->
                try {
                    root.findAccessibilityNodeInfosByText(query)?.forEach { node ->
                        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { texts.add(it) }
                        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { texts.add(it) }
                    }
                } catch (_: Exception) {}
            }
        val joinedLower = texts.joinToString(" ").lowercase()

        val now = System.currentTimeMillis()
        val hasRecentContext = (now - lastSafeNetContextSeenMs) <= SAFENET_CONTEXT_WINDOW_MS
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = pkg,
            joinedLowerText = joinedLower,
            packageName = packageName,
            hasRecentSafeNetContext = hasRecentContext
        )

        if (verdict.mentionsSafeNet) {
            lastSafeNetContextSeenMs = now
        }

        if (verdict.shouldBlock) {
            if (now - lastBlockedTimestamp < BLOCK_COOLDOWN_MS) return
            lastBlockedTimestamp = now

            performGlobalAction(GLOBAL_ACTION_HOME)

            serviceScope.launch {
                try {
                    app.databaseHelper.recordSecurityEvent(
                        SecurityEvent(
                            timestamp = now,
                            severity = "WARNING",
                            eventType = "ANTI_UNINSTALL_TAMPER_BLOCKED",
                            description = "Blocked attempt to modify or uninstall SafeNet in $pkg"
                        )
                    )
                } catch (_: Exception) {}
            }

            launchBlockedScreen(
                blockedTarget = "System Settings ($pkg)",
                reason = if (lockMgr.isHardLockoutActive()) {
                    "Strict Lock / Risk Hours active. SafeNet settings & uninstall are strictly locked."
                } else {
                    "Anti-Uninstall Protection is active. Unlock Settings for 60s inside SafeNet using your Security PIN."
                },
                categoryLabel = "Anti-Uninstall & Tamper Shield"
            )
        }
    }

    private fun triggerNsfwBlock(target: String, reason: String, categoryLabel: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockedTimestamp < BLOCK_COOLDOWN_MS) return
        lastBlockedTimestamp = now

        val app = SafeNetApplication.instance
        app.strictLockManager.incrementAccessibilityBlocksCount()
        SafeNetVpnService.filterEngine.totalQueriesBlocked.incrementAndGet()
        SafeNetVpnService.filterEngine.adultQueriesBlocked.incrementAndGet()

        serviceScope.launch {
            try {
                app.databaseHelper.recordBlockEvent(
                    BlockEvent(
                        timestamp = now,
                        domain = target,
                        category = DomainCategory.PORNOGRAPHY,
                        actionTaken = "ACCESSIBILITY_BLOCK"
                    )
                )
            } catch (_: Exception) {}
        }

        performGlobalAction(GLOBAL_ACTION_BACK)
        launchBlockedScreen(target, reason, categoryLabel)
    }

    private fun launchBlockedScreen(blockedTarget: String, reason: String, categoryLabel: String) {
        val intent = Intent(this, BlockedActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(BlockedActivity.EXTRA_BLOCKED_TARGET, blockedTarget)
            putExtra(BlockedActivity.EXTRA_BLOCKED_REASON, reason)
            putExtra(BlockedActivity.EXTRA_CATEGORY_LABEL, categoryLabel)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("SafeNetAccessibility", "Failed to launch BlockedActivity: ${e.message}")
        }
    }

    private fun collectBrowserCandidateTexts(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        depth: Int
    ) {
        if (node == null || depth > 8 || out.size >= 30) return
        val className = node.className?.toString() ?: ""
        val text = node.text?.toString()
        if (!text.isNullOrBlank() && text.length >= 3) {
            if (className.contains("EditText") ||
                text.startsWith("http://", ignoreCase = true) ||
                text.startsWith("https://", ignoreCase = true) ||
                node.isFocused
            ) {
                out.add(text)
            }
        }
        val contentDesc = node.contentDescription?.toString()
        if (!contentDesc.isNullOrBlank() && contentDesc.startsWith("http", ignoreCase = true)) {
            out.add(contentDesc)
        }
        for (i in 0 until node.childCount) {
            collectBrowserCandidateTexts(node.getChild(i), out, depth + 1)
        }
    }

    private fun collectNodeTexts(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        depth: Int,
        maxNodes: Int
    ) {
        if (node == null || depth > 28 || out.size >= maxNodes) return
        node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
        for (i in 0 until node.childCount) {
            collectNodeTexts(node.getChild(i), out, depth + 1, maxNodes)
        }
    }
}
