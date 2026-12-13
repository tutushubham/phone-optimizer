package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class InstalledAppsTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test
    fun listsLaunchableAppsOncePerPackage() {
        val packages = shadowOf(context.packageManager)
        val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        listOf("One", "Two").forEach {
            val activity = ComponentName("com.example.app", "com.example.app.$it")
            packages.addActivityIfNotPresent(activity)
            packages.addIntentFilterForActivity(activity, launcher)
        }
        val hidden = ComponentName("com.example.hidden", "com.example.hidden.Main")
        packages.addActivityIfNotPresent(hidden)

        val apps = launchableApps(context) { 7L }

        assertEquals(1, apps.count { it.packageName == "com.example.app" })
        assertTrue(apps.none { it.packageName == "com.example.hidden" })
        assertEquals(7L, apps.first().cacheBytes)
    }

    @Test
    fun appInfoOpensForThePackage() {
        val activity = Robolectric.buildActivity(android.app.Activity::class.java).setup().get()
        assertTrue(openAppInfo(activity, "com.example.app"))
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.action)
        assertEquals("package:com.example.app", started.dataString)
    }
}
