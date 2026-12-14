package com.safenet.android

import android.app.Application
import com.safenet.android.core.lock.StrictLockManager
import com.safenet.android.core.monitor.TamperMonitor
import com.safenet.android.core.security.SecurityKeyStoreHelper
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.data.db.SafeNetDatabaseHelper
import com.safenet.android.domain.model.DomainCategory
import com.safenet.android.dpc.DpcManager
import com.safenet.android.dpc.browser.BrowserPolicyManager
import com.safenet.android.engine.nsfw.NsfwKeywordEngine
import com.safenet.android.engine.vpn.SafeNetVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SafeNetApplication : Application() {

    lateinit var databaseHelper: SafeNetDatabaseHelper
        private set

    lateinit var dpcManager: DpcManager
        private set

    lateinit var browserPolicyManager: BrowserPolicyManager
        private set

    lateinit var keyStoreHelper: SecurityKeyStoreHelper
        private set

    lateinit var strictLockManager: StrictLockManager
        private set

    lateinit var nsfwKeywordEngine: NsfwKeywordEngine
        private set

    lateinit var tamperMonitor: TamperMonitor
        private set

    val stateManager: ProtectionStateManager
        get() = ProtectionStateManager.instance

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    companion object {
        lateinit var instance: SafeNetApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        databaseHelper = SafeNetDatabaseHelper(this)
        dpcManager = DpcManager(this)
        browserPolicyManager = BrowserPolicyManager(this, dpcManager)
        keyStoreHelper = SecurityKeyStoreHelper()
        strictLockManager = StrictLockManager(this)
        SafeNetVpnService.filterEngine.enforceSafeSearch = strictLockManager.isSafeSearchEnforced
        nsfwKeywordEngine = NsfwKeywordEngine(SafeNetVpnService.filterEngine).apply {
            keywordBlockingEnabled = strictLockManager.isKeywordBlockingEnabled
            socialNsfwBlockingEnabled = strictLockManager.isSocialNsfwBlockingEnabled
            shortsReelsBlockingEnabled = strictLockManager.isShortsReelsBlockingEnabled
            replaceCustomKeywords(strictLockManager.getSavedCustomKeywords())
        }

        // Hydrate persisted category toggles, custom block rules, and allowlist into Trie
        hydratePersistedFilterPolicies()

        // Wire DNS filter engine block events to local database
        SafeNetVpnService.filterEngine.onBlockEventListener = { blockEvent ->
            applicationScope.launch {
                try {
                    databaseHelper.recordBlockEvent(blockEvent)
                } catch (e: Exception) {}
            }
        }

        // Initialize and start ongoing tamper and health monitoring
        tamperMonitor = TamperMonitor(this, stateManager)
        tamperMonitor.startMonitoring(applicationScope)

        // For Device Owner deployments, continuously reinforce baseline policies and Always-on VPN
        if (dpcManager.isDeviceOwner()) {
            dpcManager.applyBaselineDeviceOwnerPolicies()
            dpcManager.setAlwaysOnVpn(true)
        }
    }

    private fun hydratePersistedFilterPolicies() {
        try {
            val engine = SafeNetVpnService.filterEngine
            val toggles = databaseHelper.getCategoryToggles()
            for (cat in DomainCategory.values()) {
                val saved = toggles[cat.id]
                if (saved != null) {
                    engine.setCategoryEnabled(cat, saved)
                }
            }
            for ((domain, catId) in databaseHelper.getCustomDomainRules()) {
                val cat = DomainCategory.values().find { it.id == catId } ?: DomainCategory.CUSTOM_BLOCKED
                engine.trie.insert(domain, cat)
            }
            for (allowed in databaseHelper.getAllowlistDomains()) {
                engine.addAllowedDomain(allowed)
            }
        } catch (_: Exception) {}
    }
}
