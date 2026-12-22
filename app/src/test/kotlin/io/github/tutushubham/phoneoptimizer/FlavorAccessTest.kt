package io.github.tutushubham.phoneoptimizer

import android.Manifest
import android.app.AppOpsManager
import android.app.Application
import android.content.pm.PackageManager
import android.os.Process
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.feature.FeatureRegistry
import io.github.tutushubham.model.AccessId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** All files access is in full only; runs once per flavor. */
@RunWith(RobolectricTestRunner::class)
class FlavorAccessTest {
    @get:Rule
    val rule = createComposeRule()

    private val app: Application = RuntimeEnvironment.getApplication()
    private val full = BuildConfig.FLAVOR == "full"

    @Test
    fun onlyFullDeclaresAndProvidesAllFilesAccess() {
        @Suppress("DEPRECATION")
        val declared = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions
        assertEquals(full, Manifest.permission.MANAGE_EXTERNAL_STORAGE in declared.orEmpty())
        val expected = if (full) listOf(AccessId.AllFiles) else emptyList()
        assertEquals(expected, FlavorAccess.providers(app).map { it.id })
        assertEquals(expected.toSet(), FlavorAccess.copy.keys)
    }

    @Test
    fun theSystemScreenOpensOnlyAfterTheDisclosureIsAccepted() {
        if (!full) return
        // Robolectric reports the access as granted until the app op says otherwise.
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode("android:manage_external_storage", Process.myUid(), app.packageName, AppOpsManager.MODE_IGNORED)
        val copy = FlavorAccess.copy.getValue(AccessId.AllFiles)
        rule.setContent { PermissionsScreen(AccessManager(FlavorAccess.providers(app)), FeatureRegistry(emptyList())) }
        val open = app.getString(copy.open)
        val title = app.getString(copy.disclosure.title)

        rule.onNodeWithText(open).performScrollTo().performClick()
        rule.onNodeWithText(title).assertExists()
        rule.onNodeWithText(app.getString(copy.disclosure.decline)).performClick()
        rule.onAllNodesWithText(title).assertCountEquals(0)
        assertNull(shadowOf(app).nextStartedActivity)

        rule.onNodeWithText(open).performScrollTo().performClick()
        rule.onNodeWithText(app.getString(copy.disclosure.accept)).performClick()
        rule.waitForIdle()
        assertEquals(
            android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            shadowOf(app).nextStartedActivity?.action,
        )
    }
}
