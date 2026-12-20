package com.dronecompanion.model

import com.dronecompanion.model.FlightLogic.ZoneResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlightLogicTest {

    private fun weather(gust: Double = 24.0, temp: Double = 9.0, prob: Int? = 5, precip: Double = 0.0, now: Int = 16 * 60 + 20) =
        Weather(
            tempC = temp, feelsC = temp - 2, windKmh = 14.0, gustKmh = gust,
            precipMm = precip, rainProbPct = prob, visibilityKm = 10.0,
            sunriseMin = 8 * 60 + 20, sunsetMin = 18 * 60 + 1, nowMin = now
        )

    private val free = ZoneResult(Status.OK, "libre")

    @Test
    fun sameGustsDifferentDrones() {
        val w = weather(gust = 24.0)
        assertEquals(Status.OK, FlightLogic.evaluate(DroneType.INCH_5, BatteryType.LIPO_4S, w, free).verdict)
        assertEquals(Status.NO, FlightLogic.evaluate(DroneType.WHOOP, BatteryType.LIPO_1S, w, free).verdict)
    }

    @Test
    fun zoneProhibitedWinsVerdict() {
        val zone = ZoneResult(Status.NO, Msg.Raw("prohibido"))
        val e = FlightLogic.evaluate(DroneType.INCH_5, BatteryType.LIPO_4S, weather(), zone)
        assertEquals(Status.NO, e.verdict)
        assertEquals(Msg.Raw("prohibido"), e.reason)
    }

    @Test
    fun coldIsCautionThenNo() {
        assertEquals(Status.CAUTION, FlightLogic.tempStatus(3.0, BatteryType.LIPO_4S))
        assertEquals(Status.NO, FlightLogic.tempStatus(-2.0, BatteryType.LIPO_4S))
        assertEquals(Status.OK, FlightLogic.tempStatus(9.0, BatteryType.LIPO_4S))
    }

    @Test
    fun liIonNeedsMoreWarmth() {
        // A 8 °C un LiPo 4S va bien, pero un Li-ion 18650 ya pide aviso.
        assertEquals(Status.OK, FlightLogic.tempStatus(8.0, BatteryType.LIPO_4S))
        assertEquals(Status.CAUTION, FlightLogic.tempStatus(8.0, BatteryType.LIION))
        assertEquals(Status.OK, FlightLogic.tempStatus(12.0, BatteryType.LIION))
    }

    @Test
    fun biggerDronesTolerateMoreWind() {
        val sizes = DroneType.entries.filter { !it.name.startsWith("DJI") }
        for (i in 1 until sizes.size) {
            assertTrue(sizes[i].gustOk >= sizes[i - 1].gustOk)
            assertTrue(sizes[i].gustCaution >= sizes[i - 1].gustCaution)
        }
        assertEquals(Status.NO, FlightLogic.windStatus(DroneType.INCH_2, 30.0))
        assertEquals(Status.OK, FlightLogic.windStatus(DroneType.INCH_10, 30.0))
    }

    @Test
    fun rainNowIsNo() {
        assertEquals(Status.NO, FlightLogic.rainStatus(5, 0.5))
        assertEquals(Status.CAUTION, FlightLogic.rainStatus(30, 0.0))
    }

    @Test
    fun lightStatusNearSunset() {
        assertEquals(Status.OK, FlightLogic.lightStatus(weather(now = 16 * 60 + 20)))
        assertEquals(Status.CAUTION, FlightLogic.lightStatus(weather(now = 17 * 60 + 40)))
        assertEquals(Status.NO, FlightLogic.lightStatus(weather(now = 18 * 60 + 30)))
        assertEquals(Status.NO, FlightLogic.lightStatus(weather(now = 6 * 60)))
    }

    @Test
    fun noWeatherIsCaution() {
        val e = FlightLogic.evaluate(DroneType.INCH_5, BatteryType.LIPO_4S, null, free)
        assertEquals(Status.CAUTION, e.verdict)
    }

    @Test
    fun zoneNearMadridAirport() {
        // Junto a Barajas
        assertEquals(Status.NO, FlightLogic.zoneFor(40.4936, -3.5668).status)
        // Centro de Madrid (~13 km de Barajas) -> aviso
        assertEquals(Status.CAUTION, FlightLogic.zoneFor(40.4168, -3.7038).status)
        // Fuera de España
        assertEquals(Status.CAUTION, FlightLogic.zoneFor(48.85, 2.35).status)
    }

    @Test
    fun formatting() {
        assertEquals("1 h 39", FlightLogic.formatMinutes(99))
        assertEquals("25 min", FlightLogic.formatMinutes(25))
        assertEquals("08:05", FlightLogic.formatClock(8 * 60 + 5))
        assertTrue(FlightLogic.distanceKm(40.0, -3.0, 40.0, -3.0) < 0.001)
    }
}
