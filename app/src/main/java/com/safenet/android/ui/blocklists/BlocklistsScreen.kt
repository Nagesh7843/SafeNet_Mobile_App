package com.safenet.android.ui.blocklists

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.safenet.android.SafeNetApplication
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.engine.vpn.SafeNetVpnService
import com.safenet.android.ui.theme.*

@Composable
fun BlocklistsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = SafeNetApplication.instance
    val filterEngine = SafeNetVpnService.filterEngine
    val nsfwEngine = app.nsfwKeywordEngine
    val lockManager = app.strictLockManager
    val p = SafeNetColors.current

    var ruleCount by remember { mutableStateOf(filterEngine.trie.ruleCount) }
    var customKeywords by remember { mutableStateOf(nsfwEngine.getCustomKeywords()) }
    var showAddBlockDialog by remember { mutableStateOf(false) }
    var showAddAllowDialog by remember { mutableStateOf(false) }
    var showAddKeywordDialog by remember { mutableStateOf(false) }

    var customDomainInput by remember { mutableStateOf("") }
    var customKeywordInput by remember { mutableStateOf("") }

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
            LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ruleCount.toString(), color = p.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                        Text("Domain rules", color = p.textSecondary, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(customKeywords.size.toString(), color = p.accentBlue, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                        Text("Custom keywords", color = p.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            LiquidSectionHeader("DOMAINS")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showAddBlockDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = p.statusRedSoft
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Block Domain", color = p.statusRed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(4.dp)
                ) {
                    LiquidPressSurface(
                        onClick = { showAddAllowDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = p.statusGreenSoft
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Allow Domain", color = p.statusGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            LiquidSectionHeader("KEYWORDS")
            LiquidGlassCard {
                LiquidPressSurface(
                    onClick = { showAddKeywordDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = p.accentBlueSoft
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text("Add Blocked Keyword", color = p.accentBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (customKeywords.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    customKeywords.forEachIndexed { index, kw ->
                        if (index > 0) {
                            HorizontalDivider(thickness = 0.5.dp, color = p.separator, modifier = Modifier.padding(vertical = 6.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(kw, color = p.textPrimary, fontSize = 14.sp)
                            IconButton(
                                onClick = {
                                    if (app.databaseHelper.hasSecurityPasscode() || lockManager.isHardLockoutActive()) {
                                        Toast.makeText(context, "Locked by Security PIN or Strict Lock", Toast.LENGTH_SHORT).show()
                                    } else {
                                        nsfwEngine.removeCustomKeyword(kw)
                                        val updated = nsfwEngine.getCustomKeywords()
                                        lockManager.saveCustomKeywords(updated)
                                        customKeywords = updated
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = p.statusRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBlockDialog) {
        GlassInputDialog(
            title = "Block Domain",
            placeholder = "example.com",
            value = customDomainInput,
            onValueChange = { customDomainInput = it },
            confirmLabel = "Block",
            confirmColor = p.statusRed,
            onDismiss = { showAddBlockDialog = false },
            onConfirm = {
                val clean = customDomainInput.trim()
                if (clean.isNotBlank()) {
                    filterEngine.trie.insert(clean, DomainCategory.CUSTOM_BLOCKED)
                    app.databaseHelper.saveCustomDomainRule(clean, DomainCategory.CUSTOM_BLOCKED.id)
                    ruleCount = filterEngine.trie.ruleCount
                    customDomainInput = ""
                    showAddBlockDialog = false
                }
            }
        )
    }

    if (showAddAllowDialog) {
        GlassInputDialog(
            title = "Allow Domain",
            placeholder = "example.org",
            value = customDomainInput,
            onValueChange = { customDomainInput = it },
            confirmLabel = "Allow",
            confirmColor = p.accentBlue,
            onDismiss = { showAddAllowDialog = false },
            onConfirm = {
                val clean = customDomainInput.trim()
                if (clean.isNotBlank()) {
                    filterEngine.addAllowedDomain(clean)
                    app.databaseHelper.saveAllowlistDomain(clean)
                    customDomainInput = ""
                    showAddAllowDialog = false
                }
            }
        )
    }

    if (showAddKeywordDialog) {
        GlassInputDialog(
            title = "Block Keyword",
            placeholder = "Keyword",
            value = customKeywordInput,
            onValueChange = { customKeywordInput = it },
            confirmLabel = "Add",
            confirmColor = p.accentBlue,
            onDismiss = { showAddKeywordDialog = false },
            onConfirm = {
                if (nsfwEngine.addCustomKeyword(customKeywordInput)) {
                    val updated = nsfwEngine.getCustomKeywords()
                    lockManager.saveCustomKeywords(updated)
                    customKeywords = updated
                    customKeywordInput = ""
                    showAddKeywordDialog = false
                } else {
                    Toast.makeText(context, "Enter at least 2 characters", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun GlassInputDialog(
    title: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    confirmColor: Color,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = SafeNetColors.current
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassDialogCard(
            shape = RoundedCornerShape(26.dp),
            contentPadding = PaddingValues(22.dp)
        ) {
            Text(title, color = p.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = confirmColor,
                    unfocusedBorderColor = p.separator
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidPressSurface(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = p.nestedSurface
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text("Cancel", color = p.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                LiquidPressSurface(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = confirmColor
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(confirmLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
