package moe.shizuku.manager.adb

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class KizunaAccessibilityService : AccessibilityService() {

    private var lastCode = ""
    private var lastTime = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        val code = findCode(root) ?: return
        val now = System.currentTimeMillis()
        if (code == lastCode && now - lastTime < 4000) return
        lastCode = code
        lastTime = now

        val intent = Intent(this, AdbPairingService::class.java)
            .setAction("auto_code")
            .putExtra("code", code)
        try {
            startService(intent)
        } catch (e: Throwable) {
            // Сервис сопряжения не запущен, ждём следующего события
        }
    }

    private fun findCode(node: AccessibilityNodeInfo?): String? {
        if (node == null) return null
        val text = node.text?.toString()?.trim()
        if (text != null && text.length == 6 && text.all { it.isDigit() }) {
            return text
        }
        for (i in 0 until node.childCount) {
            val found = findCode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    override fun onInterrupt() {}
}
