package dk.sefblood.futuretelevision.engine

import java.net.HttpURLConnection
import java.net.URL

/** Small, bounded HTTP helper: timeouts and a byte cap on every call (TV memory is precious). */
object Http {
    fun request(url: String, headers: Map<String, String> = emptyMap(), method: String = "GET", maxBytes: Int = 4_000_000, connectMs: Int = 4000, readMs: Int = 10000): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = connectMs; c.readTimeout = readMs; c.requestMethod = method
        headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
        if (method == "POST") { c.doOutput = true; c.outputStream.use { } }
        try {
            if (c.responseCode !in 200..299) {
                val body = try { c.errorStream?.bufferedReader()?.readText()?.take(200) } catch (e: Exception) { null }
                throw java.io.IOException("HTTP ${c.responseCode} $method ${url.substringBefore('?')} ${body ?: ""}")
            }
            c.inputStream.use { s ->
                val buf = java.io.ByteArrayOutputStream(); val b = ByteArray(16384); var n: Int
                while (s.read(b).also { n = it } > 0) { buf.write(b, 0, n); if (buf.size() > maxBytes) break }
                return buf.toString("UTF-8")
            }
        } finally { c.disconnect() }
    }
}
