package com.personalhub.blocker

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class BlockerDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Anti-uninstall protection is permanently locked."
    }
}
