package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import android.app.usage.StorageStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings

/** F4.1: what the launcher shows, one row per package. Needs no QUERY_ALL_PACKAGES. */
internal fun launchableApps(
    context: Context,
    cacheBytes: (String) -> Long?,
): List<AppRow> {
    val packages = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packages
        .queryIntentActivities(launcher, 0)
        .distinctBy { it.activityInfo.packageName }
        .map {
            AppRow(
                packageName = it.activityInfo.packageName,
                label = it.loadLabel(packages).toString(),
                system = it.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                cacheBytes = cacheBytes(it.activityInfo.packageName),
            )
        }
}

/** F4.2: the size Android reports, or null on any refusal. Needs usage access. */
internal fun reportedCacheBytes(context: Context): (String) -> Long? {
    val stats = context.getSystemService(StorageStatsManager::class.java)
    return { packageName ->
        runCatching {
            stats?.queryStatsForPackage(StorageManager.UUID_DEFAULT, packageName, Process.myUserHandle())?.cacheBytes
        }.getOrNull()
    }
}

/** Opens the app's App Info screen; false when the phone has none to open. */
internal fun openAppInfo(
    context: Context,
    packageName: String,
): Boolean =
    try {
        val page = Uri.fromParts("package", packageName, null)
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, page))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
