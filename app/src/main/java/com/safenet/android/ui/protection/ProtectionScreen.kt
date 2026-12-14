package com.safenet.android.ui.protection

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.safenet.android.SafeNetApplication
import com.safenet.android.core.streak.SecurityEventTypes
import com.safenet.android.core.vpn.AlwaysOnVpnHelper
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.domain.model.SecurityEvent
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.meditation.GoalsNarrationCard
import com.safenet.android.ui.theme.*

@Composable
fun ProtectionScreen(
    onStartMindReset: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val app = SafeNetApplication.instance
    val dpcManager = app.dpcManager
    val browserManager = app.browserPolicyManager
    val lockManager = app.strictLockManager
    val nsfwEngine = app.nsfwKeywordEngine
    val filterEngine = SafeNetVpnService.filterEngine
    val p = SafeNetColors.current

    var isLockdown by remember { mutableStateOf(dpcManager.isAlwaysOnLockdownEnabled()) }
    var isAdminActive by remember { mutableStateOf(dpcManager.isAdminActive()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAdminActive = dpcManager.isAdminActive()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var safeSearchEnabled by remember { mutableStateOf(filterEngine.enforceSafeSearch) }
    var isChromeRestricted by remember { mutableStateOf(browserManager.isChromeIncognitoRestricted()) }
    var browsers by remember { mutableStateOf(browserManager.getInstalledBrowsers()) }
    var showBrowsersDialog by remember { mutableStateOf(false) }

    var keywordBlockingEnabled by remember { mutableStateOf(lockManager.isKeywordBlockingEnabled) }
    var socialNsfwEnabled by remember { mutableStateOf(lockManager.isSocialNsfwBlockingEnabled) }
    var shortsReelsEnabled by remember { mutableStateOf(lockManager.isShortsReelsBlockingEnabled) }
    var antiUninstallEnabled by remember { mutableStateOf(lockManager.isAntiUninstallEnabled) }
    var strictLockMode by remember { mutableStateOf(lockManager.isStrictLockModeEnabled) }
    var riskHoursEnabled by remember { mutableStateOf(lockManager.isRiskHoursEnabled) }
    var riskStartHour by remember { mutableStateOf(lockManager.riskStartHour) }
    var riskEndHour by remember { mutableStateOf(lockManager.riskEndHour) }
    var personalGoals by remember { mutableStateOf(app.databaseHelper.getPersonalGoals()) }
    var isEditingGoals by remember { mutableStateOf(false) }

    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun guardWeakeningAction(action: () -> Unit) {
        if (lockManager.isHardLockoutActive() && !app.databaseHelper.hasSecurityPasscode()) {
            try {
                app.databaseHelper.recordSecurityEvent(
                    SecurityEvent(
                        timestamp = System.currentTimeMillis(),
                        severity = "WARNING",
                        eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                        description = "Blocked weakening attempt during Strict Lock / Risk Hours"
                    )
                )
            } catch (_: Exception) {}
            Toast.makeText(
                context,
                "Locked by Strict Lock / Risk Hours (${riskStartHour}:00 - ${riskEndHour}:00).",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        if (app.databaseHelper.hasSecurityPasscode()) {
            pinInput = ""
            pinError = null
            pendingPinAction = action
        } else {
            action()
        }
    }

    val categoryStates = remember {
        mutableStateMapOf<DomainCategory, Boolean>().apply {
            for (cat in DomainCategory.values()) {
                this[cat] = filterEngine.isCategoryEnabled(cat)
            }
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 68.dp
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = topInset, bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidSectionHeader("NSFW & TAMPER GUARD")
            LiquidGlassCard {
                GlassSwitchRow(
                    title = "Browser Keyword Blocker",
                    subtitle = "Blocks explicit URLs and search queries",
                    checked = keywordBlockingEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            keywordBlockingEnabled = true
                            lockManager.isKeywordBlockingEnabled = true
                            nsfwEngine.keywordBlockingEnabled = true
                        } else {
                            guardWeakeningAction {
                                keywordBlockingEnabled = false
                                lockManager.isKeywordBlockingEnabled = false
                                nsfwEngine.keywordBlockingEnabled = false
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "Social & Reddit NSFW",
                    subtitle = "Blocks adult subreddits and links",
                    checked = socialNsfwEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            socialNsfwEnabled = true
                            lockManager.isSocialNsfwBlockingEnabled = true
                            nsfwEngine.socialNsfwBlockingEnabled = true
                        } else {
                            guardWeakeningAction {
                                socialNsfwEnabled = false
                                lockManager.isSocialNsfwBlockingEnabled = false
                                nsfwEngine.socialNsfwBlockingEnabled = false
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "Shorts, Reels & TikTok",
                    subtitle = "Blocks short-form video feeds",
                    checked = shortsReelsEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            shortsReelsEnabled = true
                            lockManager.isShortsReelsBlockingEnabled = true
                            nsfwEngine.shortsReelsBlockingEnabled = true
                        } else {
                            guardWeakeningAction {
                                shortsReelsEnabled = false
                                lockManager.isShortsReelsBlockingEnabled = false
                                nsfwEngine.shortsReelsBlockingEnabled = false
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "Anti-Uninstall Lock",
                    subtitle = if (isAdminActive) {
                        "Device Admin active — direct uninstall blocked"
                    } else {
                        "Blocks uninstall, Force Stop, and Clear Data (Activates Device Admin)"
                    },
                    checked = antiUninstallEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            antiUninstallEnabled = true
                            lockManager.isAntiUninstallEnabled = true
                            if (!dpcManager.isAdminActive()) {
                                try {
                                    lockManager.grantDeviceAdminActivationWindow()
                                    context.startActivity(dpcManager.createAddDeviceAdminIntent())
                                } catch (_: Exception) {}
                            }
                        } else {
                            guardWeakeningAction {
                                antiUninstallEnabled = false
                                lockManager.isAntiUninstallEnabled = false
                                Toast.makeText(
                                    context,
                                    "Permanent protection keeps Device Admin active",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                )
            }
        }

        item {
            LiquidSectionHeader("LOCK MODES")
            LiquidGlassCard {
                GlassSwitchRow(
                    title = "Strict Lock Mode",
                    subtitle = "Prevents disabling without PIN",
                    checked = strictLockMode,
                    onCheckedChange = { enable ->
                        if (enable) {
                            strictLockMode = true
                            lockManager.isStrictLockModeEnabled = true
                            try {
                                app.databaseHelper.recordSecurityEvent(
                                    SecurityEvent(
                                        timestamp = System.currentTimeMillis(),
                                        severity = "INFO",
                                        eventType = SecurityEventTypes.PROTECTION_ENABLED,
                                        description = "Strict Lock Mode enabled"
                                    )
                                )
                            } catch (_: Exception) {}
                        } else {
                            guardWeakeningAction {
                                try {
                                    app.databaseHelper.recordSecurityEvent(
                                        SecurityEvent(
                                            timestamp = System.currentTimeMillis(),
                                            severity = "WARNING",
                                            eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                                            description = "Verified PIN to turn off Lock Mode — starting 15m Mind Reset"
                                        )
                                    )
                                } catch (_: Exception) {}
                                onStartMindReset()
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "Storm Mode (Risk Hours)",
                    subtitle = "Active ${riskStartHour}:00 – ${riskEndHour}:00",
                    checked = riskHoursEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            riskHoursEnabled = true
                            lockManager.isRiskHoursEnabled = true
                        } else {
                            guardWeakeningAction {
                                try {
                                    app.databaseHelper.recordSecurityEvent(
                                        SecurityEvent(
                                            timestamp = System.currentTimeMillis(),
                                            severity = "WARNING",
                                            eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                                            description = "Verified PIN to turn off Risk Hours — starting 15m Mind Reset"
                                        )
                                    )
                                } catch (_: Exception) {}
                                onStartMindReset()
                            }
                        }
                    }
                )

                if (riskHoursEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple("22–07", 22, 7),
                            Triple("21–08", 21, 8),
                            Triple("24h", 0, 0)
                        ).forEach { (label, s, e) ->
                            val selected = riskStartHour == s && riskEndHour == e
                            LiquidPressSurface(
                                onClick = {
                                    if (!lockManager.isCurrentlyInRiskHours() || app.databaseHelper.hasSecurityPasscode()) {
                                        guardWeakeningAction {
                                            riskStartHour = s
                                            riskEndHour = e
                                            lockManager.riskStartHour = s
                                            lockManager.riskEndHour = e
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                containerColor = if (selected) p.accentBlueSoft else p.nestedSurface,
                                borderColor = if (selected) p.accentBlue else null
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) p.accentBlue else p.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            LiquidSectionHeader("SYSTEM & BROWSERS")
            LiquidGlassCard {
                if (dpcManager.isDeviceOwner()) {
                    GlassSwitchRow(
                        title = "Always-On VPN Lockdown",
                        subtitle = "Enforced via Device Owner",
                        checked = isLockdown,
                        onCheckedChange = { enable ->
                            dpcManager.setAlwaysOnVpn(enable)
                            isLockdown = dpcManager.isAlwaysOnLockdownEnabled()
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                try {
                                    context.startActivity(AlwaysOnVpnHelper.createOpenVpnSettingsIntent())
                                    Toast.makeText(
                                        context,
                                        "Tap the gear icon next to SafeNet -> Always-on VPN",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Open Settings -> Network -> VPN", Toast.LENGTH_LONG).show()
                                }
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Always-On VPN Lockdown", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Tap to configure in Android VPN Settings", color = p.textSecondary, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Open",
                            color = p.accentBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "SafeSearch Enforcement",
                    subtitle = "Google, Bing, YouTube, DuckDuckGo",
                    checked = safeSearchEnabled,
                    onCheckedChange = { enable ->
                        if (enable) {
                            safeSearchEnabled = true
                            filterEngine.enforceSafeSearch = true
                            lockManager.isSafeSearchEnforced = true
                        } else {
                            guardWeakeningAction {
                                safeSearchEnabled = false
                                filterEngine.enforceSafeSearch = false
                                lockManager.isSafeSearchEnforced = false
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                GlassSwitchRow(
                    title = "Chrome Incognito Lock",
                    subtitle = if (dpcManager.isDeviceOwner()) {
                        if (isChromeRestricted) "Disabled" else "Allowed"
                    } else {
                        "Requires Device Owner"
                    },
                    checked = isChromeRestricted,
                    enabled = dpcManager.isDeviceOwner(),
                    onCheckedChange = { disable ->
                        if (dpcManager.isDeviceOwner()) {
                            browserManager.enforceChromeIncognitoRestriction(disable)
                            isChromeRestricted = browserManager.isChromeIncognitoRestricted()
                            browsers = browserManager.getInstalledBrowsers()
                        }
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            browsers = browserManager.getInstalledBrowsers()
                            showBrowsersDialog = true
                        }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Installed Browsers", color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("${browsers.count { it.isInstalled }} detected", color = p.textSecondary, fontSize = 12.sp)
                    }
                    Text("View", color = p.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item {
            LiquidSectionHeader("PERSONAL GOALS")
            GoalsNarrationCard(
                goals = personalGoals,
                highlightedIndex = -1,
                isEditing = isEditingGoals,
                onToggleEdit = { isEditingGoals = !isEditingGoals },
                onSaveGoals = { updated ->
                    personalGoals = updated
                    app.databaseHelper.savePersonalGoals(updated)
                    isEditingGoals = false
                }
            )
        }

        item {
            LiquidSectionHeader("CATEGORIES")
            LiquidGlassCard {
                DomainCategory.values().forEachIndexed { index, category ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 10.dp))
                    }
                    val currentVal = categoryStates[category] ?: category.defaultEnabled
                    GlassSwitchRow(
                        title = category.title,
                        subtitle = category.description,
                        checked = currentVal,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                categoryStates[category] = true
                                filterEngine.setCategoryEnabled(category, true)
                                app.databaseHelper.saveCategoryToggle(category.id, true)
                            } else {
                                guardWeakeningAction {
                                    categoryStates[category] = false
                                    filterEngine.setCategoryEnabled(category, false)
                                    app.databaseHelper.saveCategoryToggle(category.id, false)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (pendingPinAction != null) {
        Dialog(onDismissRequest = { pendingPinAction = null }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(22.dp)
            ) {
                Text("Enter Security PIN", color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it
                        pinError = null
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = p.accentBlue,
                        unfocusedBorderColor = p.separator
                    )
                )
                if (pinError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(pinError!!, color = p.statusRed, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { pendingPinAction = null },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.nestedSurface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Cancel", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    LiquidPressSurface(
                        onClick = {
                            val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                            if (storedHash != null && app.keyStoreHelper.verifyPasscode(pinInput, storedHash)) {
                                val action = pendingPinAction
                                pendingPinAction = null
                                action?.invoke()
                            } else {
                                try {
                                    app.databaseHelper.recordSecurityEvent(
                                        SecurityEvent(
                                            timestamp = System.currentTimeMillis(),
                                            severity = "WARNING",
                                            eventType = SecurityEventTypes.DISABLE_ATTEMPT,
                                            description = "Incorrect PIN entered during protection unlock attempt"
                                        )
                                    )
                                } catch (_: Exception) {}
                                pinError = "Incorrect PIN"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = p.statusRed
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                            Text("Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showBrowsersDialog) {
        Dialog(onDismissRequest = { showBrowsersDialog = false }) {
            LiquidGlassDialogCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(20.dp)
            ) {
                Text("Browsers", color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(12.dp))
                browsers.forEachIndexed { index, browser ->
                    if (index > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(browser.displayName, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text(browser.networkFilteringStatus, color = p.textSecondary, fontSize = 11.sp)
                        }
                        Text(
                            text = if (browser.isInstalled) "Installed" else "Absent",
                            color = if (browser.isInstalled) p.statusGreen else p.textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                LiquidPressSurface(
                    onClick = { showBrowsersDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = p.accentBlue
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Done", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = SafeNetColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = p.textSecondary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        LiquidIosSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
