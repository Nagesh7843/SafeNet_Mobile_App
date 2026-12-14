package com.safenet.android.core.lock

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.provider.Settings
import com.safenet.android.core.meditation.MindResetPolicy
import com.safenet.android.core.meditation.MindResetTimerSnapshot
import com.safenet.android.core.meditation.MindResetTimerState
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Manages SafeNet Strict Lock Modes, Scheduled Risk Hours (Storm Mode),
 * Anti-Uninstall state, Temporary Settings Unlock window, and Clean Streak tracking.
 */
object StrictLockPolicy {
    /**
     * Checks whether [currentHour] (0..23) falls inside [startHour]..[endHour].
     * Supports both overnight ranges (e.g. 22 to 7) and same-day ranges (e.g. 9 to 17).
     */
    fun isWithinRiskHours(currentHour: Int, startHour: Int, endHour: Int): Boolean {
        val h = ((currentHour % 24) + 24) % 24
        val s = ((startHour % 24) + 24) % 24
        val e = ((endHour % 24) + 24) % 24
        if (s == e) return true // 24-hour coverage
        return if (s < e) {
            h in s until e
        } else {
            h >= s || h < e
        }
    }

    fun calculateCleanDays(streakStartMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (streakStartMs <= 0L || nowMs <= streakStartMs) return 0
        return TimeUnit.MILLISECONDS.toDays(nowMs - streakStartMs).toInt()
    }

    fun calculateCleanHoursRemainder(streakStartMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (streakStartMs <= 0L || nowMs <= streakStartMs) return 0
        val totalHours = TimeUnit.MILLISECONDS.toHours(nowMs - streakStartMs)
        return (totalHours % 24).toInt()
    }

    const val DEACTIVATION_COOLDOWN_MS = 10L * 60L * 1000L // 10 minutes (600 seconds)
    const val DEACTIVATION_READY_WINDOW_MS = 2L * 60L * 1000L // 2 minutes window after cooldown finishes

