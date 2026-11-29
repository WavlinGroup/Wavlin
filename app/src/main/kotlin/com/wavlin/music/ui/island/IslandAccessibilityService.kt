/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Only lends the island an accessibility overlay window, the one kind Android lets an app draw over the
 * status bar and the camera cutout. It listens to no events and cannot read the screen.
 */
class IslandAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        mutableInstance.value = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        clear()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        clear()
        super.onDestroy()
    }

    private fun clear() {
        if (mutableInstance.value === this) mutableInstance.value = null
    }

    companion object {
        private val mutableInstance = MutableStateFlow<IslandAccessibilityService?>(null)

        /** The connected service, or null while the user has it switched off. */
        val instance: StateFlow<IslandAccessibilityService?> = mutableInstance

        fun isEnabled(context: Context): Boolean {
            val me = ComponentName(context, IslandAccessibilityService::class.java).flattenToString()
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            return enabled?.split(':')?.any { it.equals(me, ignoreCase = true) } == true
        }

        fun openSettings(context: Context) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
}
