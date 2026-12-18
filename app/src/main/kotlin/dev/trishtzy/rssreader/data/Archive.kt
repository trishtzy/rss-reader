package dev.trishtzy.rssreader.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** An archive.org account's S3-style keys, from archive.org/account/s3.php. Save Page Now needs them. */
data class ArchiveKeys(val access: String, val secret: String)

sealed interface Capture {
    data object Pending : Capture
    /** [url] is the public address of the snapshot. */
    data class Done(val url: String) : Capture
    data class Failed(val reason: String) : Capture
}

/** The Internet Archive's Wayback Machine. Every call blocks and sends the page address to archive.org. */
interface Archive {
    /** Asks for a new public snapshot of [url]. Returns the id to pass to [status]. */
    fun start(url: String, keys: ArchiveKeys): String
    fun status(job: String, keys: ArchiveKeys): Capture
    /** The newest snapshot that already exists, or null. */
    fun closest(url: String): String?
}

class WaybackMachine : Archive {
    override fun start(url: String, keys: ArchiveKeys): String {
        val answer = request("https://web.archive.org/save", keys, "url=" + URLEncoder.encode(url, "UTF-8"))
        return jsonString(answer, "job_id") ?: throw IOException(jsonString(answer, "message") ?: "archive.org gave no job")
    }

    override fun status(job: String, keys: ArchiveKeys): Capture =
        captureStatus(request("https://web.archive.org/save/status/$job", keys, null))

    override fun closest(url: String): String? =
        closestSnapshot(request("https://archive.org/wayback/available?url=" + URLEncoder.encode(url, "UTF-8"), null, null))

    private fun request(address: String, keys: ArchiveKeys?, form: String?): String {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT
            connection.readTimeout = TIMEOUT
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; RSSReader/1.0)")
            keys?.let { connection.setRequestProperty("Authorization", "LOW ${it.access}:${it.secret}") }
            if (form != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(form.toByteArray()) }
            }
            val status = connection.responseCode
            val body = (if (status < 400) connection.inputStream else connection.errorStream)
                ?.use { it.readNBytesCompat(MAX_BYTES).toString(Charsets.UTF_8) }.orEmpty()
            if (status >= 400) throw IOException(jsonString(body, "message") ?: "archive.org answered $status")
            return body
        } finally {
            connection.disconnect()
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (output.size() < limit) output.write(buffer, 0, read(buffer).takeIf { it >= 0 } ?: break)
        return output.toByteArray()
    }

    private companion object {
        const val TIMEOUT = 30_000
        const val MAX_BYTES = 256 * 1024
    }
}

/** Reads Save Page Now's answer about a capture job. */
internal fun captureStatus(json: String): Capture = when (jsonString(json, "status")) {
    "pending" -> Capture.Pending
    "success" -> {
        val timestamp = jsonString(json, "timestamp")
        val original = jsonString(json, "original_url")
        if (timestamp == null || original == null) Capture.Failed("archive.org gave no snapshot address")
        else Capture.Done("https://web.archive.org/web/$timestamp/$original")
    }
    else -> Capture.Failed(jsonString(json, "message") ?: "archive.org couldn't capture the page")
}

/** Reads the availability answer. The address is upgraded, because archive.org still writes it with http. */
internal fun closestSnapshot(json: String): String? {
    val closest = json.substringAfter("\"closest\"", "")
    if (closest.isEmpty() || !Regex("\"available\"\\s*:\\s*true").containsMatchIn(closest)) return null
    return jsonString(closest, "url")?.let(::secure)
}

/**
 * The first string value under [key]. Enough for archive.org's flat answers, and it keeps the app free of a JSON library
 * that would not run in plain JVM tests.
 */
internal fun jsonString(json: String, key: String): String? {
    val match = Regex("\"" + Regex.escape(key) + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(json) ?: return null
    return match.groupValues[1].replace(Regex("\\\\u([0-9a-fA-F]{4})")) { it.groupValues[1].toInt(16).toChar().toString() }
        .replace("\\/", "/").replace("\\\"", "\"").replace("\\n", "\n").replace("\\\\", "\\")
}
