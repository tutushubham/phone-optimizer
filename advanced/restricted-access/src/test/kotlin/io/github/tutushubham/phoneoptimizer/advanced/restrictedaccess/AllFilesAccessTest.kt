package io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess

import android.app.Application
import android.content.Intent
import android.provider.Settings
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AllFilesAccessTest {
    private val app: Application = RuntimeEnvironment.getApplication()

    @Test
    fun stateFollowsTheSystemGrantOnRefresh() {
        var granted = false
        val access = AllFilesAccess(app) { granted }
        assertEquals(AccessId.AllFiles, access.id)
        assertEquals(AccessState.Needed, access.state.value)

        granted = true
        access.refresh()
        assertEquals(AccessState.Granted, access.state.value)

        granted = false
        access.refresh()
        assertEquals(AccessState.Needed, access.state.value)
    }

    @Test
    fun requestOpensThisAppsPage() {
        assertTrue(AllFilesAccess(app) { false }.request())
        val intent: Intent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, intent.action)
        assertEquals("package:${app.packageName}", intent.dataString)
        assertNull(shadowOf(app).nextStartedActivity)
    }
}
