package com.dronecompanion.data

import android.content.Context
import com.dronecompanion.model.AppData
import com.dronecompanion.model.BatteryType
import com.dronecompanion.model.Drone
import com.dronecompanion.model.DroneType
import com.dronecompanion.model.Place
import com.dronecompanion.model.ThemeColors
import com.dronecompanion.model.WidgetConfig
import com.dronecompanion.model.WidgetId
import org.json.JSONArray
import org.json.JSONObject

/** Guarda todo el estado de la app como un JSON en SharedPreferences. */
class Store(context: Context) {

    private val prefs = context.getSharedPreferences("dronecompanion", Context.MODE_PRIVATE)

    fun load(): AppData {
        val raw = prefs.getString(KEY, null) ?: return AppData.default()
        return try {
            parse(JSONObject(raw))
        } catch (e: Exception) {
            AppData.default()
        }
    }

    fun save(d: AppData) {
        prefs.edit().putString(KEY, toJson(d).toString()).apply()
    }

    fun favorites(): Set<Long> =
        (prefs.getString(FAV, "") ?: "").split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()

    fun saveFavorites(ids: Set<Long>) {
        prefs.edit().putString(FAV, ids.joinToString(",")).apply()
    }

    fun language(): String = prefs.getString(LANG, "") ?: ""

    fun saveLanguage(tag: String) {
        prefs.edit().putString(LANG, tag).apply()
    }

    private fun toJson(d: AppData): JSONObject = JSONObject().apply {
        put("nextId", d.nextId)
        put("activeDroneId", d.activeDroneId)
        put("drones", JSONArray().also { arr ->
            d.drones.forEach {
                arr.put(
                    JSONObject().put("id", it.id).put("name", it.name).put("type", it.type.name)
                        .put("battery", it.battery.name).put("photo", it.photoPath ?: "")
                )
            }
        })
        put("places", JSONArray().also { arr -> d.savedPlaces.forEach { arr.put(placeJson(it)) } })
        put("current", placeJson(d.currentPlace))
        put("widgets", JSONArray().also { arr ->
            d.widgets.forEach {
                arr.put(JSONObject().put("id", it.id.name).put("visible", it.visible).put("large", it.large))
            }
        })
        put("theme", JSONObject()
            .put("bg", d.theme.bg).put("ok", d.theme.ok).put("caution", d.theme.caution)
            .put("no", d.theme.no).put("accent", d.theme.accent))
    }

    /** "FPV5" era el nombre antiguo del dron de 5″. */
    private fun typeFrom(name: String): DroneType =
        if (name == "FPV5") DroneType.INCH_5
        else runCatching { DroneType.valueOf(name) }.getOrDefault(DroneType.INCH_5)

    private fun placeJson(p: Place) = JSONObject()
        .put("id", p.id).put("name", p.name).put("lat", p.lat).put("lon", p.lon).put("gps", p.isCurrentLocation)

    private fun placeFrom(o: JSONObject) = Place(
        id = o.getLong("id"), name = o.getString("name"),
        lat = o.getDouble("lat"), lon = o.getDouble("lon"), isCurrentLocation = o.optBoolean("gps", false)
    )

    private fun parse(o: JSONObject): AppData {
        val def = AppData.default()

        val drones = o.getJSONArray("drones").let { arr ->
            (0 until arr.length()).map { i ->
                val d = arr.getJSONObject(i)
                val type = typeFrom(d.getString("type"))
                Drone(
                    id = d.getLong("id"),
                    name = d.getString("name"),
                    type = type,
                    battery = runCatching { BatteryType.valueOf(d.optString("battery", "")) }.getOrDefault(type.defaultBattery),
                    photoPath = d.optString("photo", "").ifEmpty { null }
                )
            }
        }
        val places = o.getJSONArray("places").let { arr -> (0 until arr.length()).map { placeFrom(arr.getJSONObject(it)) } }

        val saved = o.getJSONArray("widgets").let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val w = arr.getJSONObject(i)
                runCatching {
                    WidgetConfig(WidgetId.valueOf(w.getString("id")), w.getBoolean("visible"), w.getBoolean("large"))
                }.getOrNull()
            }
        }
        val widgets = saved + def.widgets.filter { d -> saved.none { it.id == d.id } }

        val t = o.getJSONObject("theme")
        return AppData(
            drones = drones,
            activeDroneId = o.getLong("activeDroneId"),
            savedPlaces = places,
            currentPlace = placeFrom(o.getJSONObject("current")),
            widgets = widgets,
            theme = ThemeColors(t.getLong("bg"), t.getLong("ok"), t.getLong("caution"), t.getLong("no"), t.getLong("accent")),
            nextId = o.getLong("nextId")
        )
    }

    private companion object {
        const val KEY = "data_v1"
        const val FAV = "favorites"
        const val LANG = "language"
    }
}
