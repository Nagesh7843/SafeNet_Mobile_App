package com.safenet.android.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.safenet.android.core.lock.StrictLockManager
import com.safenet.android.core.state.ProtectionStateManager

/**
 * Resets VPN activation state after an app update so protection stays strictly manual.
 */
class PackageReplacedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val lockManager = StrictLockManager(context.applicationContext)
            lockManager.isProtectionDesired = false
            ProtectionStateManager.instance.onVpnStopped()
        }
    }
}
