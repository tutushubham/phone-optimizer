package io.github.tutushubham.phoneoptimizer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.tutushubham.phoneoptimizer.feature.widget.WidgetButton
import io.github.tutushubham.widgetkit.deepLinkIntent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A widget button through the real activity: the screen opens once, and not again when the activity is recreated. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class WidgetLinkTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun started(flags: Int = 0): List<String?> {
        val link = deepLinkIntent(context, WidgetButton.BatterySaver.uri).setClass(context, MainActivity::class.java)
        link.addFlags(flags)
        ActivityScenario.launch<MainActivity>(link).use { it.recreate() }
        val app = shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
        return generateSequence { app.nextStartedActivity }
            .map { it.action }
            .filter { it == Settings.ACTION_BATTERY_SAVER_SETTINGS }
            .toList()
    }

    @Test
    fun opensTheScreenOnce() = assertEquals(1, started().size)

    @Test
    fun aButtonWhileTheAppIsOpenKeepsTheRunningActivity() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val link = deepLinkIntent(context, WidgetButton.BatterySaver.uri)
                val target = context.packageManager.resolveActivity(link, PackageManager.MATCH_DEFAULT_ONLY)
                assertEquals(ActivityInfo.LAUNCH_SINGLE_TOP, target?.activityInfo?.launchMode)
                shadowOf(activity).callOnNewIntent(link)
                assertEquals(Settings.ACTION_BATTERY_SAVER_SETTINGS, shadowOf(activity).nextStartedActivity?.action)
            }
        }
    }

    @Test
    fun aLaunchFromRecentsDoesNotOpenItAgain() = assertEquals(0, started(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY).size)

    @Test
    fun everyLinkResolvesToThisAppsActivity() {
        WidgetButton.entries.forEach {
            val found =
                context.packageManager.resolveActivity(
                    deepLinkIntent(context, it.uri),
                    PackageManager.MATCH_DEFAULT_ONLY,
                )
            assertEquals(ComponentName(context, MainActivity::class.java).className, found?.activityInfo?.name)
        }
    }
}
