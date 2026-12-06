package com.example.flactis.social

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.flactis.accessibility.FlactisAccessibilityService

class SocialControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val igPackage = "com.instagram.android"
    private val fbPackage = "com.facebook.katana"

    fun openInstagram(): Pair<Boolean, String> {
        val launch = appContext.packageManager.getLaunchIntentForPackage(igPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null && runCatching { appContext.startActivity(launch) }.isSuccess) {
            return true to "Opened Instagram."
        }
        return openWebFallback("https://www.instagram.com", "Instagram")
    }

    fun openFacebook(): Pair<Boolean, String> {
        val launch = appContext.packageManager.getLaunchIntentForPackage(fbPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null && runCatching { appContext.startActivity(launch) }.isSuccess) {
            return true to "Opened Facebook."
        }
        return openWebFallback("https://www.facebook.com", "Facebook")
    }

    fun searchProfile(platform: String, profileName: String): Pair<Boolean, String> {
        val clean = profileName.trim().removePrefix("@")
        if (clean.isEmpty()) return false to "Please specify a profile name."
        val url = if (platform.equals("instagram", true)) {
            "https://www.instagram.com/$clean/"
        } else {
            "https://www.facebook.com/search/top/?q=${Uri.encode(clean)}"
        }
        val pkg = if (platform.equals("instagram", true)) igPackage else fbPackage
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(appIntent) }.isSuccess) {
            return true to "Opened $clean on $platform."
        }
        return openWebFallback(url, platform)
    }

    fun scrollFeedOrReels(down: Boolean = true): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to scroll social feeds or Reels."
        return if (svc.performScroll(down)) true to "Scrolled feed." else false to "Unable to scroll screen."
    }

    fun likePost(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to like posts."
        return if (svc.clickNodeMatching("like")) true to "Toggled Like." else false to "Like button not found on screen."
    }

    fun sharePost(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to share posts."
        return if (svc.clickNodeMatching("share")) true to "Opened Share sheet." else false to "Share button not found on screen."
    }

    fun commentWithConfirmation(commentText: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to comment."
        svc.clickNodeMatching("comment")
        return if (svc.typeTextIntoFocusedOrSearchField(commentText)) {
            svc.clickNodeMatching("post") || svc.clickNodeMatching("send")
            true to "Submitted confirmed comment."
        } else {
            false to "Open a post's comment input field first."
        }
    }

    fun followOrUnfollow(action: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to follow/unfollow."
        return if (svc.clickNodeMatching(action)) true to "Completed $action." else false to "\"$action\" button not found."
    }

    private fun openWebFallback(url: String, label: String): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened $label in browser."
        }.getOrElse { false to "Could not open $label." }
    }
}
