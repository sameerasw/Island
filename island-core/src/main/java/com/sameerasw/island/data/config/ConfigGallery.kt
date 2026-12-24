package com.sameerasw.island.data.config

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

// The community configs on the website, shared with Essentials
object ConfigGallery {
    private const val BASE_URL = "https://sameerasw.com/essentials/configs"
    const val BROWSE_URL = "$BASE_URL?feature=Island"

    private const val MAX_ID_LENGTH = 64
    private const val MAX_BYTES = 256 * 1024
    private const val TIMEOUT_MS = 15_000
    private val idPattern = Regex("[a-z0-9]+(?:-[a-z0-9]+)*")

    fun isValidId(id: String): Boolean = id.length <= MAX_ID_LENGTH && idPattern.matches(id)

    suspend fun fetch(id: String): String? = withContext(Dispatchers.IO) {
        try {
            val connection = URL("$BASE_URL/data/$id.json").openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                if (connection.responseCode == HttpURLConnection.HTTP_OK) readLimited(connection.inputStream) else null
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            null
        }
    }

    private fun readLimited(stream: InputStream): String? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        stream.use { input ->
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
                if (out.size() > MAX_BYTES) return null
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
