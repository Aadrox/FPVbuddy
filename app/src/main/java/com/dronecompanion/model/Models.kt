package com.dronecompanion.model

/** Semáforo: verde, naranja, rojo. */
enum class Status { OK, CAUTION, NO }

/**
 * Tipo de batería. [coldOk] es la temperatura (°C) a partir de la cual no hay que preocuparse
 * por el frío; por debajo (y hasta 0 °C) sale aviso, y por debajo de 0 °C sale rojo.
 * Valores orientativos: las celdas Li-ion sufren más con el frío que un LiPo de alta descarga,
 * y un 1S pequeño se enfría muy rápido.
 */
enum class BatteryType(val label: String, val coldOk: Double) {
    LIPO_1S("LiPo 1S", 8.0),
    LIPO_2S("LiPo 2S", 5.0),
    LIPO_3S("LiPo 3S", 5.0),
    LIPO_4S("LiPo 4S", 5.0),
    LIPO_6S("LiPo 6S", 5.0),

    LIPO_8S("LiPo 8S", 5.0),
    LIION("Li-ion 18650", 10.0),

    LIION2("X2 Li-ion 18650", 10.0),
    SMART("Bateria Inteligente", 5.0)

}

/**
 * Tamaño/tipo de dron, desde Tinywhoop hasta 10″, con sus límites orientativos de rachas de
 * viento (km/h): hasta [gustOk] verde, hasta [gustCaution] naranja, más rojo.
 * [defaultBattery] es la batería típica que se propone al elegir ese tamaño.
 */
enum class DroneType(
    val label: String,
    val gustOk: Double,
    val gustCaution: Double,
    val defaultBattery: BatteryType
) {
    WHOOP("Tinywhoop", 10.0, 15.0, BatteryType.LIPO_1S),
    INCH_1("1″", 14.0, 20.0, BatteryType.LIPO_1S),
    CINE_1("Cine 1.4–1.6″", 10.0, 15.0, BatteryType.LIPO_1S),
    INCH_2("2″", 16.0, 24.0, BatteryType.LIPO_2S),
    CINE_2("Cine 2–2.5″", 14.0, 20.0, BatteryType.LIPO_2S),
    INCH_3("3″", 22.0, 30.0, BatteryType.LIPO_3S),
    CINE_3("Cine 3–3.5″", 19.0, 28.0, BatteryType.LIPO_4S),
    INCH_4("4″", 26.0, 36.0, BatteryType.LIPO_4S),
    INCH_5("5″", 30.0, 40.0, BatteryType.LIPO_4S),
    INCH_6("6″", 32.0, 42.0, BatteryType.LIPO_6S),
    INCH_7("7″", 34.0, 44.0, BatteryType.LIPO_6S),
    INCH_8("8″", 36.0, 46.0, BatteryType.LIPO_6S),
    INCH_9("9″", 38.0, 48.0, BatteryType.LIPO_6S),
    INCH_10("10″", 40.0, 50.0, BatteryType.LIPO_6S),

    DJI_NEO("DJI Neo", 20.0, 28.8, BatteryType.SMART),                  // Oficial: 8 m/s (28.8 km/h)
    DJI_NEO_2("DJI Neo 2", 27.0, 38.5, BatteryType.SMART),              // Oficial: 10.7 m/s (38.5 km/h)
    DJI_FLIP("DJI Flip", 27.0, 38.8, BatteryType.SMART),                // Oficial: 10.7–10.8 m/s (38.8 km/h)

    DJI_MAVIC_MINI("DJI Mavic Mini", 20.0, 28.8, BatteryType.SMART),    // Oficial: 8 m/s (28.8 km/h)
    DJI_MINI_2("DJI Mini 2", 27.0, 38.5, BatteryType.SMART),            // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_2_SE("DJI Mini 2 SE", 27.0, 38.5, BatteryType.SMART),      // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_4K("DJI Mini 4K", 27.0, 38.5, BatteryType.SMART),          // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_3("DJI Mini 3", 27.0, 38.5, BatteryType.SMART),            // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_3_PRO("DJI Mini 3 Pro", 27.0, 38.5, BatteryType.SMART),    // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_4_PRO("DJI Mini 4 Pro", 27.0, 38.5, BatteryType.SMART),    // Oficial: 10.7 m/s (38.5 km/h)
    DJI_MINI_5_PRO("DJI Mini 5 Pro", 30.0, 43.2, BatteryType.SMART),    // Oficial: 12 m/s (43.2 km/h)

    DJI_MAVIC_AIR("DJI Mavic Air", 25.0, 36.0, BatteryType.SMART),      // Oficial: 10 m/s (36.0 km/h)
    DJI_MAVIC_AIR_2("DJI Mavic Air 2", 26.0, 37.8, BatteryType.SMART),  // Oficial: 10.5 m/s (37.8 km/h)
    DJI_AIR_2S("DJI Air 2S", 27.0, 38.5, BatteryType.SMART),            // Oficial: 10.7 m/s (38.5 km/h)
    DJI_AIR_3("DJI Air 3", 30.0, 43.2, BatteryType.SMART),              // Oficial: 12 m/s (43.2 km/h)
    DJI_AIR_3S("DJI Air 3S", 30.0, 43.2, BatteryType.SMART),            // Oficial: 12 m/s (43.2 km/h)

    DJI_MAVIC_PRO("DJI Mavic Pro", 25.0, 36.0, BatteryType.SMART),            // Oficial: 10 m/s (36.0 km/h)
    DJI_MAVIC_2_PRO("DJI Mavic 2 Pro", 20.0, 29.0, BatteryType.SMART),        // Oficial: 29–38 km/h (Nivel 5)
    DJI_MAVIC_3("DJI Mavic 3", 30.0, 43.2, BatteryType.SMART),                // Oficial: 12 m/s (43.2 km/h)
    DJI_MAVIC_3_CLASSIC("DJI Mavic 3 Classic", 30.0, 43.2, BatteryType.SMART),// Oficial: 12 m/s (43.2 km/h)
    DJI_MAVIC_3_PRO("DJI Mavic 3 Pro", 30.0, 43.2, BatteryType.SMART),        // Oficial: 12 m/s (43.2 km/h)
    DJI_MAVIC_4_PRO("DJI Mavic 4 Pro", 30.0, 43.2, BatteryType.SMART),        // Oficial: 12 m/s (43.2 km/h)

    DJI_AVATA("DJI Avata", 27.0, 38.5, BatteryType.SMART),              // Oficial: 10.7 m/s (38.5 km/h)
    DJI_AVATA_2("DJI Avata 2", 27.0, 38.5, BatteryType.SMART),          // Oficial: 10.7 m/s (38.5 km/h)
    DJI_FPV("DJI FPV", 30.0, 43.2, BatteryType.SMART),                  // Oficial: 12 m/s / 39–49 km/h (Nivel 6)

    DJI_INSPIRE_2("DJI Inspire 2", 25.0, 36.0, BatteryType.SMART),            // Oficial: 10 m/s (36.0 km/h)
    DJI_INSPIRE_3("DJI Inspire 3", 35.0, 50.4, BatteryType.SMART),            // Oficial: 12 m/s despegue / 14 m/s vuelo
    DJI_MATRICE_30("DJI Matrice 30/30T", 30.0, 43.2, BatteryType.SMART),      // Oficial: 12 m/s (43.2 km/h)
    DJI_MATRICE_350_RTK("DJI Matrice 350 RTK", 30.0, 43.2, BatteryType.SMART);// Oficial: 12 m/s (43.2 km/h)
}

