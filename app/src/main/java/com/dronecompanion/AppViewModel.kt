package com.dronecompanion

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dronecompanion.data.ImageUtil
import com.dronecompanion.data.LocaleHelper
import com.dronecompanion.data.LocationHelper
import com.dronecompanion.data.Store
import com.dronecompanion.data.WeatherApi
import com.dronecompanion.model.AppData
import com.dronecompanion.model.BatteryType
import com.dronecompanion.model.Drone
import com.dronecompanion.model.DroneType
import com.dronecompanion.model.Place
import com.dronecompanion.model.ThemeColors
import com.dronecompanion.model.Weather
import com.dronecompanion.model.WidgetId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Menús inferiores (hojas) de la pantalla de inicio. */
enum class Sheet { DRONE_PICKER, PLACE, WIDGETS, SETTINGS }

/** Pestañas de la barra inferior. */
enum class Tab { HANGAR, HOME, MORE }

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = Store(app)

    var data by mutableStateOf(store.load())
        private set
    var weather by mutableStateOf<Weather?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var updatedAt by mutableStateOf<String?>(null)
        private set
    var locating by mutableStateOf(false)
        private set

    /** Mensaje breve para mostrar al usuario (id de un texto de los archivos de idioma). */
    var message by mutableStateOf<Int?>(null)

    var sheet by mutableStateOf<Sheet?>(null)
    var tab by mutableStateOf(Tab.HOME)

    /** Ids de los drones favoritos. */
    var favorites by mutableStateOf(store.favorites())
        private set

    /** "" = automático, "es" o "en". */
    var language by mutableStateOf(store.language())
        private set

    private var refreshJob: Job? = null

    val activeDrone: Drone?
        get() = data.drones.firstOrNull { it.id == data.activeDroneId } ?: data.drones.firstOrNull()

    /** Drones con los favoritos primero (mantiene el orden dentro de cada grupo). */
    val dronesSorted: List<Drone>
        get() = data.drones.sortedByDescending { it.id in favorites }

    /** Texto en el idioma elegido en la app (para nombres por defecto). */
    private fun str(id: Int, vararg args: Any): String =
        LocaleHelper.wrap(getApplication()).getString(id, *args)

    private fun update(block: (AppData) -> AppData) {
        data = block(data)
        store.save(data)
    }

    // ---------- Idioma ----------

    fun changeLanguage(tag: String) {
        store.saveLanguage(tag)
        language = tag
    }

    // ---------- Tiempo ----------

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            loading = true
            val p = data.currentPlace
            val (w, kp) = coroutineScope {
                val wd = async { WeatherApi.fetch(p.lat, p.lon) }
                val kd = async { WeatherApi.fetchKp() }
                wd.await() to kd.await()
            }
            weather = w?.copy(kp = kp)
            failed = w == null
            if (w != null) updatedAt = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            loading = false
        }
    }

    // ---------- Ubicación ----------

    fun useGps() {
        viewModelScope.launch {
            locating = true
            val loc = LocationHelper.current(getApplication())
            if (loc != null) {
                update {
                    it.copy(currentPlace = Place(AppData.CURRENT_PLACE_ID, "GPS", loc.first, loc.second, true))
                }
                sheet = null
                refresh()
            } else {
                message = R.string.msg_no_location
            }
            locating = false
        }
    }

    fun setPlace(p: Place) {
        update { it.copy(currentPlace = p) }
        sheet = null
        refresh()
    }

    /** Guarda las coordenadas dadas como lugar guardado (y lo selecciona). */
    fun savePlace(name: String, lat: Double, lon: Double) {
        val id = data.nextId
        val place = Place(id, name.ifBlank { str(R.string.default_place, id.toInt()) }, lat, lon)
        update { it.copy(savedPlaces = it.savedPlaces + place, nextId = it.nextId + 1, currentPlace = place) }
        sheet = null
        refresh()
    }

    fun deletePlace(id: Long) = update { it.copy(savedPlaces = it.savedPlaces.filterNot { p -> p.id == id }) }

    fun updatePlace(id: Long, name: String, lat: Double, lon: Double) {
        update { d ->
            val list = d.savedPlaces.map { if (it.id == id) it.copy(name = name.ifBlank { it.name }, lat = lat, lon = lon) else it }
            val current = if (d.currentPlace.id == id) list.first { it.id == id } else d.currentPlace
            d.copy(savedPlaces = list, currentPlace = current)
        }
        if (data.currentPlace.id == id) refresh()
    }

    /** Obtiene la ubicación actual sin cambiar el lugar seleccionado (para guardarla como lugar). */
    fun fetchLocation(onDone: (Pair<Double, Double>?) -> Unit) {
        viewModelScope.launch {
            locating = true
            val loc = LocationHelper.current(getApplication())
            locating = false
            if (loc == null) message = R.string.msg_no_location
            onDone(loc)
        }
    }

    // ---------- Drones ----------

    fun selectDrone(id: Long) = update { it.copy(activeDroneId = id) }

    fun toggleFavorite(id: Long) {
        favorites = if (id in favorites) favorites - id else favorites + id
        store.saveFavorites(favorites)
    }

    fun addDrone(name: String, type: DroneType, battery: BatteryType, photo: Uri?) {
        val id = data.nextId
        viewModelScope.launch {
            val path = photo?.let { savePhoto(it, id) }
            update {
                it.copy(
                    drones = it.drones + Drone(id, name.ifBlank { str(R.string.default_drone) }, type, battery, path),
                    activeDroneId = id,
                    nextId = it.nextId + 1
                )
            }
        }
    }

    /** Cambia nombre, tamaño, batería y (si [photo] no es null) la foto de un dron guardado. */
    fun updateDrone(id: Long, name: String, type: DroneType, battery: BatteryType, photo: Uri?) {
        viewModelScope.launch {
            val newPath = photo?.let { savePhoto(it, id) }
            update { d ->
                d.copy(drones = d.drones.map { dr ->
                    if (dr.id != id) {
                        dr
                    } else {
                        if (newPath != null) dr.photoPath?.let { old -> File(old).delete() }
                        dr.copy(
                            name = name.ifBlank { dr.name },
                            type = type,
                            battery = battery,
                            photoPath = newPath ?: dr.photoPath
                        )
                    }
                })
            }
        }
    }

    private suspend fun savePhoto(uri: Uri, id: Long): String? = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        val bmp = ImageUtil.decodeSampled({ resolver.openInputStream(uri) }, 512) ?: return@withContext null
        // Nombre único para que la foto nueva se vea al instante.
        val file = File(getApplication<Application>().filesDir, "drone_${id}_${System.currentTimeMillis()}.jpg")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        file.absolutePath
    }

    fun deleteDrone(id: Long) {
        update { d ->
            val left = d.drones.filterNot { it.id == id }
            d.drones.firstOrNull { it.id == id }?.photoPath?.let { File(it).delete() }
            d.copy(drones = left, activeDroneId = if (d.activeDroneId == id) left.firstOrNull()?.id ?: -1 else d.activeDroneId)
        }
        if (id in favorites) {
            favorites = favorites - id
            store.saveFavorites(favorites)
        }
    }

    // ---------- Widgets y tema ----------

    fun moveWidget(index: Int, delta: Int) = update { d ->
        val j = index + delta
        if (j !in d.widgets.indices) return@update d
        val list = d.widgets.toMutableList()
        val t = list[index]; list[index] = list[j]; list[j] = t
        d.copy(widgets = list)
    }

    fun toggleWidget(id: WidgetId) = update { d ->
        d.copy(widgets = d.widgets.map { if (it.id == id) it.copy(visible = !it.visible) else it })
    }

    fun toggleWidgetSize(id: WidgetId) = update { d ->
        d.copy(widgets = d.widgets.map { if (it.id == id) it.copy(large = !it.large) else it })
    }

    fun setTheme(t: ThemeColors) = update { it.copy(theme = t) }
}