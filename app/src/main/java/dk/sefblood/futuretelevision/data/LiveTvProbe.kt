package dk.sefblood.futuretelevision.data

import android.content.Context
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.media.tv.TvInputManager
import android.util.Log

/** What this device really allows for live TV. Nothing here is assumed; it is measured. */
data class LiveProbe(
    val inputs: List<String>,
    val epgPermission: Boolean,
    val channelCount: Int?,
    val error: String?,
) {
    val summary: String
        get() = when {
            channelCount != null && channelCount > 0 -> "$channelCount channels readable via TvProvider"
            channelCount == 0 -> "TvProvider reachable · 0 channels visible to this app"
            !epgPermission -> "TvProvider locked · EPG permission not granted"
            else -> "TvProvider unavailable · ${error ?: "unknown"}"
        }
}

object LiveTvProbe {
    const val EPG_PERMISSION = "com.android.providers.tv.permission.READ_EPG_DATA"

    fun run(ctx: Context): LiveProbe {
        val inputs = try {
            (ctx.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager)
                ?.tvInputList?.map { it.loadLabel(ctx).toString() } ?: emptyList()
        } catch (t: Throwable) {
            emptyList()
        }
        val perm = ctx.checkSelfPermission(EPG_PERMISSION) == PackageManager.PERMISSION_GRANTED
        var count: Int? = null
        var err: String? = null
        try {
            val c = ctx.contentResolver.query(TvContract.Channels.CONTENT_URI, arrayOf(TvContract.Channels._ID), null, null, null)
            if (c == null) err = "provider returned null" else c.use { count = it.count }
        } catch (se: SecurityException) {
            err = "SecurityException"
        } catch (t: Throwable) {
            err = t.javaClass.simpleName
        }
        val p = LiveProbe(inputs, perm, count, err)
        Log.i("FT_LIVE", "inputs=${inputs.size} $inputs perm=$perm channels=$count err=$err")
        return p
    }
}
