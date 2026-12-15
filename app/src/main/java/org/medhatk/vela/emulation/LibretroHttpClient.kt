package org.medhatk.vela.emulation

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val CONNECT_TIMEOUT_MS = 6_000
private const val READ_TIMEOUT_MS = 12_000
private const val STREAM_BUFFER_BYTES = 16 * 1024
private const val HTTP_USER_AGENT = "VelaLauncher/1.0 (+https://github.com/medhatk/vela)"

internal sealed interface HttpFetchResult {
    data class Success(val bytes: ByteArray) : HttpFetchResult
    data object NotFound : HttpFetchResult
    data object NetworkError : HttpFetchResult
}

internal sealed interface HttpFileResult {
    data object Success : HttpFileResult
    data object NotFound : HttpFileResult
    data object NetworkError : HttpFileResult
}

/**
 * Minimal HTTPS client shared by cover art and Libretro metadata fetchers.
 * Distinguishes confirmed HTTP 404/410 from offline / transient network errors so offline attempts
 * are retried automatically the instant connectivity is restored.
 */
internal object LibretroHttpClient {

    fun fetchBytes(urlString: String, maxBytes: Int): HttpFetchResult = runCatching {
        val conn = openConnection(urlString)
        try {
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val bytes = conn.inputStream.use { readBounded(it, maxBytes) }
                    if (bytes != null) HttpFetchResult.Success(bytes) else HttpFetchResult.NetworkError
                }

                HttpURLConnection.HTTP_NOT_FOUND,
                HttpURLConnection.HTTP_GONE,
                -> HttpFetchResult.NotFound

                else -> HttpFetchResult.NetworkError
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(HttpFetchResult.NetworkError)

    fun fetchToFile(urlString: String, target: File, maxBytes: Int): HttpFileResult = runCatching {
        val conn = openConnection(urlString)
        try {
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> streamToFileAtomically(conn.inputStream, target, maxBytes)
                HttpURLConnection.HTTP_NOT_FOUND,
                HttpURLConnection.HTTP_GONE,
                -> HttpFileResult.NotFound

                else -> HttpFileResult.NetworkError
            }
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(HttpFileResult.NetworkError)

    private fun openConnection(urlString: String): HttpURLConnection =
        (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", HTTP_USER_AGENT)
        }

    private fun streamToFileAtomically(input: InputStream, target: File, maxBytes: Int): HttpFileResult {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        var overflow = false
        input.use { src ->
            FileOutputStream(tmp).use { out ->
                val buf = ByteArray(STREAM_BUFFER_BYTES)
                var total = 0
                while (!overflow) {
                    val n = src.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > maxBytes) overflow = true else out.write(buf, 0, n)
                }
            }
        }
        return if (overflow) {
            tmp.delete()
            HttpFileResult.NetworkError
        } else {
            replaceFile(tmp, target)
            HttpFileResult.Success
        }
    }

    private fun replaceFile(tmp: File, target: File) {
        if (!tmp.renameTo(target)) {
            target.writeBytes(tmp.readBytes())
            tmp.delete()
        }
    }

    private fun readBounded(input: InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        var overflow = false
        while (!overflow) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) overflow = true else out.write(buf, 0, n)
        }
        return if (overflow) null else out.toByteArray()
    }
}
