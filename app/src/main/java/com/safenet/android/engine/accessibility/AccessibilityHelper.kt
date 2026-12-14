package com.safenet.android.engine.accessibility

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils

object AccessibilityHelper {

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, SafeNetAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentNameString = splitter.next()
            val enabledService = ComponentName.unflattenFromString(componentNameString)
            if (enabledService != null && enabledService == expectedComponent) {
                return true
            }
        }
        return false
    }

    fun createOpenAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }
}

object TamperDetectionPolicy {
    val SETTINGS_PACKAGES = setOf(
        "com.android.settings",
        "com.miui.securitycenter",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.vivo.imanager",
        "com.vivo.safecenter",
        "com.iqoo.secure",
        "com.huawei.systemmanager",
        "com.android.vending",
        "com.vivo.appstore"
    )

    val INSTALLER_PACKAGES = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.vivo.packageinstaller"
    )

    val LAUNCHER_PACKAGES = setOf(
        "com.android.launcher3",
        "com.vivo.simplelauncher",
        "com.bbk.launcher2",
        "com.miui.home",
        "com.oppo.launcher",
        "com.sec.android.app.launcher",
        "com.oneplus.launcher",
        "com.google.android.apps.nexuslauncher"
    )

    private val DANGEROUS_SETTINGS_TERMS = listOf(
        "uninstall",
        "force stop",
        "clear storage",
        "clear data",
        "deactivate",
        "disconnect",
        "forget vpn",
        "turn off",
        "use safenet",
        "deactivate device admin",
        "remove device admin",
        "remove admin",
        "remove app",
        "delete app"
    )

    private val INSTALLER_UNINSTALL_TERMS = listOf(
        "uninstall",
        "remove",
        "delete"
    )

    private val LAUNCHER_UNINSTALL_CONFIRM_TERMS = listOf(
        "do you want to uninstall",
        "uninstall this app",
        "uninstall safenet",
        "uninstall?",
        "delete safenet"
    )

    data class Evaluation(
        val mentionsSafeNet: Boolean,
        val shouldBlock: Boolean
    )

    fun shouldMonitorPackage(pkg: String): Boolean {
        return SETTINGS_PACKAGES.contains(pkg) ||
            INSTALLER_PACKAGES.contains(pkg) ||
            LAUNCHER_PACKAGES.contains(pkg)
    }

    fun evaluate(
        pkg: String,
        joinedLowerText: String,
        packageName: String,
        hasRecentSafeNetContext: Boolean
    ): Evaluation {
        val mentionsSafeNet = joinedLowerText.contains("safenet") || joinedLowerText.contains(packageName)

        // Allow Android's Device Admin activation prompt cleanly (never confuse activate with deactivate)
        val isDeactivating = joinedLowerText.contains("deactivate") ||
            joinedLowerText.contains("turn off") ||
            joinedLowerText.contains("remove active") ||
            joinedLowerText.contains("remove this device admin")
        val isActivatingDeviceAdmin = !isDeactivating && (
            joinedLowerText.contains("activate this device admin") ||
                joinedLowerText.contains("activate device admin") ||
                joinedLowerText.contains("enables system protection")
            )
        if (isActivatingDeviceAdmin) {
            return Evaluation(mentionsSafeNet = mentionsSafeNet, shouldBlock = false)
        }

        val shouldBlock = when {
            INSTALLER_PACKAGES.contains(pkg) ->
                (mentionsSafeNet || hasRecentSafeNetContext) &&
                    INSTALLER_UNINSTALL_TERMS.any { joinedLowerText.contains(it) }

            LAUNCHER_PACKAGES.contains(pkg) ->
                (mentionsSafeNet || hasRecentSafeNetContext) &&
                    LAUNCHER_UNINSTALL_CONFIRM_TERMS.any { joinedLowerText.contains(it) }

            SETTINGS_PACKAGES.contains(pkg) ->
                mentionsSafeNet && DANGEROUS_SETTINGS_TERMS.any { joinedLowerText.contains(it) }

            else -> false
        }

        return Evaluation(mentionsSafeNet = mentionsSafeNet, shouldBlock = shouldBlock)
    }
}
