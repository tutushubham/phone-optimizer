package io.github.tutushubham.phoneoptimizer

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every permission and special access in this flavor's merged manifest has a disclosure (runs once per flavor).
 * A new permission fails here until it has one, or is listed as granted at install with nothing to ask.
 * That the disclosure is shown before the request is tested by the feature that asks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class DisclosureCoverageTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    // Permission to the disclosure body that covers it, and the name the body must give the access.
    private val disclosed =
        mapOf(
            "android.permission.WRITE_SETTINGS" to ("brightness_disclosure_body" to "Modify system settings"),
            "android.permission.PACKAGE_USAGE_STATS" to ("cache_disclosure_body" to "Usage access"),
            "android.permission.MANAGE_EXTERNAL_STORAGE" to ("all_files_disclosure_body" to "all files access"),
            "android.permission.READ_MEDIA_IMAGES" to ("large_media_disclosure_body" to "photos and videos"),
            "android.permission.READ_MEDIA_VIDEO" to ("large_media_disclosure_body" to "photos and videos"),
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED" to ("large_media_disclosure_body" to "photos and videos"),
            "android.permission.READ_EXTERNAL_STORAGE" to ("large_media_disclosure_body" to "photos and videos"),
        )

    // Normal or own-signature permissions, brought in by libraries: Android never asks the user for them.
    private val grantedAtInstall =
        setOf(
            // WorkManager, through the widget.
            "android.permission.WAKE_LOCK",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.FOREGROUND_SERVICE",
            // AndroidX core, own signature.
            "io.github.tutushubham.phoneoptimizer.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
            // Compose UI test activity: in the unit test manifest only.
            "android.permission.REORDER_TASKS",
        )

    @Test
    fun everyPermissionTheUserGrantsHasADisclosure() {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val asked = info.requestedPermissions.orEmpty().toSet() - grantedAtInstall
        // An empty manifest read would pass on nothing; F4 asks for usage access in both flavors.
        assertTrue("merged manifest not read", "android.permission.PACKAGE_USAGE_STATS" in asked)

        assertEquals("permissions without a disclosure", emptySet<String>(), asked - disclosed.keys)
        asked.forEach { permission ->
            val (name, access) = disclosed.getValue(permission)
            val id = context.resources.getIdentifier(name, "string", context.packageName)
            assertTrue("$permission: no string $name", id != 0)
            assertTrue("$permission: $name does not name $access", access in context.getString(id))
        }
    }
}
