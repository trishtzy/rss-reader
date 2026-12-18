package dev.trishtzy.rssreader.data

import java.io.File
import java.security.MessageDigest

/** The pictures of saved articles, kept as files so they can be shown without the site they came from. */
class SavedImages(private val root: File) {
    private fun folder(articleId: Long) = File(root, "$articleId")

    private fun file(articleId: Long, url: String): File {
        val hash = MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(folder(articleId), hash)
    }

    fun write(articleId: Long, url: String, bytes: ByteArray) {
        val file = file(articleId, url)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    /** The stored copy of a picture, or null when there is none. */
    fun find(articleId: Long, url: String): File? = file(articleId, url).takeIf { it.isFile }

    fun delete(articleId: Long) {
        folder(articleId).deleteRecursively()
    }
}
