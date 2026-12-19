package com.personalhub.blocker

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class BlockerAccessibilityService : AccessibilityService() {

    private val blockedAppPackages = setOf(
        "com.facebook.katana",
        "com.facebook.lite",
        "com.instagram.android",
        "com.instagram.lite",
        "com.twitter.android",
        "com.twitter.android.lite",
        "com.zhiliaoapp.musically",    // TikTok
        "com.ss.android.ugc.trill",    // TikTok Asia
        "com.zhiliaoapp.musically.go"  // TikTok Lite
    )

    private val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.sec.android.app.sbrowser",
        "com.opera.browser"
    )

    private val blockedDomains = listOf(
        "facebook.com",
        "fb.com",
        "instagram.com",
        "twitter.com",
        "x.com",
        "tiktok.com",
        "youtube.com/shorts"
    )

    private var lastKickMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        KeepAliveService.ensureRunning(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) instance = null
    }

    fun takeBankingBreak() {
        disableSelf()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val root = rootInActiveWindow ?: return

        // 1. Permanent Settings Lock: block App Info, Uninstall, Accessibility toggle, Device Admin deactivate, Force stop (incl. Xiaomi/MIUI)
        if (pkg == "com.android.settings" ||
            pkg == "com.google.android.packageinstaller" ||
            pkg == "com.android.packageinstaller" ||
            pkg == "com.miui.packageinstaller" ||
            pkg == "com.miui.securitycenter") {
            if (containsText(root, "Personal Hub Blocker") && (
                    containsText(root, "Uninstall") ||
                    containsText(root, "Force stop") ||
                    containsText(root, "Deactivate") ||
                    containsText(root, "Clear data") ||
                    containsText(root, "Use Personal Hub Blocker") ||
                    containsText(root, "Accessibility")
                )) {
                kickUser("Protection is permanently locked!")
                return
            }
        }

        // 2. Native blocked apps (Facebook, Instagram, Twitter/X, TikTok)
        if (pkg in blockedAppPackages) {
            kickUser("Blocked! Stay focused.")
            return
        }

        // 3. YouTube Shorts inside native YouTube app (keeps normal YouTube working)
        if (pkg == "com.google.android.youtube") {
            if (containsNodeId(root, "com.google.android.youtube:id/reel_recycler") ||
                containsNodeId(root, "com.google.android.youtube:id/reel_watch_fragment_root")) {
                kickUser("YouTube Shorts blocked!")
                return
            }
        }

        // 4. Mobile Browsers (Chrome, Edge, Firefox, Brave, Samsung Internet, Opera)
        if (pkg in browserPackages) {
            val urlText = (findBrowserUrl(root) ?: event.source?.let { findBrowserUrl(it) })?.lowercase() ?: return
            if (blockedDomains.any { urlText.contains(it) }) {
                kickUser("Blocked in browser! Stay focused.")
            }
        }
    }

    private fun containsText(node: AccessibilityNodeInfo, target: String): Boolean {
        return try {
            node.findAccessibilityNodeInfosByText(target).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun containsNodeId(node: AccessibilityNodeInfo, id: String): Boolean {
        return try {
            node.findAccessibilityNodeInfosByViewId(id).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun findBrowserUrl(root: AccessibilityNodeInfo): String? {
        val urlBarIds = listOf(
            "com.android.chrome:id/url_bar",
            "com.chrome.beta:id/url_bar",
            "com.microsoft.emmx:id/url_bar",
            "com.brave.browser:id/url_bar",
            "org.mozilla.firefox:id/mozac_browser_toolbar_url_view",
            "com.sec.android.app.sbrowser:id/location_bar_edit_text",
            "com.opera.browser:id/url_field"
        )
        for (id in urlBarIds) {
            try {
                val nodes = root.findAccessibilityNodeInfosByViewId(id)
                if (nodes.isNotEmpty()) {
                    return nodes[0].text?.toString()
                }
            } catch (_: Exception) {}
        }
        return null
    }

    private fun kickUser(msg: String) {
        val now = System.currentTimeMillis()
        if (now - lastKickMs < 1200L) return
        lastKickMs = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() {}

    companion object {
        @Volatile
        var instance: BlockerAccessibilityService? = null
    }
}
