package io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.model.AccessState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "All files access". Without `MANAGE_EXTERNAL_STORAGE` in the manifest the state is [AccessState.Unavailable].
 * The grant is made on a system screen: show the disclosure first, then call [request].
 */
public fun allFilesAccess(context: Context): AccessProvider =
    // The File overload for the primary storage: the no-argument one crashes under Robolectric.
    AllFilesAccess(context.applicationContext) {
        Environment.isExternalStorageManager(Environment.getExternalStorageDirectory())
    }

/** [isManager] is separate so tests can answer for the platform. */
internal class AllFilesAccess(
    private val app: Context,
    private val isManager: () -> Boolean,
) : AccessProvider {
    override val id: AccessId = AccessId.AllFiles

    private val current = MutableStateFlow(read())

    override val state: StateFlow<AccessState> = current.asStateFlow()

    override fun refresh() {
        current.value = read()
    }

    // This app's own page first; some phones only have the list of apps.
    override fun request(): Boolean =
        current.value != AccessState.Unavailable &&
            (
                open(
                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                        .setData(Uri.fromParts("package", app.packageName, null)),
                ) || open(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            )

    private fun open(intent: Intent): Boolean =
        try {
            app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }

    private fun read(): AccessState {
        // The PackageInfoFlags overload needs API 33.
        @Suppress("DEPRECATION")
        val info = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        return when {
            info.requestedPermissions?.contains(Manifest.permission.MANAGE_EXTERNAL_STORAGE) != true -> {
                AccessState.Unavailable
            }

            isManager() -> {
                AccessState.Granted
            }

            else -> {
                AccessState.Needed
            }
        }
    }
}
