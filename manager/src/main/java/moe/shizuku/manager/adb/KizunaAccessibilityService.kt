package moe.shizuku.manager.adb

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class KizunaAccessibilityService : AccessibilityService() {

    private var lastKey = ""
    private var lastTime = 0L
    private val portRegex = Regex("""\d{1,3}(\.\d{1,3}){3}:(\d{2,5})""")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        val texts = ArrayList<String>()
        collect(root, texts)

        var code: String? = null
        var port = -1
        for (t in texts) {
            val s = t.trim()
            if (code == null && s.length == 6 && s.all { it.isDigit() }) {
                code = s
            }
            val m = portRegex.find(s)
            if (m != null) {
                port = m.groupValues[2].toInt()
            }
        }
        if (code == null || port <= 0) return

        val key = "$code:$port"
        val now = System.currentTimeMillis()
        if (key == lastKey && now - lastTime < 10000) return
        lastKey = key
        lastTime = now

        val intent = Intent(this, AdbPairingService::class.java)
            .setAction("auto_code")
            .putExtra("code", code)
            .putExtra("port", port)
        try {
            startService(intent)
        } catch (e: Throwable) {
        }
    }

    private fun collect(node: AccessibilityNodeInfo?, out: MutableList<String>) {
        if (node == null) return
        node.text?.toString()?.let { out.add(it) }
        for (i in 0 until node.childCount) {
            collect(node.getChild(i), out)
        }
    }

    override fun onInterrupt() {}
}
