package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import io.github.tutushubham.safety.ProtectedList
import io.github.tutushubham.scan.DeleteVerdict
import io.github.tutushubham.scan.PathPolicy

internal enum class Category { OwnCache, EmptyFolders, TempAndLog, Installers }

/**
 * F9.4, the allow-list: a key is deletable only when it falls in a [Category]; everything else is protected. A key is an
 * absolute path with `/` separators, and a folder's key ends in `/`. [PathPolicy] rules out media and other apps' data;
 * this narrows what is left to the patterns the screen names. [ownCaches] are this app's cache folders.
 */
internal class JunkRules(
    private val policy: PathPolicy,
    val sharedRoot: String,
    val ownCaches: List<String>,
) : ProtectedList {
    override fun isProtected(key: String): Boolean = categoryOf(key) == null

    fun categoryOf(key: String): Category? {
        val folder = key.endsWith("/")
        val path = key.removeSuffix("/")
        if (!isPlain(path) || policy.canDelete(path) != DeleteVerdict.Allowed) return null
        if (ownCaches.any { path.startsWith("$it/") }) {
            // A library holds its lock file while it works (WorkManager keeps one here).
            return Category.OwnCache.takeUnless { folder || path.endsWith(".lck") }
        }
        val inside = insideShared(path) ?: return null
        if (folder) {
            // Android makes these again, or an app expects them.
            val standard = inside.size == 1 && inside.first().lowercase() in STANDARD_FOLDERS
            return Category.EmptyFolders.takeUnless { standard }
        }
        val name = inside.last()
        // Android's names for a file in the trash and for a download that is not finished.
        if (name.startsWith(".trashed-") || name.startsWith(".pending-")) return null
        return when (if (name.lastIndexOf('.') > 0) name.substringAfterLast('.').lowercase() else "") {
            "tmp", "log" -> Category.TempAndLog
            "apk" -> Category.Installers
            else -> null
        }
    }

    /** Whether a scan enters this folder of shared storage. Media folders and `Android` are never walked. */
    fun isSearched(folder: String): Boolean =
        isPlain(folder) && insideShared(folder) != null && policy.canDelete("$folder/x") == DeleteVerdict.Allowed

    /** Null outside shared storage, for its root, and in its `Android` folder. */
    private fun insideShared(path: String): List<String>? {
        if (!path.startsWith("$sharedRoot/")) return null
        return path.removePrefix("$sharedRoot/").split('/').takeUnless { it.first().equals("android", ignoreCase = true) }
    }

    // A path that needs normalising is refused, not repaired.
    private fun isPlain(path: String) = path.startsWith("/") && path.drop(1).split('/').none { it.isEmpty() || it == "." || it == ".." }

    private companion object {
        val STANDARD_FOLDERS = setOf("download", "downloads", "documents", "screenshots")
    }
}
