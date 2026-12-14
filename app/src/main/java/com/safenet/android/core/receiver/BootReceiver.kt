package com.safenet.android.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.safenet.android.core.lock.StrictLockManager
import com.safenet.android.core.state.ProtectionStateManager
import com.safenet.android.dpc.DpcManager

/**
 * Applies Device Owner policies on boot while keeping VPN activation manual.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val appContext = context.applicationContext
            val dpcManager = DpcManager(appContext)
            val lockManager = StrictLockManager(appContext)

            if (dpcManager.isDeviceOwner()) {
                dpcManager.applyBaselineDeviceOwnerPolicies()
            }

            // Strictly manual activation: reset desired flag and wait for user action
            lockManager.isProtectionDesired = false
            ProtectionStateManager.instance.onVpnStopped()
        }
    }
}
