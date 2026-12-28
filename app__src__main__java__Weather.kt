package com.stwstudio.plantdoctor

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WeatherInfo(
    val city: String, val temp: Double, val humidity: Int,
    val tmax: Double, val tmin: Double, val rain: Double, val at: Long
)

/** Open-Meteo (free, bina key). Shehar Settings mein likhna hai. */
object Weather {
    private var sp: SharedPreferences? = null
    var info by mutableStateOf<WeatherInfo?>(null)
        private set

    fun init(ctx: Context) {
        val s = ctx.getSharedPreferences("weather", Context.MODE_PRIVATE)
        sp = s
        val j = s.getString("last", null) ?: return
        try {
            val o = JSONObject(j)
            info = WeatherInfo(
                o.getString("city"), o.getDouble("temp"), o.getInt("hum"), o.getDouble("tmax"),
                o.getDouble("tmin"), o.getDouble("rain"), o.getLong("at")
            )
        } catch (e: Exception) {
            // purana cache kharab, koi baat nahi
        }
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 12000
        val code = c.responseCode
        if (code !in 200..299) throw IOException("HTTP " + code)
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    suspend fun refresh(force: Boolean = false) = withContext(Dispatchers.IO) {
        val city = Services.settings.city.trim()
        if (city.isEmpty()) {
            info = null
            return@withContext
        }
        val cur = info
        if (!force && cur != null && cur.city.equals(city, true) && System.currentTimeMillis() - cur.at < 3_600_000L) return@withContext
        try {
            val s = sp
            val ck = city.lowercase()
            var lat: Double? = s?.getString("lat_" + ck, null)?.toDoubleOrNull()
            var lon: Double? = s?.getString("lon_" + ck, null)?.toDoubleOrNull()
            if (lat == null || lon == null) {
                val g = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name=" + URLEncoder.encode(city, "UTF-8") + "&count=1&language=en&format=json"))
                val r = g.optJSONArray("results")?.optJSONObject(0) ?: throw IOException("Shehar nahi mila")
                lat = r.getDouble("latitude")
                lon = r.getDouble("longitude")
                s?.edit()?.putString("lat_" + ck, lat.toString())?.putString("lon_" + ck, lon.toString())?.apply()
            }
            val f = JSONObject(
                get(
                    "https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon +
                        "&current=temperature_2m,relative_humidity_2m,precipitation" +
                        "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum&timezone=auto&forecast_days=2"
                )
            )
            val c = f.getJSONObject("current")
            val d = f.getJSONObject("daily")
            val w = WeatherInfo(
                city, c.getDouble("temperature_2m"), c.optInt("relative_humidity_2m", 50),
                d.getJSONArray("temperature_2m_max").getDouble(0), d.getJSONArray("temperature_2m_min").getDouble(0),
                d.getJSONArray("precipitation_sum").optDouble(0, 0.0), System.currentTimeMillis()
            )
            info = w
            s?.edit()?.putString(
                "last",
                JSONObject().put("city", w.city).put("temp", w.temp).put("hum", w.humidity).put("tmax", w.tmax)
                    .put("tmin", w.tmin).put("rain", w.rain).put("at", w.at).toString()
            )?.apply()
        } catch (e: Exception) {
            AppLog.add("W", "Mausam: " + (e.message ?: e.toString()))
        }
    }

    fun advice(w: WeatherInfo): String = when {
        w.rain >= 5 -> "Aaj baarish hai: bahar ke paudhon ko paani mat do. Gamlon ka nikaas dekh lo."
        w.tmax >= 40 -> "Bahut garmi: dopahar mein shade net ya chhaon, paani subah-shaam, mitti par mulch."
        w.tmax >= 35 -> "Garmi: paani subah ya shaam do, nazuk paudhe tez dhoop se hatao."
        w.tmin <= 8 -> "Bahut thand: nazuk paudhe andar lao ya dhak do, paani kam, khaad band."
        w.tmin <= 14 -> "Sardi: paani kam do, khaad band, raat ko nazuk paudhe dhak do."
        w.humidity < 30 -> "Hawa bahut sookhi: patte brown ho sakte hain, nami badhao."
        else -> "Mausam paudhon ke liye theek hai."
    }

    fun contextLine(): String {
        val w = info ?: return ""
        return "Mausam (" + w.city + "): abhi " + w.temp.toInt() + " C, aaj max " + w.tmax.toInt() + " min " + w.tmin.toInt() +
            ", baarish " + w.rain.toInt() + " mm, nami " + w.humidity + "%."
    }
}
