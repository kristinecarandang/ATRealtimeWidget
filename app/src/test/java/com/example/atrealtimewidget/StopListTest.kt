package com.example.atrealtimewidget

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopListTest {

    // Four real entries from AT's "all stops" response: a train station, one of its
    // platforms, a bus stop, and a stop with no vehicle_type.
    private val stopsJson = """
        {"data":[
          {"type":"stop","id":"136-2d5b76e2","attributes":{"location_type":1,"stop_code":"136","stop_id":"136-2d5b76e2","stop_lat":-36.86746,"stop_lon":174.75838,"stop_name":"Maungawhau Train Station","vehicle_type":2,"wheelchair_boarding":0}},
          {"type":"stop","id":"9291-5f182165","attributes":{"location_type":0,"parent_station":"136-2d5b76e2","platform_code":"1","stop_code":"9291","stop_id":"9291-5f182165","stop_lat":-36.86746,"stop_lon":174.75838,"stop_name":"Maungawhau Train Station 1","vehicle_type":2,"wheelchair_boarding":0}},
          {"type":"stop","id":"2419-9c55e172","attributes":{"location_type":0,"stop_code":"2419","stop_id":"2419-9c55e172","stop_lat":-36.95938,"stop_lon":174.79171,"stop_name":"Mangere College","vehicle_type":3,"wheelchair_boarding":0}},
          {"type":"stop","id":"5405-543e887b","attributes":{"location_type":0,"stop_code":"5405","stop_id":"5405-543e887b","stop_lat":-36.86355,"stop_lon":174.60516,"stop_name":"Waitemata Drive","wheelchair_boarding":0}}
        ]}
    """.trimIndent()

    private fun parse(json: String): List<Stop> =
        toStops(Gson().fromJson(json, StopsResponse::class.java))

    private fun stopNumbered(number: String): Stop =
        parse(stopsJson).single { it.number == number }

    @Test
    fun `keeps every stop in order`() {
        assertEquals(listOf("136", "9291", "2419", "5405"), parse(stopsJson).map { it.number })
    }

    @Test
    fun `train station has its name, ID and stop number`() {
        val stop = stopNumbered("136")
        assertEquals("Maungawhau Train Station", stop.name)
        assertEquals("136-2d5b76e2", stop.id)
        assertTrue(stop.isTrainStation)
        assertFalse(stop.isPlatform)
    }

    @Test
    fun `platform points to its station and is not a station itself`() {
        val stop = stopNumbered("9291")
        assertTrue(stop.isPlatform)
        assertEquals("136-2d5b76e2", stop.parentStationId)
        assertFalse(stop.isTrainStation)
    }

    @Test
    fun `bus stop stands alone`() {
        val stop = stopNumbered("2419")
        assertEquals("Mangere College", stop.name)
        assertEquals(3, stop.vehicleType)
        assertFalse(stop.isStation)
        assertFalse(stop.isPlatform)
    }

    @Test
    fun `missing vehicle_type is unknown, not zero`() {
        val stop = stopNumbered("5405")
        assertEquals("Waitemata Drive", stop.name)
        assertNull(stop.vehicleType)
    }

    @Test
    fun `empty list gives no stops`() {
        assertEquals(emptyList<Stop>(), parse("""{"data":[]}"""))
    }
}
