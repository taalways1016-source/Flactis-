package com.example.flactis.youtube

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.flactis.accessibility.FlactisAccessibilityService

class YouTubeControlManager(context: Context) {
    private val appContext = context.applicationContext
    private val ytPackage = "com.google.android.youtube"

    fun openYouTube(): Pair<Boolean, String> {
        val launch = appContext.packageManager.getLaunchIntentForPackage(ytPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null && runCatching { appContext.startActivity(launch) }.isSuccess) {
            return true to "Opened YouTube."
        }
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(web)
            true to "YouTube app not installed; opened YouTube in browser."
        }.getOrElse { false to "Could not open YouTube." }
    }

    fun searchYouTube(query: String): Pair<Boolean, String> {
        val clean = query.trim()
        if (clean.isEmpty()) return openYouTube()
        val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(clean)}")
        val ytIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(ytPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { appContext.startActivity(ytIntent) }.isSuccess) {
            return true to "Searching YouTube for \"$clean\"."
        }
        val webIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(webIntent)
            true to "Searching YouTube in browser for \"$clean\"."
        }.getOrElse { false to "Unable to open YouTube search." }
    }

    fun scrollVideosOrShorts(down: Boolean = true): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to scroll YouTube feeds and Shorts."
        return if (svc.performScroll(down)) {
            true to "Scrolled YouTube."
        } else {
            false to "Could not scroll YouTube."
        }
    }

    fun likeOrDislike(like: Boolean): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to interact with YouTube controls."
        val target = if (like) "like" else "dislike"
        return if (svc.clickNodeMatching(target)) {
            true to (if (like) "Tapped Like on video." else "Tapped Dislike on video.")
        } else {
            false to "Could not locate the $target button on the current screen."
        }
    }

    fun commentOnVideo(commentText: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to post confirmed comments."
        svc.clickNodeMatching("comment")
        val typed = svc.typeTextIntoFocusedOrSearchField(commentText)
        return if (typed) {
            svc.clickNodeMatching("send")
            true to "Prepared and submitted your confirmed comment."
        } else {
            false to "Open the YouTube comment box first, then confirm your comment."
        }
    }

    fun subscribeOrUnsubscribe(action: String): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to manage subscriptions."
        val ok = svc.clickNodeMatching(action)
        return if (ok) true to "Completed $action action on channel."
        else false to "Could not locate \"$action\" button on screen."
    }
}
