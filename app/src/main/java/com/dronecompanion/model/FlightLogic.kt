package com.dronecompanion.model

import com.dronecompanion.R
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Lógica pura: semáforo por widget, veredicto y zona de vuelo simplificada.
 * Los umbrales son orientativos: ajústalos a tu criterio.
 * Los textos se devuelven como [Msg] (recursos de idioma), nunca como texto fijo.
 */
object FlightLogic {

    // ---------- Zona de vuelo (muy simplificada) ----------

    data class Airport(val name: String, val lat: Double, val lon: Double)

    /** Aeropuertos y aeródromos principales de España (coordenadas aproximadas). */
    val airports: List<Airport> = listOf(
        Airport("Madrid-Barajas", 40.4936, -3.5668),
        Airport("Madrid-Cuatro Vientos", 40.3708, -3.7852),
        Airport("Madrid-Getafe", 40.2994, -3.7234),
        Airport("Barcelona-El Prat", 41.2974, 2.0833),
        Airport("Valencia", 39.4893, -0.4816),
        Airport("Sevilla", 37.4180, -5.8931),
        Airport("Málaga-Costa del Sol", 36.6749, -4.4991),
        Airport("Bilbao", 43.3011, -2.9106),
        Airport("Palma de Mallorca", 39.5517, 2.7388),
        Airport("Alicante-Elche", 38.2822, -0.5582),
        Airport("Gran Canaria", 27.9319, -15.3866),
        Airport("Tenerife Sur", 28.0445, -16.5725),
        Airport("Santiago de Compostela", 42.8963, -8.4151),
        Airport("Zaragoza", 41.6662, -1.0415)
    )

    /** Distancia en km (fórmula de haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    data class ZoneResult(val status: Status, val text: Msg)

    fun zoneFor(lat: Double, lon: Double): ZoneResult {
        val insideSpain = lat in 27.0..44.0 && lon in -19.0..5.0
        if (!insideSpain) {
            return ZoneResult(Status.CAUTION, msg(R.string.zone_outside))
        }
        val nearest = airports.minByOrNull { distanceKm(lat, lon, it.lat, it.lon) }!!
        val d = distanceKm(lat, lon, nearest.lat, nearest.lon)
        val km = d.toInt()
        return when {
            d <= 8.0 -> ZoneResult(Status.NO, msg(R.string.zone_text_no, km, nearest.name))
            d <= 15.0 -> ZoneResult(Status.CAUTION, msg(R.string.zone_text_caution, km, nearest.name))
            else -> ZoneResult(Status.OK, msg(R.string.zone_text_ok))
        }
    }

    // ---------- Semáforo ----------

    private fun worst(vararg s: Status): Status = s.maxByOrNull { it.ordinal } ?: Status.OK

    fun windStatus(type: DroneType, gustKmh: Double): Status = when {
        gustKmh <= type.gustOk -> Status.OK
        gustKmh <= type.gustCaution -> Status.CAUTION
        else -> Status.NO
    }

    fun tempStatus(tempC: Double, battery: BatteryType): Status = when {
        tempC < 0 -> Status.NO
        tempC < battery.coldOk || tempC > 35 -> Status.CAUTION
        else -> Status.OK
    }

    fun rainStatus(probPct: Int?, precipMm: Double): Status {
        val byProb = when {
            (probPct ?: 0) < 20 -> Status.OK
            (probPct ?: 0) < 50 -> Status.CAUTION
            else -> Status.NO
        }
        val byNow = if (precipMm > 0.2) Status.NO else Status.OK
        return worst(byProb, byNow)
    }

    /** Minutos de luz que quedan hasta el atardecer (negativo si ya es de noche). */
    fun lightLeftMin(w: Weather): Int = when {
        w.nowMin < w.sunriseMin -> -1
        else -> w.sunsetMin - w.nowMin
    }

    fun lightStatus(w: Weather): Status {
        val left = lightLeftMin(w)
        return when {
            left <= 0 -> Status.NO
            left < 30 -> Status.CAUTION
            else -> Status.OK
        }
    }

    fun visibilityStatus(km: Double?): Status = when {
        km == null || km >= 5.0 -> Status.OK
        km >= 1.5 -> Status.CAUTION
        else -> Status.NO
    }

    fun kpStatus(kp: Double?): Status = when {
        kp == null || kp <= 4.0 -> Status.OK
        kp < 6.0 -> Status.CAUTION
        else -> Status.NO
    }

    // ---------- Tarjetas ----------

    data class CardInfo(val value: Msg, val sub: Msg, val label: Msg, val status: Status)

    data class Evaluation(
        val verdict: Status,
        val verdictText: Msg,
        val reason: Msg,
        val cards: Map<WidgetId, CardInfo>
    )

    fun formatMinutes(min: Int): String {
        if (min <= 0) return "0 min"
        return if (min >= 60) "${min / 60} h ${(min % 60).toString().padStart(2, '0')}" else "$min min"
    }

