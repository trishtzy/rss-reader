package dev.trishtzy.rssreader.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

class HttpResult(
    /** The address after redirects. */
    val url: String,
    val status: Int,
    val body: ByteArray,
    val charset: String? = null,
    val etag: String? = null,
    val lastModified: String? = null,
)

fun interface Http {
    /**
     * Blocking. Throws [IOException] when there is no usable answer.
     * An `http://` address is fetched without encryption, so only pass one the person agreed to.
     */
    fun get(url: String, etag: String?, lastModified: String?): HttpResult
}

class UrlConnectionHttp : Http {
    override fun get(url: String, etag: String?, lastModified: String?): HttpResult {
        var address = url
        repeat(MAX_REDIRECTS) {
            val connection = URL(address).openConnection() as? HttpURLConnection
                ?: throw IOException("Only web addresses are supported")
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = TIMEOUT
                connection.readTimeout = TIMEOUT
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; RSSReader/1.0)")
                connection.setRequestProperty(
                    "Accept",
                    "application/rss+xml, application/atom+xml, application/xml;q=0.9, text/html;q=0.8, */*;q=0.5",
                )
                etag?.let { connection.setRequestProperty("If-None-Match", it) }
                lastModified?.let { connection.setRequestProperty("If-Modified-Since", it) }
                val status = connection.responseCode
                val location = connection.getHeaderField("Location")
                if (status in setOf(301, 302, 303, 307, 308) && location != null) {
                    address = redirectTarget(url, address, location)
                    return@repeat
                }
                return HttpResult(
                    url = address,
                    status = status,
                    body = if (status == 200) connection.inputStream.use(::readLimited) else ByteArray(0),
                    charset = charsetOf(connection.contentType),
                    etag = connection.getHeaderField("ETag"),
                    lastModified = connection.getHeaderField("Last-Modified"),
                )
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Too many redirects")
    }

    private fun readLimited(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return output.toByteArray()
            output.write(buffer, 0, count)
            if (output.size() > MAX_BYTES) throw IOException("The response is too large")
        }
    }

    private fun charsetOf(contentType: String?): String? = contentType
        ?.split(';')?.map { it.trim() }
        ?.firstOrNull { it.startsWith("charset=", ignoreCase = true) }
        ?.substringAfter('=')?.trim('"', '\'', ' ')
        ?.takeIf { runCatching { java.nio.charset.Charset.isSupported(it) }.getOrDefault(false) }

    private companion object {
        const val MAX_REDIRECTS = 6
        const val TIMEOUT = 15_000
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}

/**
 * The app talks HTTPS unless the person agreed to an unencrypted connection for one feed.
 * Loopback never leaves the device, so it is exempt for the test fixture.
 */
fun secure(url: String): String {
    if (!url.startsWith("http://", ignoreCase = true)) return url
    val host = runCatching { URI(url).host }.getOrNull()
    return if (host == "127.0.0.1") url else "https://" + url.substring("http://".length)
}

/** Where a redirect leads. One from a secure request stays secure; a request that never was may lead anywhere. */
internal fun redirectTarget(requested: String, from: String, location: String): String =
    resolve(from, location).let { if (isInsecure(requested)) it else secure(it) }

/** Whether fetching [url] would send it over the network without encryption. */
fun isInsecure(url: String): Boolean = secure(url) != url

/** The same address without encryption. Storing a feed under it records that the person agreed. */
fun insecure(url: String): String =
    if (url.startsWith("https://", ignoreCase = true)) "http://" + url.substring("https://".length) else url

/**
 * Whether a failure means the site may only answer without encryption: it has no working certificate,
 * or nothing listens for secure connections. Being offline or slow says nothing about the site.
 */
fun refusesSecureConnection(e: Throwable): Boolean = e is javax.net.ssl.SSLException ||
    (e is java.net.ConnectException && e.message.orEmpty().contains("refused", ignoreCase = true))

/** Turns what someone types, such as "example.com", into an address. Null when it can't be one yet. */
fun normalizeInput(input: String): String? {
    val text = input.trim().removePrefix("feed:").removePrefix("//")
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val url = if (text.contains("://")) text else "https://$text"
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
    val host = uri.host ?: return null
    if (!host.contains('.') || host.endsWith('.')) return null
    return secure(url)
}
