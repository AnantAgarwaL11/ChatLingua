/*
 * Copyright (C) 2021-2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 */

package dev.patrickgold.florisboard.ime.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.ime.core.GoogleTranslateService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.regex.Pattern

class MessageOverlayService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private val translateService = GoogleTranslateService()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())

    // Target messaging apps
    private val supportedApps = setOf(
        "com.whatsapp",
        "org.telegram.messenger",
        "com.facebook.orca", // Messenger
        "com.instagram.android",
        "com.snapchat.android",
        "com.viber.voip",
        "com.skype.raider",
        "com.discord",
        "com.tencent.mm", // WeChat
        "jp.naver.line.android",
        "com.kakao.talk"
    )

    // Message text patterns for different apps
    private val messagePatterns = mapOf(
        "com.whatsapp" to listOf(
            Pattern.compile(".*"),  // WhatsApp messages
        ),
        "org.telegram.messenger" to listOf(
            Pattern.compile(".*"),  // Telegram messages
        ),
        "com.facebook.orca" to listOf(
            Pattern.compile(".*"),  // Messenger
        )
    )

    override fun onServiceConnected() {
        super.onServiceConnected()

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        // Configure accessibility service
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED or
                AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            packageNames = supportedApps.toTypedArray()
        }
        serviceInfo = info
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return

        // Check if event is from supported messaging app
        val packageName = event.packageName?.toString() ?: return
        if (!supportedApps.contains(packageName)) return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                handleTextChange(event)
            }
            AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED -> {
                handleNotification(event)
            }
        }
    }

    private fun handleTextChange(event: AccessibilityEvent) {
        val text = event.text?.joinToString(" ") ?: return
        if (text.isBlank() || text.length < 3) return

        // Check if this looks like an incoming message
        if (isIncomingMessage(event)) {
            val messageText = extractMessageText(text, event.packageName.toString())
            if (messageText.isNotBlank()) {
                showTranslationOverlay(messageText)
            }
        }
    }

    private fun handleNotification(event: AccessibilityEvent) {
        val text = event.text?.joinToString(" ") ?: return
        if (text.isBlank()) return

        // Handle notification-based messages
        val messageText = extractMessageFromNotification(text)
        if (messageText.isNotBlank()) {
            showTranslationOverlay(messageText)
        }
    }

    private fun isIncomingMessage(event: AccessibilityEvent): Boolean {
        val packageName = event.packageName?.toString() ?: return false

        // Basic heuristics to detect incoming messages
        return when (packageName) {
            "com.whatsapp" -> {
                // WhatsApp incoming message detection
                event.className?.contains("TextView") == true &&
                    !event.isPassword &&
                    event.text?.isNotEmpty() == true
            }
            "org.telegram.messenger" -> {
                // Telegram incoming message detection
                event.className?.contains("TextView") == true &&
                    event.text?.isNotEmpty() == true
            }
            else -> {
                // Generic detection for other apps
                event.className?.contains("TextView") == true &&
                    event.text?.isNotEmpty() == true
            }
        }
    }

    private fun extractMessageText(rawText: String, packageName: String): String {
        // Clean up and extract actual message content
        val patterns = messagePatterns[packageName] ?: return rawText

        for (pattern in patterns) {
            val matcher = pattern.matcher(rawText)
            if (matcher.find()) {
                return matcher.group().trim()
            }
        }

        return rawText.trim()
    }

    private fun extractMessageFromNotification(notificationText: String): String {
        // Extract message from notification text
        // Usually format is "Contact Name: Message content"
        val colonIndex = notificationText.indexOf(":")
        return if (colonIndex != -1 && colonIndex < notificationText.length - 1) {
            notificationText.substring(colonIndex + 1).trim()
        } else {
            notificationText.trim()
        }
    }

    private fun showTranslationOverlay(messageText: String) {
        // Remove existing overlay first
        hideOverlay()

        // Create overlay view
        overlayView = createOverlayView(messageText)

        // Add to window manager
        val params = createOverlayParams()
        try {
            windowManager.addView(overlayView, params)

            // Translate the message
            translateMessage(messageText)

            // Auto-hide after delay
            handler.postDelayed({
                hideOverlay()
            }, 8000) // Hide after 8 seconds

        } catch (e: Exception) {
            // Handle overlay permission issues
        }
    }

    private fun createOverlayView(originalText: String): View {
        val inflater = LayoutInflater.from(this)
        val overlayView = inflater.inflate(R.layout.translation_overlay, null)

        // Set original text
        val originalTextView = overlayView.findViewById<TextView>(R.id.originalText)
        originalTextView.text = originalText

        // Set loading state for translation
        val translatedTextView = overlayView.findViewById<TextView>(R.id.translatedText)
        translatedTextView.text = "Translating..."

        // Add close button functionality
        val closeButton = overlayView.findViewById<View>(R.id.closeButton)
        closeButton.setOnClickListener {
            hideOverlay()
        }

        return overlayView
    }

    private fun createOverlayParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 100 // Offset from top
        }
    }

    private fun translateMessage(messageText: String) {
        scope.launch {
            try {
                val translatedText = translateService.translateText(
                    text = messageText,
                    targetLanguage = "en", // Translate to English for now
                    sourceLanguage = "auto"
                )

                // Update overlay with translation
                overlayView?.let { view ->
                    val translatedTextView = view.findViewById<TextView>(R.id.translatedText)
                    handler.post {
                        if (translatedText.isNotEmpty()) {
                            translatedTextView.text = translatedText
                        } else {
                            translatedTextView.text = "Translation failed"
                        }
                    }
                }

            } catch (e: Exception) {
                overlayView?.let { view ->
                    val translatedTextView = view.findViewById<TextView>(R.id.translatedText)
                    handler.post {
                        translatedTextView.text = "Translation error"
                    }
                }
            }
        }
    }

    private fun hideOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                // View might already be removed
            }
        }
        overlayView = null
    }

    override fun onInterrupt() {
        hideOverlay()
    }

    override fun onDestroy() {
        super.onDestroy()
        hideOverlay()
    }
}
