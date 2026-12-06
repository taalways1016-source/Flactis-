package com.example.flactis.applications

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val icon: Drawable?
)

class InstalledAppsManager(context: Context) {
    private val appContext = context.applicationContext
    private val pm = appContext.packageManager

    fun loadInstalledApps(): List<InstalledAppInfo> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        return resolveInfos
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkgName = info.activityInfo.packageName
                val appInfo = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getApplicationInfo(pkgName, PackageManager.ApplicationInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getApplicationInfo(pkgName, 0)
                    }
                }.getOrNull()
                val pkgInfo = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkgName, 0)
                    }
                }.getOrNull()

                val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val vCode = if (pkgInfo != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
                    else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
                } else 0L

                InstalledAppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = pkgName,
                    versionName = pkgInfo?.versionName ?: "1.0",
                    versionCode = vCode,
                    isSystemApp = isSystem,
                    icon = runCatching { info.loadIcon(pm) }.getOrNull()
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun findBestMatch(spokenName: String): InstalledAppInfo? {
        val query = spokenName.trim().lowercase()
        if (query.isEmpty()) return null
        val apps = loadInstalledApps()
        return apps.firstOrNull { it.label.lowercase() == query }
            ?: apps.firstOrNull { it.label.lowercase().startsWith(query) }
            ?: apps.firstOrNull { it.label.lowercase().contains(query) }
            ?: apps.firstOrNull { it.packageName.lowercase().contains(query) }
    }

    fun launchAppByPackage(packageName: String, label: String = packageName): Pair<Boolean, String> {
        val intent = pm.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false to "$label is not installed or cannot be launched directly."
        return runCatching {
            appContext.startActivity(intent)
            true to "Opening $label."
        }.getOrElse {
            false to "Failed to launch $label."
        }
    }

    fun launchAppByName(spokenName: String): Pair<Boolean, String> {
        val match = findBestMatch(spokenName)
            ?: return false to "I couldn't find an installed app named \"$spokenName\"."
        return launchAppByPackage(match.packageName, match.label)
    }

    fun openAppSettings(packageName: String): Pair<Boolean, String> {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Android App Info screen."
        }.getOrElse {
            false to "Could not open app settings."
        }
    }

    fun requestUninstall(packageName: String, label: String): Pair<Boolean, String> {
        if (packageName == appContext.packageName) {
            return false to "Use Android Settings to uninstall FLACTIS."
        }
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Opened Android uninstall confirmation for $label."
        }.getOrElse {
            false to "Could not request uninstall for $label."
        }
    }

    fun checkAppUpdatesOnStore(packageName: String, label: String): Pair<Boolean, String> {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            appContext.startActivity(marketIntent)
            true to "Opened store page to check updates for $label."
        }.getOrElse {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching {
                appContext.startActivity(webIntent)
                true to "Opened web store listing for $label."
            }.getOrElse {
                false to "No store or browser available to check updates."
            }
        }
    }

    fun requestApkInstallFromUri(apkUri: Uri): Pair<Boolean, String> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            appContext.startActivity(intent)
            true to "Launched Android's package installer confirmation screen."
        }.getOrElse {
            false to "Android blocked or could not open this APK installer."
        }
    }
}
