package com.example.flactis.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.flactis.accessibility.FlactisAccessibilityService

class BrowserControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val chromePackage = "com.android.chrome"
    private val mapsPackage = "com.google.android.apps.maps"

    fun openChrome(): Pair<Boolean, String> {
        val intent = appContext.packageManager.getLaunchIntentForPackage(chromePackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent != null && runCatching { appContext.startActivity(intent) }.isSuccess) {
            return true to "Opened Google Chrome."
        }
        return openUrl("https://www.google.com")
    }

    fun searchGoogle(query: String): Pair<Boolean, String> {
        val clean = query.trim()
        if (clean.isEmpty()) return false to "Please provide a search query."
        val url = "https://www.google.com/search?q=${Uri.encode(clean)}"
        return openUrl(url, "Searching Google for \"$clean\".")
    }

    fun openUrl(rawUrl: String, successOverride: String? = null): Pair<Boolean, String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false to "Please specify a website URL."
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else if (trimmed.contains(".")) {
            "https://$trimmed"
        } else {
            "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }

        val chromeIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            setPackage(chromePackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(chromeIntent) }.isSuccess) {
            return true to (successOverride ?: "Opened $normalized in Chrome.")
        }

        val genericIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(genericIntent)
            true to (successOverride ?: "Opened $normalized in your browser.")
        }.getOrElse {
            false to "No web browser available to open $normalized."
        }
    }

    fun openGoogleMaps(query: String = ""): Pair<Boolean, String> {
        val clean = query.trim()
        val uri = if (clean.isEmpty()) Uri.parse("geo:0,0") else Uri.parse("geo:0,0?q=${Uri.encode(clean)}")
        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(mapsPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(mapsIntent) }.isSuccess) {
            return true to if (clean.isEmpty()) "Opened Google Maps." else "Searching Google Maps for \"$clean\"."
        }
        val launch = appContext.packageManager.getLaunchIntentForPackage(mapsPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null && runCatching { appContext.startActivity(launch) }.isSuccess) {
            return true to "Opened Google Maps."
        }
        val webUrl = if (clean.isEmpty()) "https://maps.google.com" else "https://www.google.com/maps/search/?api=1&query=${Uri.encode(clean)}"
        return openUrl(webUrl, if (clean.isEmpty()) "Opened Maps in browser." else "Searching Maps for \"$clean\".")
    }

    fun navigateToDestination(destination: String): Pair<Boolean, String> {
        val clean = destination.trim()
        if (clean.isEmpty()) return openGoogleMaps()
        val navIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${Uri.encode(clean)}")).apply {
            setPackage(mapsPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(navIntent) }.isSuccess) {
            return true to "Starting navigation to $clean in Google Maps."
        }
        return openUrl(
            "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(clean)}",
            "Opening directions to $clean."
        )
    }

    fun shareTextContent(content: String): Pair<Boolean, String> {
        val clean = content.trim()
        if (clean.isEmpty()) return false to "Nothing specified to share."
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, clean)
        }
        val chooser = Intent.createChooser(sendIntent, "Share via FLACTIS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(chooser)
            true to "Opened Android Share sheet."
        }.getOrElse {
            false to "Unable to open Android Share sheet."
        }
    }

    fun scroll(down: Boolean): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to scroll screens by voice."
        val ok = svc.performScroll(down)
        return if (ok) true to (if (down) "Scrolled down." else "Scrolled up.")
        else false to "Nothing scrollable detected on screen."
    }

    fun clickTarget(targetLabel: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to tap screen buttons and links."
        val ok = svc.clickNodeMatching(targetLabel)
        return if (ok) true to "Tapped \"$targetLabel\"."
        else false to "Couldn't find a screen element labeled \"$targetLabel\"."
    }

    fun typeText(text: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service for voice typing into fields."
        val ok = svc.typeTextIntoFocusedOrSearchField(text)
        return if (ok) true to "Typed \"$text\"."
        else false to "No editable input field is currently focused."
    }

    fun selectScreenText(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to select text on screen."
        val ok = svc.selectAllTextInFocusedField()
        return if (ok) true to "Selected text in the active field."
        else false to "No selectable text field found on screen."
    }

    fun openNewTab(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
        if (svc != null && (svc.clickNodeMatching("new tab") || svc.clickNodeMatching("switch or close tabs"))) {
            return true to "Opened new browser tab."
        }
        return openUrl("https://www.google.com", "Opened a fresh browser tab.")
    }

    fun readAccessiblePageText(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to read screen text aloud."
        val text = svc.collectReadableScreenText()
        return if (text.isNotBlank()) true to text
        else false to "No readable text found on the current screen."
    }

    fun goBack(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to navigate back."
        return if (svc.navigateBack()) true to "Navigated back." else false to "Back navigation unavailable."
    }
}
