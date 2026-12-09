package com.saleapp.salah

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Maintenance flag, read from Firestore (config/app) over plain HTTPS. Fails open. */
object Remote {
    /** Your Firebase project ID. Leave as is to turn the feature off. */
    const val PROJECT_ID = "YOUR_PROJECT_ID"
    val enabled: Boolean get() = PROJECT_ID != "YOUR_PROJECT_ID" && PROJECT_ID.isNotEmpty()

    data class Cfg(val on: Boolean, val message: String)

    suspend fun fetch(): Cfg? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents/config/app")
            val c = url.openConnection() as HttpURLConnection
            c.connectTimeout = 8000; c.readTimeout = 8000
            val code = c.responseCode
            if (code == 404) return@withContext Cfg(false, "")
            if (code != 200) return@withContext null
            val f = JSONObject(c.inputStream.bufferedReader().readText()).optJSONObject("fields")
            Cfg(
                f?.optJSONObject("maintenance")?.optBoolean("booleanValue", false) ?: false,
                f?.optJSONObject("message")?.optString("stringValue", "") ?: "",
            )
        } catch (e: Exception) { null }
    }
}