    fun formatClock(min: Int): String =
        "${(min / 60).toString().padStart(2, '0')}:${(min % 60).toString().padStart(2, '0')}"

    private fun statusLabel(s: Status): Msg = msg(
        when (s) {
            Status.OK -> R.string.st_ok
            Status.CAUTION -> R.string.st_caution
            Status.NO -> R.string.st_no
        }
    )

    private fun zoneLabel(s: Status): Msg = msg(
        when (s) {
            Status.OK -> R.string.zone_free
            Status.CAUTION -> R.string.zone_check
            Status.NO -> R.string.zone_banned
        }
    )

    private fun verdictMsg(s: Status): Msg = msg(
        when (s) {
            Status.OK -> R.string.verdict_ok
            Status.CAUTION -> R.string.verdict_caution
            Status.NO -> R.string.verdict_no
        }
    )

    fun evaluate(type: DroneType, battery: BatteryType, weather: Weather?, zone: ZoneResult): Evaluation {
        val cards = mutableMapOf<WidgetId, CardInfo>()
        cards[WidgetId.ZONE] = CardInfo(zoneLabel(zone.status), zone.text, zoneLabel(zone.status), zone.status)

        if (weather == null) {
            val none = CardInfo(Msg.Raw("—"), msg(R.string.no_data), msg(R.string.no_data_label), Status.CAUTION)
            for (id in listOf(WidgetId.WIND, WidgetId.TEMP, WidgetId.RAIN, WidgetId.LIGHT, WidgetId.VISIBILITY, WidgetId.KP)) {
                cards[id] = none
            }
            val verdict = worst(Status.CAUTION, zone.status)
            val reason = if (zone.status != Status.OK) zone.text else msg(R.string.reason_no_weather)
            cards[WidgetId.VERDICT] = CardInfo(verdictMsg(verdict), reason, statusLabel(verdict), verdict)
            return Evaluation(verdict, verdictMsg(verdict), reason, cards)
        }

        val wind = windStatus(type, weather.gustKmh)
        val temp = tempStatus(weather.tempC, battery)
        val rain = rainStatus(weather.rainProbPct, weather.precipMm)
        val light = lightStatus(weather)
        val vis = visibilityStatus(weather.visibilityKm)
        val kp = kpStatus(weather.kp)
        val raining = weather.precipMm > 0.2
        val left = lightLeftMin(weather)

        cards[WidgetId.WIND] = CardInfo(
            Msg.Raw("${weather.gustKmh.toInt()} km/h"),
            msg(R.string.sub_wind, weather.windKmh.toInt()),
            statusLabel(wind), wind
        )
        cards[WidgetId.TEMP] = CardInfo(
            Msg.Raw("${weather.tempC.toInt()}°C"),
            msg(R.string.sub_feels, weather.feelsC.toInt()),
            statusLabel(temp), temp
        )
        cards[WidgetId.RAIN] = CardInfo(
            Msg.Raw("${weather.rainProbPct ?: 0}%"),
            if (raining) msg(R.string.sub_raining) else msg(R.string.sub_next_hour),
            statusLabel(rain), rain
        )
        cards[WidgetId.LIGHT] = CardInfo(
            if (left > 0) Msg.Raw(formatMinutes(left)) else msg(R.string.light_none),
            msg(R.string.sub_sunset, formatClock(weather.sunsetMin)),
            statusLabel(light), light
        )
        cards[WidgetId.VISIBILITY] = CardInfo(
            Msg.Raw(weather.visibilityKm?.let { "${Math.round(it)} km" } ?: "—"),
            msg(R.string.sub_visibility),
            statusLabel(vis), vis
        )
        cards[WidgetId.KP] = CardInfo(
            Msg.Raw(weather.kp?.let { "Kp ${Math.round(it)}" } ?: "—"),
            msg(R.string.sub_kp),
            statusLabel(kp), kp
        )

        // El veredicto solo depende de zona, viento, lluvia, temperatura y luz (en este orden).
        val checks: List<Pair<Status, Msg>> = listOf(
            zone.status to zone.text,
            wind to msg(R.string.reason_wind, weather.gustKmh.toInt(), type.gustOk.toInt(), type.label),
            rain to (if (raining) msg(R.string.sub_raining) else msg(R.string.reason_rain_high)),
            temp to (if (weather.tempC < battery.coldOk) msg(R.string.reason_cold, battery.label) else msg(R.string.reason_hot)),
            light to (if (left <= 0) msg(R.string.reason_dark) else msg(R.string.reason_dusk))
        )
        val verdict = worst(*checks.map { it.first }.toTypedArray())
        val firstBad = checks.firstOrNull { it.first != Status.OK }
        val reason = firstBad?.second ?: msg(R.string.reason_all_ok, type.label)
        cards[WidgetId.VERDICT] = CardInfo(verdictMsg(verdict), reason, statusLabel(verdict), verdict)
        return Evaluation(verdict, verdictMsg(verdict), reason, cards)
    }
}
