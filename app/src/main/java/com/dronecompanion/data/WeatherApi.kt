package com.dronecompanion.data

import com.dronecompanion.model.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Open-Meteo (tiempo, sin API key) y NOAA SWPC (índice Kp). */
object WeatherApi {

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.requestMethod = "GET"
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** "2026-12-20T16:15" -> minutos desde medianoche. */
    private fun minutesOf(iso: String): Int =
        iso.substring(11, 13).toInt() * 60 + iso.substring(14, 16).toInt()

    suspend fun fetch(lat: Double, lon: Double): Weather? = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,wind_speed_10m,wind_gusts_10m,precipitation" +
                "&hourly=precipitation_probability,visibility" +
                "&daily=sunrise,sunset" +
                "&timezone=auto&forecast_days=1"
            val root = JSONObject(httpGet(url))
            val cur = root.getJSONObject("current")
            val curTime = cur.getString("time")

            val hourly = root.getJSONObject("hourly")
            val hourTimes = hourly.getJSONArray("time")
            val hourPrefix = curTime.substring(0, 13)
            var idx = 0
            for (i in 0 until hourTimes.length()) {
                if (hourTimes.getString(i).startsWith(hourPrefix)) { idx = i; break }
            }
            val prob = hourly.optJSONArray("precipitation_probability")
                ?.takeIf { !it.isNull(idx) }?.getInt(idx)
            val visM = hourly.optJSONArray("visibility")
                ?.takeIf { !it.isNull(idx) }?.getDouble(idx)

            val daily = root.getJSONObject("daily")
            Weather(
                tempC = cur.getDouble("temperature_2m"),
                feelsC = cur.getDouble("apparent_temperature"),
                windKmh = cur.getDouble("wind_speed_10m"),
                gustKmh = cur.getDouble("wind_gusts_10m"),
                precipMm = cur.optDouble("precipitation", 0.0),
                rainProbPct = prob,
                visibilityKm = visM?.let { it / 1000.0 },
                sunriseMin = minutesOf(daily.getJSONArray("sunrise").getString(0)),
                sunsetMin = minutesOf(daily.getJSONArray("sunset").getString(0)),
                nowMin = minutesOf(curTime)
            )
        } catch (e: Exception) {
            null
        }
    }

    /** Último valor del índice Kp planetario, o null si falla. */
    suspend fun fetchKp(): Double? = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray(httpGet("https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json"))
            if (arr.length() == 0) return@withContext null
            when (val last = arr.get(arr.length() - 1)) {
                is JSONObject -> when {
                    last.has("Kp") -> last.getDouble("Kp")
                    last.has("kp_index") -> last.getDouble("kp_index")
                    else -> null
                }
                is JSONArray -> last.getString(1).toDoubleOrNull()
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}
