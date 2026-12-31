package io.github.tutushubham.phoneoptimizer

import android.content.Context
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.allFilesAccess
import io.github.tutushubham.phoneoptimizer.advanced.restrictedaccess.R as RestrictedR

/** The accesses only this flavor can ask for (docs/architecture.md 5.2). */
internal object FlavorAccess {
    fun providers(context: Context): List<AccessProvider> = listOf(allFilesAccess(context))

    val copy: Map<AccessId, AccessCopy> =
        mapOf(
            AccessId.AllFiles to
                AccessCopy(
                    name = RestrictedR.string.all_files_name,
                    open = RestrictedR.string.all_files_open,
                    disclosure =
                        DisclosureCopy(
                            title = RestrictedR.string.all_files_disclosure_title,
                            body = RestrictedR.string.all_files_disclosure_body,
                            accept = RestrictedR.string.all_files_disclosure_accept,
                            decline = RestrictedR.string.all_files_disclosure_decline,
                            settingsNote = RestrictedR.string.all_files_disclosure_settings_note,
                            settings = RestrictedR.string.all_files_disclosure_settings,
                        ),
                ),
        )
}
