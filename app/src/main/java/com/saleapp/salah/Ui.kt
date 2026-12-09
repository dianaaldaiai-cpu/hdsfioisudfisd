package com.saleapp.salah

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Everything the interface reads. Local settings fill it; the LAN server overrides it while reachable. */
object Th {
    var accent by mutableStateOf(Color(0xFFE8BB5C))
    var bgTop by mutableStateOf(Color(0xFF14224A))
    var bgBottom by mutableStateOf(Color(0xFF0A1224))
    var cardAlpha by mutableFloatStateOf(1f)
    var barAlpha by mutableFloatStateOf(0.82f)
    var fontScale by mutableFloatStateOf(1f)
    var title by mutableStateOf("صلّ يا حلو")
    var banner by mutableStateOf("")
    var showVerse by mutableStateOf(true)
    var showAzkar by mutableStateOf(true)
    var maintenance by mutableStateOf(false)
    var maintMsg by mutableStateOf("")
    var pingId by mutableIntStateOf(0)
    var pingMsg by mutableStateOf("")
    var online by mutableStateOf(false)
    var server by mutableStateOf("")
}

object UiStore {
    private lateinit var sp: SharedPreferences

    val swatches = listOf(
        Color(0xFFE8BB5C), Color(0xFF7FD8CC), Color(0xFFFF8A7A), Color(0xFF8AB4FF), Color(0xFFC59BFF), Color(0xFFA6E36B),
    )

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE)
        Th.server = sp.getString("server", "") ?: ""
        applyLocal()
    }

    fun applyLocal() {
        Th.accent = Color(sp.getInt("accent", Color(0xFFE8BB5C).toArgb()))
        Th.bgTop = Color(0xFF14224A); Th.bgBottom = Color(0xFF0A1224)
        Th.cardAlpha = sp.getFloat("card", 1f)
        Th.barAlpha = sp.getFloat("bar", 0.82f)
        Th.fontScale = sp.getFloat("font", 1f)
        Th.title = "صلّ يا حلو"; Th.banner = ""
        Th.showVerse = true; Th.showAzkar = true
        Th.maintenance = false; Th.maintMsg = ""
    }

    fun setAccent(c: Color) { sp.edit().putInt("accent", c.toArgb()).apply(); if (!Th.online) Th.accent = c }
    fun setBar(v: Float) { sp.edit().putFloat("bar", v).apply(); if (!Th.online) Th.barAlpha = v }
    fun setCard(v: Float) { sp.edit().putFloat("card", v).apply(); if (!Th.online) Th.cardAlpha = v }
    fun setFont(v: Float) { sp.edit().putFloat("font", v).apply(); if (!Th.online) Th.fontScale = v }
    fun setServer(s: String) { sp.edit().putString("server", s).apply(); Th.server = s }
    fun reset() {
        sp.edit().remove("accent").remove("bar").remove("card").remove("font").apply()
        if (!Th.online) applyLocal()
    }

    private fun hex(s: String?, def: Color): Color = try { Color(android.graphics.Color.parseColor(s)) } catch (e: Exception) { def }

    /** Returns a message when the admin pressed "send alert now" since we last looked. */
    fun takePing(): String? {
        val last = sp.getInt("lastPing", -1)
        val id = Th.pingId
        sp.edit().putInt("lastPing", id).apply()
        return if (last in 0 until id) Th.pingMsg.ifEmpty { "تنبيه من صاحب التطبيق" } else null
    }

    /** One poll of http://<server>/config.json. Fails quietly and falls back to local settings. */
    suspend fun poll() {
        val addr = Th.server.trim()
        if (addr.isEmpty()) { if (Th.online) { Th.online = false; applyLocal() }; return }
        val j: JSONObject? = withContext(Dispatchers.IO) {
            try {
                val dev = URLEncoder.encode("Android " + Build.MODEL, "UTF-8")
                val c = URL("http://$addr/config.json?dev=$dev").openConnection() as HttpURLConnection
                c.connectTimeout = 3000; c.readTimeout = 3000
                if (c.responseCode != 200) null else JSONObject(c.inputStream.bufferedReader().readText())
            } catch (e: Exception) { null }
        }
        if (j == null) { if (Th.online) { Th.online = false; applyLocal() }; return }
        Th.online = true
        applyLocal()
        Th.accent = hex(j.optString("accent"), Th.accent)
        Th.bgTop = hex(j.optString("bgTop"), Th.bgTop)
        Th.bgBottom = hex(j.optString("bgBottom"), Th.bgBottom)
        Th.cardAlpha = j.optDouble("cardAlpha", Th.cardAlpha.toDouble()).toFloat().coerceIn(0.2f, 1f)
        Th.barAlpha = j.optDouble("barAlpha", Th.barAlpha.toDouble()).toFloat().coerceIn(0.2f, 1f)
        Th.fontScale = j.optDouble("fontScale", Th.fontScale.toDouble()).toFloat().coerceIn(0.8f, 1.4f)
        Th.title = j.optString("appTitle", Th.title).ifEmpty { Th.title }
        Th.banner = j.optString("banner", "")
        Th.showVerse = j.optBoolean("showVerse", true)
        Th.showAzkar = j.optBoolean("showAzkar", true)
        Th.maintenance = j.optBoolean("maintenance", false)
        Th.maintMsg = j.optString("maintenanceMessage", "")
        Th.pingMsg = j.optString("pingMessage", "")
        Th.pingId = j.optInt("pingId", 0)
    }
}
