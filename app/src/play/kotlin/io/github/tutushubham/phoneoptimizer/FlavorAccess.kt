package io.github.tutushubham.phoneoptimizer

import android.content.Context
import io.github.tutushubham.access.AccessProvider
import io.github.tutushubham.model.AccessId

/** play asks for no access beyond the shared ones (docs/architecture.md 5.2). */
internal object FlavorAccess {
    fun providers(context: Context): List<AccessProvider> = emptyList()

    val copy: Map<AccessId, AccessCopy> = emptyMap()
}
