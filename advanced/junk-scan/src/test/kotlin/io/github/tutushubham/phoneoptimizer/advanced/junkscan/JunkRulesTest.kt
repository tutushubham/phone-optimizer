package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import io.github.tutushubham.scan.PathPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ROOT = "/storage/emulated/0"
private const val OWN = "io.example.own"
private const val CACHE = "/data/user/0/$OWN/cache"
private const val OUTER_CACHE = "$ROOT/Android/data/$OWN/cache"

/** F9.4: the path allow-list, each protected place with its parent and child. */
class JunkRulesTest {
    private val rules = JunkRules(PathPolicy(OWN, listOf(ROOT)), ROOT, listOf(CACHE, OUTER_CACHE))

    @Test
    fun onlyTheNamedPatternsAreDeletable() {
        mapOf(
            "$ROOT/a.tmp" to Category.TempAndLog,
            "$ROOT/Download/a.LOG" to Category.TempAndLog,
            "$ROOT/Download/app.apk" to Category.Installers,
            "$ROOT/Download/old/" to Category.EmptyFolders,
            "$ROOT/Leftover/" to Category.EmptyFolders,
            "$CACHE/any/thing.jpg" to Category.OwnCache,
            "$OUTER_CACHE/x" to Category.OwnCache,
        ).forEach { (key, category) ->
            assertEquals(key, category, rules.categoryOf(key))
            assertFalse(key, rules.isProtected(key))
        }
    }

    @Test
    fun everythingElseIsProtected() {
        listOf(
            // Unresolved or empty.
            "",
            "/",
            " ",
            "a.tmp",
            "$ROOT/../0/a.tmp",
            "$ROOT/Download/../DCIM/a.tmp",
            "$ROOT//a.tmp",
            "$ROOT/./a.tmp",
            "$ROOT/Download//",
            // The roots, their parents and other volumes.
            ROOT,
            "$ROOT/",
            "/storage/emulated/",
            "/storage/emulated/1/a.tmp",
            "/storage/ABCD-1234/a.tmp",
            "/sdcard/a.tmp",
            "/system/a.log",
            // The user's files.
            "$ROOT/Download/report.pdf",
            "$ROOT/Download/tmp",
            "$ROOT/Download/.log",
            "$ROOT/Download/a.tmp.pdf",
            "$ROOT/Download/song.mp3",
            // In the trash, or still downloading.
            "$ROOT/Download/.trashed-1800000000-app.apk",
            "$ROOT/Download/.pending-1800000000-app.apk",
            "$ROOT/.trashed-1800000000-a.log",
            // User media, and thumbnails, which are kept with it.
            "$ROOT/DCIM/",
            "$ROOT/DCIM/a.tmp",
            "$ROOT/DCIM/Camera/",
            "$ROOT/dcim/a.log",
            "$ROOT/Pictures/x/",
            "$ROOT/Music/a.tmp",
            "$ROOT/Pictures/.thumbnails/1.jpg",
            "$ROOT/.thumbnails/1.jpg",
            // Other apps' data and the folders around it.
            "$ROOT/Android/",
            "$ROOT/Android/data/",
            "$ROOT/Android/data/com.other/",
            "$ROOT/Android/data/com.other/cache/a.tmp",
            "$ROOT/Android/media/com.other/a.tmp",
            "$ROOT/Android/obb/com.other/a.tmp",
            "$ROOT/android/a.tmp",
            "/data/data/com.other/cache/a.tmp",
            "/data/user/0/com.other/cache/a.tmp",
            "/data/user/0/",
            // This app's own data that is not cache.
            "/data/user/0/$OWN/files/datastore/factory_history.preferences_pb",
            "/data/user/0/$OWN/files/a.tmp",
            "/data/user/0/$OWN/",
            "$CACHE/",
            CACHE,
            "${CACHE}2/a.tmp",
            "$CACHE/folder/",
            "$CACHE/x/androidx.work.workdb.lck",
            "$ROOT/Android/data/$OWN/files/a.tmp",
            "$ROOT/Android/data/$OWN/files/x/",
            // Standard folders.
            "$ROOT/Download/",
            "$ROOT/download/",
            "$ROOT/Documents/",
        ).forEach { assertTrue("[$it] must be protected", rules.isProtected(it)) }
    }

    @Test
    fun mediaAndAppFoldersAreNotEntered() {
        listOf("DCIM", "Pictures", "music", "Android", "Android/media", "Download/../DCIM", "").forEach {
            assertFalse(it, rules.isSearched("$ROOT/$it"))
        }
        listOf("Download", "Documents", "Other", "Other/Media").forEach { assertTrue(it, rules.isSearched("$ROOT/$it")) }
        assertFalse(rules.isSearched(ROOT))
        assertFalse(rules.isSearched("/storage/emulated"))
    }
}
