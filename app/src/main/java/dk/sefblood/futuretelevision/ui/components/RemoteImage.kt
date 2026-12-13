package dk.sefblood.futuretelevision.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Posters from the user's own server. RGB_565 + a 12 MB LRU keeps memory low on the TV. */
object Posters {
    private val cache = object : LruCache<String, ImageBitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 2
    }
    fun cached(url: String): ImageBitmap? = cache.get(url)
    suspend fun load(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache.get(url) ?: try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 4000; c.readTimeout = 8000
            val bmp = c.inputStream.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }) }
            c.disconnect()
            bmp?.asImageBitmap()?.also { cache.put(url, it) }
        } catch (e: Exception) { null }
    }
}

/** Shows a remote poster; until (or unless) it arrives, the procedural frame stands in. */
@Composable
fun RemoteImage(url: String?, hue: Float, seed: Int, modifier: Modifier = Modifier) {
    var img by remember(url) { mutableStateOf(url?.let { Posters.cached(it) }) }
    if (url != null && img == null) LaunchedEffect(url) { img = Posters.load(url) }
    val i = img
    if (i != null) Image(i, null, modifier, contentScale = ContentScale.Crop) else HueArt(hue, seed, modifier)
}
