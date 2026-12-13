package io.github.tutushubham.phoneoptimizer.feature.cachehelper

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/** One launchable app. [cacheBytes] is null when Android did not report a size. */
internal data class AppRow(
    val packageName: String,
    val label: String,
    val system: Boolean,
    val cacheBytes: Long? = null,
)

/**
 * F4.3: the apps to go through, in the order they were ticked. [position] equal to the size means done.
 * [opened] holds the apps whose App Info screen did open; [before] their cache sizes at the start.
 */
internal data class GuidedQueue(
    val apps: List<String>,
    val position: Int = 0,
    val opened: Set<String> = emptySet(),
    val removed: Int = 0,
    val before: Map<String, Long> = emptyMap(),
) {
    val current: String? get() = apps.getOrNull(position)
    val done: Boolean get() = position >= apps.size

    fun forward(): GuidedQueue = copy(position = (position + 1).coerceAtMost(apps.size))

    fun back(): GuidedQueue = copy(position = (position - 1).coerceAtLeast(0))

    fun markOpened(packageName: String): GuidedQueue = copy(opened = opened + packageName)

    /** Drops apps that are no longer [installed], keeping the position on the same app or the one after it. */
    fun reconcile(installed: Set<String>): GuidedQueue {
        val kept = apps.filter { it in installed }
        if (kept.size == apps.size) return this
        return copy(
            apps = kept,
            position = apps.take(position).count { it in installed },
            opened = opened.intersect(installed),
            removed = removed + apps.size - kept.size,
        )
    }
}

internal data class CacheHelperState(
    val selected: List<String> = emptyList(),
    val query: String = "",
    val bySize: Boolean = false,
    val queue: GuidedQueue? = null,
) {
    fun toggle(packageName: String): CacheHelperState =
        copy(selected = if (packageName in selected) selected - packageName else selected + packageName)

    fun reconcile(installed: Set<String>): CacheHelperState =
        copy(selected = selected.filter { it in installed }, queue = queue?.reconcile(installed))
}

/** Survives rotation, fold changes and process death: the user leaves for system screens during the queue. */
internal val CacheHelperStateSaver: Saver<CacheHelperState, Any> =
    listSaver(
        save = { state ->
            val queue = state.queue
            listOf(
                ArrayList(state.selected),
                state.query,
                state.bySize,
                queue != null,
                ArrayList(queue?.apps.orEmpty()),
                queue?.position ?: 0,
                ArrayList(queue?.opened.orEmpty()),
                queue?.removed ?: 0,
                ArrayList(queue?.before?.keys.orEmpty()),
                ArrayList(queue?.before?.values.orEmpty()),
            )
        },
        restore = { saved ->
            @Suppress("UNCHECKED_CAST")
            fun strings(index: Int) = saved[index] as List<String>

            @Suppress("UNCHECKED_CAST")
            val sizes = saved[9] as List<Long>
            val queue =
                GuidedQueue(
                    apps = strings(4),
                    position = saved[5] as Int,
                    opened = strings(6).toSet(),
                    removed = saved[7] as Int,
                    before = strings(8).zip(sizes).toMap(),
                )
            CacheHelperState(
                selected = strings(0),
                query = saved[1] as String,
                bySize = saved[2] as Boolean,
                queue = queue.takeIf { saved[3] as Boolean },
            )
        },
    )

/** The rows to list: the search applied, then by reported size, or user apps A-Z followed by system apps. */
internal fun visibleApps(
    apps: List<AppRow>,
    query: String,
    bySize: Boolean,
): List<AppRow> {
    val byName = compareBy<AppRow>({ it.system }, { it.label.lowercase() })
    val order = if (bySize) compareByDescending<AppRow> { it.cacheBytes ?: -1L }.then(byName) else byName
    return apps.filter { it.label.contains(query.trim(), ignoreCase = true) }.sortedWith(order)
}
