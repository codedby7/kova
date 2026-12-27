package com.example.system

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

class KovaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        if (serviceRef?.get() === this) {
            serviceRef = null
        }
    }

    companion object {
        @Volatile
        private var serviceRef: WeakReference<KovaAccessibilityService>? = null

        fun isEnabled(): Boolean = serviceRef?.get() != null

        fun tryLockScreen(): Boolean {
            val service = serviceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun tryOpenNotifications(): Boolean {
            val service = serviceRef?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        fun tryOpenQuickSettings(): Boolean {
            val service = serviceRef?.get() ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
        }
    }
}