data class Drone(
    val id: Long,
    val name: String,
    val type: DroneType,
    val battery: BatteryType,
    val photoPath: String? = null
)

data class Place(
    val id: Long,
    val name: String,
    val lat: Double,
    val lon: Double,
    val isCurrentLocation: Boolean = false
)

enum class WidgetId(val title: String) {
    VERDICT("¿Puedo volar?"),
    WIND("Viento"),
    TEMP("Temperatura"),
    RAIN("Lluvia"),
    LIGHT("Luz de día"),
    ZONE("Zona de vuelo"),
    VISIBILITY("Visibilidad"),
    KP("Señal GPS")
}

data class WidgetConfig(val id: WidgetId, val visible: Boolean, val large: Boolean)

/** Colores como ARGB (0xFFRRGGBB). */
data class ThemeColors(
    val bg: Long,
    val ok: Long,
    val caution: Long,
    val no: Long,
    val accent: Long
)

/** Datos del tiempo en el punto elegido. Las horas son minutos desde medianoche, hora local del punto. */
data class Weather(
    val tempC: Double,
    val feelsC: Double,
    val windKmh: Double,
    val gustKmh: Double,
    val precipMm: Double,
    val rainProbPct: Int?,
    val visibilityKm: Double?,
    val sunriseMin: Int,
    val sunsetMin: Int,
    val nowMin: Int,
    val kp: Double? = null
)

data class AppData(
    val drones: List<Drone>,
    val activeDroneId: Long,
    val savedPlaces: List<Place>,
    val currentPlace: Place,
    val widgets: List<WidgetConfig>,
    val theme: ThemeColors,
    val nextId: Long
) {
    companion object {
        const val CURRENT_PLACE_ID = 0L

        val PRESETS: List<Pair<String, ThemeColors>> = listOf(
            "Kahoot" to ThemeColors(0xFF46178F, 0xFF26890C, 0xFFFFA602, 0xFFE21B3C, 0xFF1368CE),
            "Océano" to ThemeColors(0xFF1368CE, 0xFF26890C, 0xFFFFA602, 0xFFE21B3C, 0xFF46178F),
            "Claro" to ThemeColors(0xFFF2F2F2, 0xFF26890C, 0xFFFFA602, 0xFFE21B3C, 0xFF1368CE),
            "Oscuro" to ThemeColors(0xFF1F1F1F, 0xFF26890C, 0xFFFFA602, 0xFFE21B3C, 0xFF1368CE)
        )

        fun defaultWidgets(): List<WidgetConfig> = listOf(
            WidgetConfig(WidgetId.VERDICT, visible = true, large = true),
            WidgetConfig(WidgetId.WIND, visible = true, large = false),
            WidgetConfig(WidgetId.TEMP, visible = true, large = false),
            WidgetConfig(WidgetId.RAIN, visible = true, large = false),
            WidgetConfig(WidgetId.LIGHT, visible = true, large = false),
            WidgetConfig(WidgetId.ZONE, visible = true, large = true),
            WidgetConfig(WidgetId.VISIBILITY, visible = false, large = false),
            WidgetConfig(WidgetId.KP, visible = false, large = false)
        )

        fun default(): AppData = AppData(
            drones = listOf(
                Drone(1, "Mi 5″ freestyle", DroneType.INCH_5, BatteryType.LIPO_4S),
                Drone(2, "Tinywhoop", DroneType.WHOOP, BatteryType.LIPO_1S)
            ),
            activeDroneId = 1,
            savedPlaces = emptyList(),
            currentPlace = Place(CURRENT_PLACE_ID, "Madrid", 40.4168, -3.7038, isCurrentLocation = true),
            widgets = defaultWidgets(),
            theme = PRESETS[0].second,
            nextId = 3
        )
    }
}
