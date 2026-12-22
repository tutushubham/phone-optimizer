package io.github.tutushubham.phoneoptimizer.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.tutushubham.access.AccessManager
import io.github.tutushubham.access.usageAccess
import io.github.tutushubham.access.writeSettingsAccess
import io.github.tutushubham.phoneoptimizer.FlavorAccess
import io.github.tutushubham.prefs.SettingsRepository
import javax.inject.Singleton

/** The app-wide stores: stored settings (X3) and the accesses this build can ask for (X2). */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun settingsRepository(
        @ApplicationContext context: Context,
    ): SettingsRepository = SettingsRepository(context)

    /** Display settings and usage access for the features here, plus the flavor's own. A manifest without the permission reads as unavailable. */
    @Provides
    @Singleton
    fun accessManager(
        @ApplicationContext context: Context,
    ): AccessManager =
        AccessManager(
            listOf(writeSettingsAccess(context), usageAccess(context)) + FlavorAccess.providers(context),
        )
}
