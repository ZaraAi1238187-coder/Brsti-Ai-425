package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Hands-Free Phone Control Accessibility Service for Zara Ai:
 * Strictly user-enabled via Android Settings -> Accessibility -> Zara Ai.
 * Enables real voice-controlled phone navigation across any app:
 *  - Scroll Down / Scroll Up (e.g. YouTube, Reels, Chrome, WhatsApp)
 *  - Instant Screen Lock (API 28+ GLOBAL_ACTION_LOCK_SCREEN)
 *  - Go Home / Go Back / Recents / Notification Shade / Screenshot
 */
class ZaraPhoneControlAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isConnectedFlow.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Zero passive text scraping — only executes explicit user voice gestures!
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        _isConnectedFlow.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        _isConnectedFlow.value = false
        super.onDestroy()
    }

    private fun performSwipeGesture(
        startXFraction: Float,
        startYFraction: Float,
        endXFraction: Float,
        endYFraction: Float,
        durationMs: Long = 340L
    ): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat().coerceAtLeast(360f)
        val h = dm.heightPixels.toFloat().coerceAtLeast(640f)
        val path = Path().apply {
            moveTo(w * startXFraction, h * startYFraction)
            lineTo(w * endXFraction, h * endYFraction)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    private fun findEditableNode(root: android.view.accessibility.AccessibilityNodeInfo?): android.view.accessibility.AccessibilityNodeInfo? {
        root ?: return null
        if (root.isEditable && root.isVisibleToUser) return root
        for (i in 0 until root.childCount) {
            val child = root.getChild(i) ?: continue
            val found = findEditableNode(child)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: android.view.accessibility.AccessibilityNodeInfo?): Boolean {
        var cur = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable && cur.isEnabled) {
                return cur.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
            depth++
        }
        return false
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<ZaraPhoneControlAccessibilityService>? = null

        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun openAccessibilitySettings(context: Context): Boolean {
            return try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        private fun collectScrollableNodes(
            node: android.view.accessibility.AccessibilityNodeInfo?,
            out: MutableList<android.view.accessibility.AccessibilityNodeInfo>
        ) {
            node ?: return
            if (node.isScrollable && node.isVisibleToUser) {
                out.add(node)
            }
            for (i in 0 until node.childCount) {
                collectScrollableNodes(node.getChild(i), out)
            }
        }

        private fun findBestVerticalScrollableNode(
            svc: ZaraPhoneControlAccessibilityService
        ): android.view.accessibility.AccessibilityNodeInfo? {
            val dm = svc.resources.displayMetrics
            val screenH = dm.heightPixels.coerceAtLeast(640)
            val candidates = mutableListOf<android.view.accessibility.AccessibilityNodeInfo>()
            val roots = buildList {
                svc.rootInActiveWindow?.let { add(it) }
                runCatching {
                    svc.windows?.forEach { win ->
                        if (win.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) {
                            win.root?.let { add(it) }
                        }
                    }
                }
            }
            for (root in roots) {
                collectScrollableNodes(root, candidates)
            }
            if (candidates.isEmpty()) return null
            val rect = android.graphics.Rect()
            return candidates.maxByOrNull { node ->
                node.getBoundsInScreen(rect)
                val height = rect.height().coerceAtLeast(0)
                val width = rect.width().coerceAtLeast(0)
                // Strongly prefer tall vertical feeds over horizontal story bars
                val verticalBonus = if (height >= (screenH * 0.40f)) 1_000_000 else 0
                verticalBonus + (height * 2) + width
            }
        }

        private fun scrollViaNodeAction(svc: ZaraPhoneControlAccessibilityService, forward: Boolean): Boolean {
            return runCatching {
                val node = findBestVerticalScrollableNode(svc) ?: return false
                val action = if (forward) {
                    android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                } else {
                    android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                }
                node.performAction(action)
            }.getOrDefault(false)
        }

        /** Scrolls page DOWN (finger swipes upward from bottom to top) across ANY open app! */
        fun scrollDown(): Boolean {
            val svc = instanceRef?.get() ?: return false
            val dm = svc.resources.displayMetrics
            val w = dm.widthPixels.toFloat().coerceAtLeast(360f)
            val h = dm.heightPixels.toFloat().coerceAtLeast(640f)
            val path = Path().apply {
                moveTo(w * 0.50f, h * 0.80f)
                lineTo(w * 0.50f, h * 0.18f)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, 260L))
                .build()
            val callback = object : GestureResultCallback() {
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    scrollViaNodeAction(svc, forward = true)
                }
            }
            val dispatched = runCatching { svc.dispatchGesture(gesture, callback, null) }.getOrDefault(false)
            if (dispatched) return true
            return scrollViaNodeAction(svc, forward = true)
        }

        /** Scrolls page UP (finger swipes downward from top to bottom) across ANY open app! */
        fun scrollUp(): Boolean {
            val svc = instanceRef?.get() ?: return false
            val dm = svc.resources.displayMetrics
            val w = dm.widthPixels.toFloat().coerceAtLeast(360f)
            val h = dm.heightPixels.toFloat().coerceAtLeast(640f)
            val path = Path().apply {
                moveTo(w * 0.50f, h * 0.22f)
                lineTo(w * 0.50f, h * 0.82f)
            }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0L, 260L))
                .build()
            val callback = object : GestureResultCallback() {
                override fun onCancelled(gestureDescription: GestureDescription?) {
                    scrollViaNodeAction(svc, forward = false)
                }
            }
            val dispatched = runCatching { svc.dispatchGesture(gesture, callback, null) }.getOrDefault(false)
            if (dispatched) return true
            return scrollViaNodeAction(svc, forward = false)
        }

        fun swipeLeft(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performSwipeGesture(
                startXFraction = 0.84f,
                startYFraction = 0.50f,
                endXFraction = 0.16f,
                endYFraction = 0.50f,
                durationMs = 220L
            )
        }

        fun swipeRight(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performSwipeGesture(
                startXFraction = 0.16f,
                startYFraction = 0.50f,
                endXFraction = 0.84f,
                endYFraction = 0.50f,
                durationMs = 220L
            )
        }

        fun clickElementByText(targetText: String): Boolean {
            val svc = instanceRef?.get() ?: return false
            val query = targetText.trim()
            if (query.isBlank()) return false
            return try {
                val root = svc.rootInActiveWindow ?: return false
                val matches = root.findAccessibilityNodeInfosByText(query).orEmpty()
                for (node in matches) {
                    if (node.isVisibleToUser && svc.clickNodeOrParent(node)) {
                        return true
                    }
                }
                false
            } catch (_: Exception) {
                false
            }
        }

        fun typeTextIntoFocusedField(textToType: String): Boolean {
            val svc = instanceRef?.get() ?: return false
            val clean = textToType.trim()
            if (clean.isBlank()) return false
            return try {
                val root = svc.rootInActiveWindow ?: return false
                val focused = root.findFocus(android.view.accessibility.AccessibilityNodeInfo.FOCUS_INPUT)
                val target = if (focused != null && focused.isEditable) focused else svc.findEditableNode(root)
                target ?: return false
                target.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_FOCUS)
                val args = android.os.Bundle().apply {
                    putCharSequence(
                        android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        clean
                    )
                }
                target.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            } catch (_: Exception) {
                false
            }
        }

        fun clickSendButtonIfVisible(): Boolean {
            val sendLabels = listOf("Send", "পাঠান", "भेजें", "Done", "Submit", "Go", "Search")
            for (lbl in sendLabels) {
                if (clickElementByText(lbl)) return true
            }
            return false
        }

        /** Locks the phone screen immediately using official Android API 28+ global action! */
        fun lockPhoneScreen(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun goHome(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_HOME)
        }

        fun goBack(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_BACK)
        }

        fun openRecents(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_RECENTS)
        }

        fun openNotifications(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        fun takeScreenshot(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                svc.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                false
            }
        }
    }
}
