package io.github.tutushubham.phoneoptimizer

import android.Manifest
import android.app.AppOpsManager
import android.app.Application
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.feature.FeatureEntry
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
        setGranted(false)
        show(FakeFeature("scan", requiredAccess = setOf(AccessId.AllFiles)))
        val copy = FlavorAccess.copy.getValue(AccessId.AllFiles)
        val open = app.getString(copy.open)
        val title = app.getString(copy.disclosure.title)

        rule.onNodeWithText(open).performScrollTo().performClick()
        rule.onNodeWithText(title).assertExists()
        // The disclosure names the feature that uses the access and what it does with it.
        rule.onNodeWithText("Junk scan uses", substring = true).assertExists()
        assertNull(shadowOf(app).nextStartedActivity)
        rule.onNodeWithText(app.getString(copy.disclosure.decline)).performClick()
        rule.onAllNodesWithText(title).assertCountEquals(0)
        assertNull(shadowOf(app).nextStartedActivity)

        rule.onNodeWithText(open).performScrollTo().performClick()
        rule.onNodeWithText(app.getString(copy.disclosure.accept)).performClick()
        rule.waitForIdle()
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, shadowOf(app).nextStartedActivity?.action)
    }

    @Test
    fun noGrantIsOfferedWhileNoFeatureUsesTheAccess() {
        if (!full) return
        setGranted(false)
        show()
        val copy = FlavorAccess.copy.getValue(AccessId.AllFiles)

        rule.onNodeWithText(app.getString(copy.name)).assertExists()
        rule.onAllNodesWithText(app.getString(copy.open)).assertCountEquals(0)
    }

    @Test
    fun aGrantedAccessOpensTheSystemScreenSoItCanBeTurnedOff() {
        if (!full) return
        setGranted(true)
        show()
        val copy = FlavorAccess.copy.getValue(AccessId.AllFiles)

        rule.onNodeWithText(app.getString(copy.open)).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText(app.getString(copy.disclosure.title)).assertCountEquals(0)
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, shadowOf(app).nextStartedActivity?.action)
    }

    // Robolectric reports the access as granted until the app op says otherwise.
    private fun setGranted(granted: Boolean) {
        val mode = if (granted) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED
        shadowOf(app.getSystemService(AppOpsManager::class.java))
            .setMode("android:manage_external_storage", Process.myUid(), app.packageName, mode)
    }

    private fun show(vararg features: FeatureEntry) {
        rule.setContent { PermissionsScreen(AccessManager(FlavorAccess.providers(app)), FeatureRegistry(features.toList())) }
    }
}