    fun computeCooldownRemainingSeconds(cooldownStartedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Int {
        if (cooldownStartedAtMs <= 0L) return (DEACTIVATION_COOLDOWN_MS / 1000L).toInt()
        val elapsed = nowMs - cooldownStartedAtMs
        val remainingMs = DEACTIVATION_COOLDOWN_MS - elapsed
        return if (remainingMs > 0L) ((remainingMs + 999L) / 1000L).toInt() else 0
    }

    fun isCooldownWindowExpired(cooldownStartedAtMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (cooldownStartedAtMs <= 0L) return true
        return (nowMs - cooldownStartedAtMs) > (DEACTIVATION_COOLDOWN_MS + DEACTIVATION_READY_WINDOW_MS)
    }

    fun formatCountdownMmSs(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return String.format("%02d:%02d", mins, secs)
    }
}

class StrictLockManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "safenet_nsfw_guard_prefs"
        private const val KEY_KEYWORD_BLOCKING = "keyword_blocking_enabled"
        private const val KEY_SOCIAL_NSFW_BLOCKING = "social_nsfw_blocking_enabled"
        private const val KEY_SHORTS_REELS_BLOCKING = "shorts_reels_blocking_enabled"
        private const val KEY_ANTI_UNINSTALL = "anti_uninstall_enabled"
        private const val KEY_STRICT_LOCK_MODE = "strict_lock_mode"
        private const val KEY_RISK_HOURS_ENABLED = "risk_hours_enabled"
        private const val KEY_RISK_START_HOUR = "risk_start_hour"
        private const val KEY_RISK_END_HOUR = "risk_end_hour"
        private const val KEY_STREAK_START_MS = "streak_start_ms"
        private const val KEY_LONGEST_STREAK_DAYS = "longest_streak_days"
        private const val KEY_ACCESSIBILITY_BLOCKS = "accessibility_blocks_count"
        private const val KEY_CUSTOM_KEYWORDS = "custom_keywords_set"
        private const val KEY_TEMP_UNLOCK_UNTIL_MS = "temp_unlock_until_ms"
        private const val KEY_ADMIN_ACTIVATION_WINDOW_UNTIL_MS = "admin_activation_window_until_ms"
        private const val KEY_COOLDOWN_STARTED_AT_MS = "deactivation_cooldown_started_at_ms"
        private const val KEY_UPSTREAM_PROVIDER = "upstream_dns_provider"
        private const val KEY_CUSTOM_UPSTREAM_IP = "custom_upstream_ip"
        private const val KEY_ENFORCE_SAFESEARCH = "enforce_safesearch"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_PROTECTION_DESIRED = "protection_desired"
        private const val KEY_BOOKMARKED_QUOTES = "bookmarked_quote_numbers"
        private const val KEY_MIND_RESET_ACTIVE = "mind_reset_active"
        private const val KEY_MIND_RESET_WALL_START_MS = "mind_reset_wall_start_ms"
        private const val KEY_MIND_RESET_WALL_DEADLINE_MS = "mind_reset_wall_deadline_ms"
        private const val KEY_MIND_RESET_MONO_START_MS = "mind_reset_mono_start_ms"
        private const val KEY_MIND_RESET_MONO_DEADLINE_MS = "mind_reset_mono_deadline_ms"
        private const val KEY_MIND_RESET_BOOT_COUNT = "mind_reset_boot_count"
    }

    init {
        if (prefs.getLong(KEY_STREAK_START_MS, 0L) == 0L) {
            prefs.edit().putLong(KEY_STREAK_START_MS, System.currentTimeMillis()).apply()
        }
    }

    var isKeywordBlockingEnabled: Boolean
        get() = prefs.getBoolean(KEY_KEYWORD_BLOCKING, true)
        set(value) = prefs.edit().putBoolean(KEY_KEYWORD_BLOCKING, value).apply()

    var isSocialNsfwBlockingEnabled: Boolean
        get() = prefs.getBoolean(KEY_SOCIAL_NSFW_BLOCKING, true)
        set(value) = prefs.edit().putBoolean(KEY_SOCIAL_NSFW_BLOCKING, value).apply()

    var isShortsReelsBlockingEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHORTS_REELS_BLOCKING, false)
        set(value) = prefs.edit().putBoolean(KEY_SHORTS_REELS_BLOCKING, value).apply()

    var isAntiUninstallEnabled: Boolean
        get() = prefs.getBoolean(KEY_ANTI_UNINSTALL, true)
        set(value) = prefs.edit().putBoolean(KEY_ANTI_UNINSTALL, value).apply()

    var isStrictLockModeEnabled: Boolean
        get() = prefs.getBoolean(KEY_STRICT_LOCK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_STRICT_LOCK_MODE, value).apply()

    var isRiskHoursEnabled: Boolean
        get() = prefs.getBoolean(KEY_RISK_HOURS_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_RISK_HOURS_ENABLED, value).apply()

    var riskStartHour: Int
        get() = prefs.getInt(KEY_RISK_START_HOUR, 22)
        set(value) = prefs.edit().putInt(KEY_RISK_START_HOUR, value.coerceIn(0, 23)).apply()

    var riskEndHour: Int
        get() = prefs.getInt(KEY_RISK_END_HOUR, 7)
        set(value) = prefs.edit().putInt(KEY_RISK_END_HOUR, value.coerceIn(0, 23)).apply()

    fun isCurrentlyInRiskHours(): Boolean {
        if (!isRiskHoursEnabled) return false
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return StrictLockPolicy.isWithinRiskHours(currentHour, riskStartHour, riskEndHour)
    }

    /**
     * Returns true when Storm Mode (Risk Hours) or Permanent Strict Lock is currently enforcing a hard lockout.
     */
    fun isHardLockoutActive(): Boolean {
        return isStrictLockModeEnabled || isCurrentlyInRiskHours()
    }

    fun getStreakStartMs(): Long = prefs.getLong(KEY_STREAK_START_MS, System.currentTimeMillis())

    fun getCleanDays(): Int {
        val days = StrictLockPolicy.calculateCleanDays(getStreakStartMs())
        val longest = prefs.getInt(KEY_LONGEST_STREAK_DAYS, 0)
        if (days > longest) {
            prefs.edit().putInt(KEY_LONGEST_STREAK_DAYS, days).apply()
        }
        return days
    }

    fun getCleanHoursRemainder(): Int = StrictLockPolicy.calculateCleanHoursRemainder(getStreakStartMs())

    fun getLongestStreakDays(): Int {
        val current = getCleanDays()
        return maxOf(current, prefs.getInt(KEY_LONGEST_STREAK_DAYS, 0))
    }

    fun resetStreak() {
        val current = getCleanDays()
        val longest = maxOf(current, prefs.getInt(KEY_LONGEST_STREAK_DAYS, 0))
        prefs.edit()
            .putInt(KEY_LONGEST_STREAK_DAYS, longest)
            .putLong(KEY_STREAK_START_MS, System.currentTimeMillis())
            .apply()
    }

    fun getAccessibilityBlocksCount(): Long = prefs.getLong(KEY_ACCESSIBILITY_BLOCKS, 0L)

    fun incrementAccessibilityBlocksCount(): Long {
        val next = getAccessibilityBlocksCount() + 1L
        prefs.edit().putLong(KEY_ACCESSIBILITY_BLOCKS, next).apply()
        return next
    }

    fun getSavedCustomKeywords(): Set<String> {
        return prefs.getStringSet(KEY_CUSTOM_KEYWORDS, emptySet()) ?: emptySet()
    }

    fun saveCustomKeywords(keywords: Collection<String>) {
        prefs.edit().putStringSet(KEY_CUSTOM_KEYWORDS, keywords.map { it.trim().lowercase() }.toSet()).apply()
    }

    fun grantTemporarySettingsUnlock(durationMs: Long = 60_000L) {
        prefs.edit().putLong(KEY_TEMP_UNLOCK_UNTIL_MS, System.currentTimeMillis() + durationMs).apply()
    }

    fun clearTemporarySettingsUnlock() {
        prefs.edit().remove(KEY_TEMP_UNLOCK_UNTIL_MS).apply()
    }

    fun isTemporarySettingsUnlocked(): Boolean {
        return System.currentTimeMillis() < prefs.getLong(KEY_TEMP_UNLOCK_UNTIL_MS, 0L)
    }

    fun grantDeviceAdminActivationWindow(durationMs: Long = 30_000L) {
        prefs.edit().putLong(KEY_ADMIN_ACTIVATION_WINDOW_UNTIL_MS, System.currentTimeMillis() + durationMs).apply()
    }

    fun isWithinDeviceAdminActivationWindow(): Boolean {
        return System.currentTimeMillis() < prefs.getLong(KEY_ADMIN_ACTIVATION_WINDOW_UNTIL_MS, 0L)
    }

    fun getRemainingUnlockSeconds(): Int {
        val diff = prefs.getLong(KEY_TEMP_UNLOCK_UNTIL_MS, 0L) - System.currentTimeMillis()
        return if (diff > 0) ((diff + 999) / 1000).toInt() else 0
    }

    /**
     * Starts or resumes the persisted 10-minute (600s) cooling-off timer before deactivation.
     * Returns remaining seconds (600 down to 0).
     */
    fun startOrGetDeactivationCooldownSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        var startedAt = prefs.getLong(KEY_COOLDOWN_STARTED_AT_MS, 0L)
        if (startedAt <= 0L || StrictLockPolicy.isCooldownWindowExpired(startedAt, nowMs)) {
            startedAt = nowMs
            prefs.edit().putLong(KEY_COOLDOWN_STARTED_AT_MS, startedAt).apply()
        }
        return StrictLockPolicy.computeCooldownRemainingSeconds(startedAt, nowMs)
    }

    fun clearDeactivationCooldown() {
        prefs.edit().remove(KEY_COOLDOWN_STARTED_AT_MS).apply()
    }

    var upstreamProviderName: String
        get() = prefs.getString(KEY_UPSTREAM_PROVIDER, "CLOUDFLARE_FAMILY") ?: "CLOUDFLARE_FAMILY"
        set(value) = prefs.edit().putString(KEY_UPSTREAM_PROVIDER, value).apply()

    var customUpstreamIp: String
        get() = prefs.getString(KEY_CUSTOM_UPSTREAM_IP, "1.1.1.3") ?: "1.1.1.3"
        set(value) = prefs.edit().putString(KEY_CUSTOM_UPSTREAM_IP, value).apply()

    var isSafeSearchEnforced: Boolean
        get() = prefs.getBoolean(KEY_ENFORCE_SAFESEARCH, true)
        set(value) = prefs.edit().putBoolean(KEY_ENFORCE_SAFESEARCH, value).apply()

    var appearanceMode: String
        get() = prefs.getString(KEY_APPEARANCE_MODE, "LIGHT") ?: "LIGHT"
        set(value) = prefs.edit().putString(KEY_APPEARANCE_MODE, value).apply()

    var isProtectionDesired: Boolean
        get() = prefs.getBoolean(KEY_PROTECTION_DESIRED, false)
        set(value) = prefs.edit().putBoolean(KEY_PROTECTION_DESIRED, value).apply()

    fun getBookmarkedQuoteNumbers(): Set<Int> {
        val raw = prefs.getStringSet(KEY_BOOKMARKED_QUOTES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun isQuoteBookmarked(number: Int): Boolean {
        return getBookmarkedQuoteNumbers().contains(number)
    }

    fun toggleBookmarkedQuote(number: Int): Boolean {
        val current = getBookmarkedQuoteNumbers().toMutableSet()
        val added = if (current.contains(number)) {
            current.remove(number)
            false
        } else {
            current.add(number)
            true
        }
        prefs.edit().putStringSet(KEY_BOOKMARKED_QUOTES, current.map { it.toString() }.toSet()).apply()
        return added
    }

    fun startMindResetSession(
        wallNowMs: Long = System.currentTimeMillis(),
        monotonicNowMs: Long = SystemClock.elapsedRealtime(),
        bootCount: Int = readBootCount()
    ): MindResetTimerState {
        // Re-entrancy guard: keep original deadline if a 15m Mind Reset is already running
        val existing = getMindResetSnapshot(wallNowMs, monotonicNowMs, bootCount)
        if (existing.isSessionActive && !existing.isCompleted) {
            return getMindResetTimerState()
        }
        val state = MindResetPolicy.createTimerState(wallNowMs, monotonicNowMs, bootCount)
        prefs.edit()
            .putBoolean(KEY_MIND_RESET_ACTIVE, true)
            .putLong(KEY_MIND_RESET_WALL_START_MS, state.wallStartMs)
            .putLong(KEY_MIND_RESET_WALL_DEADLINE_MS, state.wallDeadlineMs)
            .putLong(KEY_MIND_RESET_MONO_START_MS, state.monotonicStartMs)
            .putLong(KEY_MIND_RESET_MONO_DEADLINE_MS, state.monotonicDeadlineMs)
            .putInt(KEY_MIND_RESET_BOOT_COUNT, state.bootCountAtStart)
            .apply()
        return state
    }

    fun getMindResetTimerState(): MindResetTimerState {
        return MindResetTimerState(
            isActive = prefs.getBoolean(KEY_MIND_RESET_ACTIVE, false),
            wallStartMs = prefs.getLong(KEY_MIND_RESET_WALL_START_MS, 0L),
            wallDeadlineMs = prefs.getLong(KEY_MIND_RESET_WALL_DEADLINE_MS, 0L),
            monotonicStartMs = prefs.getLong(KEY_MIND_RESET_MONO_START_MS, 0L),
            monotonicDeadlineMs = prefs.getLong(KEY_MIND_RESET_MONO_DEADLINE_MS, 0L),
            bootCountAtStart = prefs.getInt(KEY_MIND_RESET_BOOT_COUNT, -1)
        )
    }

    fun getMindResetSnapshot(
        wallNowMs: Long = System.currentTimeMillis(),
        monotonicNowMs: Long = SystemClock.elapsedRealtime(),
        bootCount: Int = readBootCount()
    ): MindResetTimerSnapshot {
        val state = getMindResetTimerState()
        return MindResetPolicy.evaluateTimer(
            state = state,
            wallNowMs = wallNowMs,
            monotonicNowMs = monotonicNowMs,
            currentBootCount = bootCount
        )
    }

    fun isMindResetInProgress(): Boolean {
        val snap = getMindResetSnapshot()
        return snap.isSessionActive
    }

    /**
     * Dismisses the full-screen Mind Reset view ONLY after the 15-minute cooldown has finished.
     * Never disables SafeNet protection.
     */
    fun dismissCompletedMindResetSession(): Boolean {
        val snap = getMindResetSnapshot()
        if (!snap.isCompleted) return false
        prefs.edit()
            .putBoolean(KEY_MIND_RESET_ACTIVE, false)
            .remove(KEY_MIND_RESET_WALL_START_MS)
            .remove(KEY_MIND_RESET_WALL_DEADLINE_MS)
            .remove(KEY_MIND_RESET_MONO_START_MS)
            .remove(KEY_MIND_RESET_MONO_DEADLINE_MS)
            .remove(KEY_MIND_RESET_BOOT_COUNT)
            .apply()
        return true
    }

    private fun readBootCount(): Int {
        return try {
            Settings.Global.getInt(appContext.contentResolver, Settings.Global.BOOT_COUNT, -1)
        } catch (_: Exception) {
            -1
        }
    }
}
