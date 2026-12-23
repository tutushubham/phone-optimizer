package io.github.tutushubham.phoneoptimizer.advanced.largefiles

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

private const val OWN = "io.example.own"

/** F11.1 and the delete rules, over real files and a stand-in documents provider. */
@RunWith(RobolectricTestRunner::class)
class LargeFilesStoreTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private lateinit var root: File
    private var allowed = true
    private val documents = FakeDocuments.install()

    private val store by lazy {
        LargeFilesStore(
            OWN,
            root.invariantSeparatorsPath,
            { allowed },
            ApplicationProvider.getApplicationContext<Context>().contentResolver,
            Dispatchers.IO,
        )
    }

    // Paths without a drive letter, so they work on Windows.
    @Before
    fun root() {
        root =
            File(
                "/" +
                    temporary.root.absoluteFile.invariantSeparatorsPath
                        .substringAfter('/'),
            )
    }

    private fun file(
        path: String,
        size: Int,
    ) = File(root, path).apply {
        parentFile!!.mkdirs()
        writeBytes(ByteArray(size))
    }

    private fun downloads(min: Long = 100) = runBlocking { store.downloads(min) }

    @Test
    fun downloadsListsEveryLargeFileLargestFirstWithItsFolder() {
        file("Download/a.zip", 100)
        file("DCIM/Camera/v.mp4", 300)
        file("top.iso", 200)
        file("DCIM/.trashed-1800000000-v.mp4", 400)
        file("DCIM/.pending-1800000000-w.mp4", 400)
        file("Download/small.zip", 99)
        file("Android/data/other.app/files/secret.bin", 500)
        file("Android/media/other.app/clip.mp4", 500)

        val files = downloads().files

        assertEquals(listOf("v.mp4", "top.iso", "a.zip"), files.map { it.name })
        assertEquals(listOf("DCIM/Camera/", "/", "Download/"), files.map { it.folder })
        assertEquals(listOf(300L, 200L, 100L), files.map { it.bytes })
    }

    @Test
    fun withoutTheAccessNothingIsListed() {
        file("Download/a.zip", 100)
        allowed = false

        assertThrows(AccessLost::class.java) { downloads() }
    }

    @Test
    fun appDataAndRootsAreNeverOffered() {
        val shared = root.invariantSeparatorsPath

        assertTrue(store.mayDelete("$shared/Download/a.zip"))
        assertTrue(store.mayDelete("$shared/DCIM/a.jpg"))
        assertTrue(store.mayDelete("/storage/1A2B-3C4D/Movies/a.mp4"))
        assertFalse(store.mayDelete("$shared/Android/data/other.app/a"))
        assertFalse(store.mayDelete("$shared/Android/media/other.app/a"))
        assertFalse(store.mayDelete(shared))
        assertFalse(store.mayDelete("/data/data/other.app/a"))
        assertFalse(store.mayDelete("$shared/Download/../../elsewhere"))
    }

    @Test
    fun aListedFileIsDeletedAndNothingElse() {
        val gone = file("Download/a.zip", 100)
        val kept = file("Download/b.zip", 100)
        val listed = downloads().files.single { it.name == "a.zip" }

        assertTrue(store.delete(listed))

        assertFalse(gone.exists())
        assertTrue(kept.exists())
        assertFalse(store.exists(listed))
    }

    @Test
    fun aFileThatChangedOrWhoseAccessWasTurnedOffStays() {
        val changed = file("Download/a.zip", 100)
        val listed = downloads().files.single()
        changed.appendBytes(ByteArray(1))

        assertFalse(store.delete(listed))
        val now = downloads().files.single()
        allowed = false
        assertFalse(store.delete(now))

        assertTrue(changed.exists())
    }

    @Test
    fun aPickedFolderListsItsLargeFilesAndDeletesOne() {
        documents.files["primary:Films"] = null
        documents.files["primary:Films/old"] = null
        documents.files["primary:Films/old/a.mkv"] = 500
        documents.files["primary:Films/b.mkv"] = 900
        documents.files["primary:Films/note.txt"] = 1
        val folder = store.folder(FakeDocuments.tree("primary:Films"))!!

        val files = runBlocking { store.inFolder(folder, 100) }.files

        assertEquals("${root.invariantSeparatorsPath}/Films", folder.path)
        assertEquals(listOf("b.mkv", "a.mkv"), files.map { it.name })
        assertEquals("${root.invariantSeparatorsPath}/Films/old/", files[1].folder)
        assertTrue(store.delete(files[0]))
        assertEquals(listOf("primary:Films/b.mkv"), documents.deleted)
    }

    @Test
    fun aCardFolderIsListedButACloudFolderIsNot() {
        assertEquals("/storage/1A2B-3C4D/Films", store.folder(FakeDocuments.tree("1A2B-3C4D:Films"))?.path)
        assertNull(store.folder(FakeDocuments.tree("primary:Films", authority = "com.example.cloud")))
        assertNull(store.folder(FakeDocuments.tree("home:Films")))
    }
}
