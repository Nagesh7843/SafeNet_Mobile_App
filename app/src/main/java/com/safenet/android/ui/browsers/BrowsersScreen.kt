package com.safenet.android.ui.browsers

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.safenet.android.SafeNetApplication
import com.safenet.android.domain.model.BrowserInfo
import com.safenet.android.ui.theme.*

@Composable
fun BrowsersScreen(
    modifier: Modifier = Modifier
) {
    val app = SafeNetApplication.instance
    val browserManager = app.browserPolicyManager
    val dpcManager = app.dpcManager
    val p = SafeNetColors.current

    var browsers by remember { mutableStateOf(browserManager.getInstalledBrowsers()) }
    var isChromeRestricted by remember { mutableStateOf(browserManager.isChromeIncognitoRestricted()) }

    LaunchedEffect(Unit) {
        browsers = browserManager.getInstalledBrowsers()
        isChromeRestricted = browserManager.isChromeIncognitoRestricted()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LiquidGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chrome Incognito Lock", color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                        Text(
                            text = when {
                                !dpcManager.isDeviceOwner() -> "Requires Device Owner"
                                isChromeRestricted -> "Incognito disabled"
                                else -> "Incognito allowed"
                            },
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = isChromeRestricted,
                        onCheckedChange = { disable ->
                            if (dpcManager.isDeviceOwner()) {
                                browserManager.enforceChromeIncognitoRestriction(disable)
                                isChromeRestricted = browserManager.isChromeIncognitoRestricted()
                                browsers = browserManager.getInstalledBrowsers()
                            }
                        },
                        enabled = dpcManager.isDeviceOwner(),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = p.accentBlue
                        )
                    )
                }
            }
        }

        item {
            LiquidSectionHeader("BROWSERS")
        }

        items(browsers) { browser ->
            BrowserCard(browser = browser)
        }
    }
}

@Composable
private fun BrowserCard(browser: BrowserInfo) {
    val p = SafeNetColors.current
    LiquidGlassCard(shape = RoundedCornerShape(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(browser.displayName, color = p.textPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Text(
                text = if (browser.isInstalled) "Installed" else "Not installed",
                color = if (browser.isInstalled) p.statusGreen else p.textMuted,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(browser.managedConfigStatus, color = p.textSecondary, fontSize = 12.sp)
        Text(browser.networkFilteringStatus, color = p.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    }
}
