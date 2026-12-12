// Minimal AccessibilityService dedicated solely to locking the screen on home double-tap.
// Why no event types and canRetrieveWindowContent=false: RUBY never inspects screen content or
// intercepts accessibility events; it only invokes GLOBAL_ACTION_LOCK_SCREEN when requested.
//
// Yalnızca ana ekrana çift dokununca ekranı kilitlemek için kullanılan en küçük AccessibilityService.
// Neden olay türü yok ve canRetrieveWindowContent=false: RUBY ekrandaki hiçbir içeriği okumaz
// ya da olay dinlemez; yalnız istendiğinde GLOBAL_ACTION_LOCK_SCREEN çağırır.
package com.shurai.ruby

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.shurai.ruby.core.platform.LockActionBridge
import org.koin.core.context.GlobalContext

class RubyLockService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        bridge()?.attach { performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally empty: this service subscribes to no accessibility events.
        // Bilerek boş: bu servis hiçbir erişilebilirlik olayına abone olmaz.
    }

    override fun onInterrupt() {
        // Intentionally empty. / Bilerek boş.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        bridge()?.detach()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        bridge()?.detach()
        super.onDestroy()
    }

    private fun bridge(): LockActionBridge? =
        GlobalContext.getOrNull()?.getOrNull<LockActionBridge>()
}
