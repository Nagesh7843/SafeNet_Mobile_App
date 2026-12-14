package com.safenet.android.engine.accessibility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TamperDetectionPolicyTest {

    private val pkgName = "com.safenet.android"

    @Test
    fun `package installer uninstall with safenet text is blocked`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.google.android.packageinstaller",
            joinedLowerText = "safenet do you want to uninstall this app? cancel uninstall",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertTrue(verdict.mentionsSafeNet)
        assertTrue(verdict.shouldBlock)
    }

    @Test
    fun `package installer generic uninstall dialog uses recent safenet context`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.google.android.packageinstaller",
            joinedLowerText = "do you want to uninstall this app? cancel ok",
            packageName = pkgName,
            hasRecentSafeNetContext = true
        )
        assertFalse(verdict.mentionsSafeNet)
        assertTrue(verdict.shouldBlock)
    }

    @Test
    fun `package installer for unrelated app without recent safenet context is allowed`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.google.android.packageinstaller",
            joinedLowerText = "calculator do you want to uninstall this app?",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertFalse(verdict.shouldBlock)
    }

    @Test
    fun `launcher normal home screen does not false trigger`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.android.launcher3",
            joinedLowerText = "safenet whatsapp settings messages camera",
            packageName = pkgName,
            hasRecentSafeNetContext = true
        )
        assertTrue(verdict.mentionsSafeNet)
        assertFalse(verdict.shouldBlock)
    }

    @Test
    fun `launcher uninstall confirmation triggers block`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.android.launcher3",
            joinedLowerText = "uninstall safenet? do you want to uninstall this app?",
            packageName = pkgName,
            hasRecentSafeNetContext = true
        )
        assertTrue(verdict.shouldBlock)
    }

    @Test
    fun `vivo settings device admin deactivation triggers block`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.vivo.safecenter",
            joinedLowerText = "device admin app safenet deactivate this device admin app",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertTrue(verdict.shouldBlock)
    }

    @Test
    fun `app info settings screen for safenet triggers immediate block`() {
        val verdict = TamperDetectionPolicy.evaluate(
            pkg = "com.android.settings",
            joinedLowerText = "app info safenet open uninstall force stop storage",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertTrue(verdict.mentionsSafeNet)
        assertTrue(verdict.shouldBlock)
    }

    @Test
    fun `activating device admin screen is allowed while deactivating is blocked`() {
        val activateVerdict = TamperDetectionPolicy.evaluate(
            pkg = "com.android.settings",
            joinedLowerText = "activate device admin app? safenet enables system protection against unauthorized app removal. cancel activate this device admin app",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertFalse(activateVerdict.shouldBlock)

        val deactivateVerdict = TamperDetectionPolicy.evaluate(
            pkg = "com.android.settings",
            joinedLowerText = "device admin app safenet deactivate this device admin app",
            packageName = pkgName,
            hasRecentSafeNetContext = false
        )
        assertTrue(deactivateVerdict.shouldBlock)
    }
}
