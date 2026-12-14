package com.safenet.android.ui.protection

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenet.android.SafeNetApplication
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*

@Composable
fun ProtectionScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = SafeNetApplication.instance
    val dpcManager = app.dpcManager
    val lockManager = app.strictLockManager
    val nsfwEngine = app.nsfwKeywordEngine
    val filterEngine = SafeNetVpnService.filterEngine

    var isLockdown by remember { mutableStateOf(dpcManager.isAlwaysOnLockdownEnabled()) }
    var safeSearchEnabled by remember { mutableStateOf(filterEngine.enforceSafeSearch) }

    // SafeNet NSFW Guard & Strict Lock states
    var keywordBlockingEnabled by remember { mutableStateOf(lockManager.isKeywordBlockingEnabled) }
    var socialNsfwEnabled by remember { mutableStateOf(lockManager.isSocialNsfwBlockingEnabled) }
    var shortsReelsEnabled by remember { mutableStateOf(lockManager.isShortsReelsBlockingEnabled) }
    var antiUninstallEnabled by remember { mutableStateOf(lockManager.isAntiUninstallEnabled) }
    var strictLockMode by remember { mutableStateOf(lockManager.isStrictLockModeEnabled) }
    var riskHoursEnabled by remember { mutableStateOf(lockManager.isRiskHoursEnabled) }
    var riskStartHour by remember { mutableStateOf(lockManager.riskStartHour) }
    var riskEndHour by remember { mutableStateOf(lockManager.riskEndHour) }

    // PIN verification dialog for weakening any protection toggle
    var pendingPinAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun guardWeakeningAction(action: () -> Unit) {
        if (lockManager.isHardLockoutActive() && !app.databaseHelper.hasSecurityPasscode()) {
            Toast.makeText(
                context,
                "Locked by Strict Lock / Risk Hours (${riskStartHour}:00 - ${riskEndHour}:00). Cannot weaken protection now.",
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

    // Track category toggle states
    val categoryStates = remember {
        mutableStateMapOf<DomainCategory, Boolean>().apply {
            for (cat in DomainCategory.values()) {
                this[cat] = filterEngine.isCategoryEnabled(cat)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // NSFW, Keyword & Distraction Guard Section
        item {
            Text(
                text = "NSFW, KEYWORD & TAMPER GUARD",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProtectionSwitchRow(
                        title = "Browser NSFW URL & Keyword Blocker",
                        description = "Inspects Chrome, Firefox, Edge & search bars to block explicit keywords instantly.",
                        isChecked = keywordBlockingEnabled,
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
                        },
                        icon = Icons.Default.SearchOff
                    )

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                    ProtectionSwitchRow(
                        title = "Social & Reddit NSFW Filter",
                        description = "Blocks adult subreddits (/r/nsfw, /r/gonewild) and adult social redirects.",
                        isChecked = socialNsfwEnabled,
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
                        },
                        icon = Icons.Default.Forum
                    )

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                    ProtectionSwitchRow(
                        title = "Shorts, Reels & TikTok Blocker",
                        description = "Blocks YouTube Shorts, Instagram Reels, Facebook Reels, and TikTok feeds.",
                        isChecked = shortsReelsEnabled,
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
                        },
                        icon = Icons.Default.PlayDisabled
                    )

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                    ProtectionSwitchRow(
                        title = "Anti-Uninstall & Settings Tamper Lock",
                        description = "Prevents opening SafeNet Uninstall, Force Stop, Clear Data, or disabling VPN/Accessibility.",
                        isChecked = antiUninstallEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                antiUninstallEnabled = true
                                lockManager.isAntiUninstallEnabled = true
                            } else {
                                guardWeakeningAction {
                                    antiUninstallEnabled = false
                                    lockManager.isAntiUninstallEnabled = false
                                }
                            }
                        },
                        icon = Icons.Default.AdminPanelSettings
                    )
                }
            }
        }

        // Strict Lock & Storm Mode (Risk Hours)
        item {
            Text(
                text = "STRICT LOCK & STORM MODE (RISK HOURS)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProtectionSwitchRow(
                        title = "Strict Lock Mode",
                        description = "Locks all porn/NSFW filters and prevents deactivation without Security PIN.",
                        isChecked = strictLockMode,
                        onCheckedChange = { enable ->
                            if (enable) {
                                strictLockMode = true
                                lockManager.isStrictLockModeEnabled = true
                            } else {
                                guardWeakeningAction {
                                    strictLockMode = false
                                    lockManager.isStrictLockModeEnabled = false
                                }
                            }
                        },
                        icon = Icons.Default.EnhancedEncryption
                    )

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                    ProtectionSwitchRow(
                        title = "Scheduled Risk Hours (Storm Mode)",
                        description = "Enforces strict unbypassable lockout during high-risk hours ($riskStartHour:00 – $riskEndHour:00).",
                        isChecked = riskHoursEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                riskHoursEnabled = true
                                lockManager.isRiskHoursEnabled = true
                            } else {
                                guardWeakeningAction {
                                    riskHoursEnabled = false
                                    lockManager.isRiskHoursEnabled = false
                                }
                            }
                        },
                        icon = Icons.Default.Bedtime
                    )

                    if (riskHoursEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Night (22–07)", 22, 7),
                                Triple("Late (21–08)", 21, 8),
                                Triple("24h Lock", 0, 0)
                            ).forEach { (label, s, e) ->
                                val selected = riskStartHour == s && riskEndHour == e
                                OutlinedButton(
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
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) CyberGreenGlow else CyberSurface,
                                        contentColor = if (selected) CyberGreen else TextSecondary
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Enforced System Hardening Section
        item {
            Text(
                text = "OS-LEVEL LOCKDOWN & SAFESEARCH",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ProtectionSwitchRow(
                        title = "Always-On VPN Lockdown",
                        description = "Drops all network egress if SafeNet is stopped. Requires Device Owner.",
                        isChecked = isLockdown,
                        onCheckedChange = { enable ->
                            if (dpcManager.isDeviceOwner()) {
                                dpcManager.setAlwaysOnVpn(enable)
                                isLockdown = dpcManager.isAlwaysOnLockdownEnabled()
                            } else {
                                Toast.makeText(context, "Requires Device Owner mode (see Settings).", Toast.LENGTH_SHORT).show()
                            }
                        },
                        icon = Icons.Default.Lock
                    )

                    Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                    ProtectionSwitchRow(
                        title = "DNS Safe Search Enforcement",
                        description = "Rewrites Google, Bing, YouTube, and DuckDuckGo DNS to strict safe VIPs.",
                        isChecked = safeSearchEnabled,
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
                        },
                        icon = Icons.Default.Search
                    )
                }
            }
        }

        // Domain Categories Filtering Section
        item {
            Text(
                text = "CONTENT FILTERING CATEGORIES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = CyberCard),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DomainCategory.values().forEachIndexed { index, category ->
                        if (index > 0) {
                            Divider(color = CyberCardBorder, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        val currentVal = categoryStates[category] ?: category.defaultEnabled
                        ProtectionSwitchRow(
                            title = category.title,
                            description = category.description,
                            isChecked = currentVal,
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
                            },
                            icon = getCategoryIcon(category)
                        )
                    }
                }
            }
        }
    }

    if (pendingPinAction != null) {
        AlertDialog(
            onDismissRequest = { pendingPinAction = null },
            title = { Text("Security PIN Required", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "Enter your Security Passcode to modify protection rules.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it
                            pinError = null
                        },
                        label = { Text("Security Passcode") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = CyberCardBorder
                        )
                    )
                    if (pinError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(pinError!!, color = CyberRed, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val storedHash = app.databaseHelper.getSecurityPasscodeHash()
                        if (storedHash != null && app.keyStoreHelper.verifyPasscode(pinInput, storedHash)) {
                            val action = pendingPinAction
                            pendingPinAction = null
                            action?.invoke()
                        } else {
                            pinError = "Incorrect passcode."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberRed, contentColor = Color.White)
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPinAction = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = CyberCard
        )
    }
}

@Composable
private fun ProtectionSwitchRow(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isChecked) CyberGreen else TextMuted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = TextSecondary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBackground,
                checkedTrackColor = CyberGreen,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = CyberSurface
            )
        )
    }
}

private fun getCategoryIcon(category: DomainCategory): ImageVector {
    return when (category) {
        DomainCategory.ADULT -> Icons.Default.NoAdultContent
        DomainCategory.PORNOGRAPHY -> Icons.Default.VisibilityOff
        DomainCategory.EXPLICIT_SEXUAL -> Icons.Default.Warning
        DomainCategory.GAMBLING -> Icons.Default.Casino
        DomainCategory.MALWARE -> Icons.Default.BugReport
        DomainCategory.PHISHING -> Icons.Default.Phishing
        DomainCategory.MALICIOUS_REDIRECTS -> Icons.Default.Directions
        DomainCategory.CUSTOM_BLOCKED -> Icons.Default.Block
        DomainCategory.CUSTOM_ALLOWED -> Icons.Default.CheckCircle
    }
}
