package com.example.proje

import com.example.proje.data.HomeworkStore
import com.example.proje.model.Homework
import com.example.proje.platform.AppPaths
import com.example.proje.platform.OtsFile
import com.example.proje.platform.loadImageBitmap
import com.example.proje.util.base64Decode
import com.example.proje.util.today
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhotoImportTest {
    private fun newHomework(id: String) = Homework(
        id = id,
        title = "Fotoğraflı ödev",
        subject = "Matematik",
        dueDate = today(),
    )

    @Test
    fun invalidPhotoFailsLoudlyAndDoesNotAddHomework() {
        val dir = Files.createTempDirectory("ots-photo-bad").toFile()
        AppPaths.setRoot(dir.absolutePath)
        val store = HomeworkStore.instance
        store.load()
        val bad = OtsFile("${dir.absolutePath}/bozuk.jpg")
        bad.writeText("bu bir fotoğraf değil")
        val id = "photo-bad-${System.nanoTime()}"

        val saved = store.addHomework(newHomework(id), photoSourcePath = bad.absolutePath)

        assertFalse(saved)
        assertNotNull(store.lastPhotoError)
        assertNull(store.findById(id))
    }

    @Test
    fun validPhotoIsCompressedStoredAndLoadable() {
        val dir = Files.createTempDirectory("ots-photo-good").toFile()
        AppPaths.setRoot(dir.absolutePath)
        val store = HomeworkStore.instance
        store.load()
        // 1x1 saydam PNG.
        val png = base64Decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9Y9ZQmcAAAAASUVORK5CYII=",
        )
        val source = OtsFile("${dir.absolutePath}/kaynak.png")
        source.writeBytes(png)
        val id = "photo-good-${System.nanoTime()}"
        val hw = newHomework(id)

        val saved = store.addHomework(hw, photoSourcePath = source.absolutePath)

        assertTrue(saved)
        val name = hw.photoName
        assertNotNull(name)
        assertTrue(name.endsWith(".jpg"))
        val photo = store.photoFile(name)
        assertNotNull(photo)
        assertTrue(photo.length() > 0L)
        assertNotNull(loadImageBitmap(photo))
        store.deleteHomework(id)
        assertNull(store.findById(id))
    }
}
