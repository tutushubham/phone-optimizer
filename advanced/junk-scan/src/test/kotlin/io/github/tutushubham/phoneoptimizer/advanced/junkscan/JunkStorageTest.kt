package io.github.tutushubham.phoneoptimizer.advanced.junkscan

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.nio.file.Files

/** F9.1, F9.3 and F9.4 on real files. */
@RunWith(RobolectricTestRunner::class)
class JunkStorageTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var phone: Phone

    @Before
    fun seed() {
        phone = Phone(temporary.root)
        phone.file("top.tmp", 3)
        phone.file("Download/debug.log", 20)
        phone.file("Download/app.apk", 30)
        phone.file("Download/report.pdf")
        phone.folder("Download/empty")
        phone.folder("Documents")
        phone.folder("Pictures/none")
        phone.file("DCIM/a.tmp")
        phone.file("Android/media/com.other/a.tmp")
        phone.file("Android/data/$OWN_PACKAGE/cache/c.bin", 40)
        phone.file("Android/data/$OWN_PACKAGE/files/keep.tmp")
    }

    private fun scan(scope: ScanScope = ScanScope.AllFiles) = ScanRun().also { runBlocking { phone.storage().scan(scope, it) } }

    private fun ScanRun.keys() = findings.associate { it.key.removePrefix(phone.key("")) to it.sizeBytes }

    private fun finding(path: String) = scan().findings.single { it.key == phone.key(path) }

    private val expected =
        mapOf(
            "top.tmp" to 3L,
            "Download/debug.log" to 20L,
            "Download/app.apk" to 30L,
            "Download/empty/" to 0L,
            "Android/data/$OWN_PACKAGE/cache/c.bin" to 40L,
        )

    @Test
    fun findsRealFilesWithTheirSizeAndNothingProtected() {
        val run = scan()
        assertEquals(expected, run.keys())
        assertFalse(run.accessLost)
        assertEquals(emptyList<String>(), run.unreadable)
    }

    @Test
    fun withoutTheAccessNoFolderIsCalledEmptyAndOnlyTheCacheIsFound() {
        phone.accessChecksLeft = 0
        val run = scan()
        assertTrue(run.accessLost)
        assertEquals(setOf("Android/data/$OWN_PACKAGE/cache/c.bin"), run.keys().keys)
    }

    @Test
    fun accessLostBeforeTheEmptyFoldersKeepsTheFilesFoundUntilThen() {
        // On for the first listing only: the empty folder's own check fails.
        phone.accessChecksLeft = 1
        val run = scan()
        assertTrue(run.accessLost)
        assertEquals(expected.keys - "Download/empty/", run.keys().keys)
    }

    @Test
    fun theCacheScopeLooksNowhereElse() {
        phone.accessChecksLeft = 0
        val run = scan(ScanScope.OwnCache)
        assertFalse(run.accessLost)
        assertEquals(setOf("Android/data/$OWN_PACKAGE/cache/c.bin"), run.keys().keys)
    }

    @Test
    fun aCancelledScanStopsAndKeepsWhatItFound() {
        repeat(300) { phone.file("Many/$it.tmp") }
        lateinit var run: ScanRun
        runBlocking {
            try {
                coroutineScope {
                    run = ScanRun { _, _ -> cancel() }
                    launch { phone.storage().scan(ScanScope.AllFiles, run) }
                }
            } catch (_: CancellationException) {
            }
        }
        assertTrue("${run.checked}", run.checked in 100..199)
        assertTrue(run.findings.isNotEmpty())
    }

    @Test
    fun deletesAFileAndAnEmptyFolder() {
        listOf("Download/debug.log", "Download/empty/", "Android/data/$OWN_PACKAGE/cache/c.bin").forEach {
            assertNull(it, phone.storage().delete(finding(it)))
            assertFalse(it, File(phone.root, it).exists())
        }
        assertTrue(File(phone.root, "Download/report.pdf").exists())
    }

    @Test
    fun aFolderThatFilledUpSinceTheScanStays() {
        val empty = finding("Download/empty/")
        val added = phone.file("Download/empty/letter.txt")
        assertEquals(DeleteFailure.Changed, phone.storage().delete(empty))
        assertTrue(added.exists())
    }

    @Test
    fun aFileThatChangedOrWentSinceTheScanIsReported() {
        val log = finding("Download/debug.log")
        val apk = finding("Download/app.apk")
        phone.file("Download/debug.log", 21)
        File(apk.key).delete()
        assertEquals(DeleteFailure.Changed, phone.storage().delete(log))
        assertTrue(File(log.key).exists())
        assertEquals(DeleteFailure.Gone, phone.storage().delete(apk))
    }

    @Test
    fun withoutTheAccessOnlyTheCacheIsDeleted() {
        val log = finding("Download/debug.log")
        val cached = finding("Android/data/$OWN_PACKAGE/cache/c.bin")
        phone.accessChecksLeft = 0
        assertEquals(DeleteFailure.AccessOff, phone.storage().delete(log))
        assertTrue(File(log.key).exists())
        assertNull(phone.storage().delete(cached))
    }

    @Test
    fun aFindingTheRulesDoNotAllowIsNeverDeleted() {
        val photo = phone.file("DCIM/b.jpg")
        val forged = Finding(phone.key("DCIM/b.jpg"), Category.TempAndLog, photo.length(), photo.lastModified())
        assertEquals(DeleteFailure.Protected, phone.storage().delete(forged))
        assertTrue(photo.exists())
    }

    @Test
    fun nothingIsDeletedThroughALink() {
        val kept = phone.file("Documents/real/a.tmp")
        val cached = phone.file("Android/data/$OWN_PACKAGE/files/b.bin")
        val links =
            mapOf(
                // A folder above the file, the file itself, and both kinds inside the cache.
                "Linked" to kept.parentFile!!,
                "Download/link.tmp" to kept,
                "Android/data/$OWN_PACKAGE/cache/folder" to cached.parentFile!!,
                "Android/data/$OWN_PACKAGE/cache/link.bin" to cached,
            )
        links.forEach { (link, target) -> Files.createSymbolicLink(File(phone.root, link).toPath(), target.toPath()) }
        // The scan does not follow them.
        assertEquals(expected.keys + "Documents/real/a.tmp", scan().keys().keys)

        fun delete(
            path: String,
            category: Category,
            target: File,
        ) = phone.storage().delete(Finding(phone.key(path), category, target.length(), target.lastModified()))
        val cache = "Android/data/$OWN_PACKAGE/cache"
        assertEquals(DeleteFailure.Protected, delete("Linked/a.tmp", Category.TempAndLog, kept))
        assertEquals(DeleteFailure.Protected, delete("Download/link.tmp", Category.TempAndLog, kept))
        assertEquals(DeleteFailure.Protected, delete("$cache/folder/b.bin", Category.OwnCache, cached))
        assertEquals(DeleteFailure.Protected, delete("$cache/link.bin", Category.OwnCache, cached))
        assertTrue(kept.exists() && cached.exists())
        links.keys.forEach { assertTrue(it, Files.isSymbolicLink(File(phone.root, it).toPath())) }
    }

    @Test
    fun aLostPickedFolderIsNotCalledGone() {
        val documents = FakeDocuments.install()
        documents.files += mapOf("primary:Work" to null, "primary:Work/a.tmp" to 7L)
        val file = scan(phone.storage().folder(FakeDocuments.tree("primary:Work"))!!).findings.single { it.document != null }
        documents.error = SecurityException("no grant")
        assertEquals(DeleteFailure.AccessOff, phone.storage().delete(file))
        documents.error = IllegalStateException("provider")
        assertEquals(DeleteFailure.Failed, phone.storage().delete(file))
        assertEquals(emptyList<String>(), documents.deleted)
    }

    @Test
    fun aPickedFolderIsSearchedForFilesOnly() {
        val documents = FakeDocuments.install()
        documents.files +=
            mapOf(
                "primary:Work" to null,
                "primary:Work/a.tmp" to 7L,
                "primary:Work/plan.pdf" to 9L,
                "primary:Work/empty" to null,
                "primary:Work/sub" to null,
                "primary:Work/sub/b.log" to 8L,
            )
        phone.accessChecksLeft = 0
        val scope = phone.storage().folder(FakeDocuments.tree("primary:Work"))
        assertNotNull(scope)
        val run = scan(scope!!)
        assertEquals(setOf("Work/a.tmp", "Work/sub/b.log", "Android/data/$OWN_PACKAGE/cache/c.bin"), run.keys().keys)

        val file = run.findings.single { it.key == phone.key("Work/a.tmp") }
        val log = run.findings.single { it.key == phone.key("Work/sub/b.log") }
        assertNull(phone.storage().delete(file))
        assertEquals(DeleteFailure.Gone, phone.storage().delete(file))
        // A folder in its place would be deleted with everything in it.
        documents.files["primary:Work/sub/b.log"] = null
        assertEquals(DeleteFailure.Changed, phone.storage().delete(log))
        assertEquals(listOf("primary:Work/a.tmp"), documents.deleted)
    }

    @Test
    fun aFolderTheRulesCannotJudgeOrProtectIsRefused() {
        listOf("primary:", "primary:DCIM", "primary:Android/data", "ABCD-1234:Work", "primary:Work/../DCIM", "home:").forEach {
            assertNull(it, phone.storage().folder(FakeDocuments.tree(it)))
        }
        assertNull(phone.storage().folder(FakeDocuments.tree("primary:Work", "com.example.cloud")))
    }
}
