package com.example.flactis.files

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import com.example.flactis.accessibility.FlactisAccessibilityService

class CameraMediaManager(context: Context) {
    private val appContext = context.applicationContext

    fun openCamera(): Pair<Boolean, String> {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Camera."
        }.getOrElse {
            false to "No camera app available on this device."
        }
    }

    fun takePhoto(): Pair<Boolean, String> {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Camera ready to take a photo."
        }.getOrElse {
            false to "Unable to launch camera capture."
        }
    }

    fun recordVideo(): Pair<Boolean, String> {
        val intent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Camera in video recording mode."
        }.getOrElse {
            false to "Unable to launch video camera."
        }
    }

    fun takeScreenshot(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
            ?: return false to "Enable FLACTIS Accessibility Service to capture screenshots hands-free."
        val ok = svc.takeScreenshot()
        return if (ok) {
            true to "Screenshot captured."
        } else {
            false to "Device denied programmatic screenshot action."
        }
    }

    fun triggerScreenRecording(): Pair<Boolean, String> {
        val svc = FlactisAccessibilityService.getInstance()
        return if (svc != null && svc.openQuickSettings()) {
            true to "Opened Quick Settings so you can tap Android's Screen Record tile (Android requires user consent per recording session)."
        } else {
            false to "Enable FLACTIS Accessibility Service to open Quick Settings for Android's built-in Screen Recorder."
        }
    }
}
