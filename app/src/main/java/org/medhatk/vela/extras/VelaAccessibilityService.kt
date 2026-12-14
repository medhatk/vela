package org.medhatk.vela.extras

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Strictly opt-in Accessibility service used solely on-demand for Android's global
 * Lock Screen and Take Screenshot actions (API 28+). Monitors zero accessibility events
 * and cannot retrieve window content.
 */
class VelaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<VelaAccessibilityService>? = null

        val isSupportedAndActive: Boolean
            get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && instanceRef?.get() != null

        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
        }

        fun takeScreenshot(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT) == true
        }
    }
}
