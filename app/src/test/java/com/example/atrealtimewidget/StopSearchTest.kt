package com.example.atrealtimewidget

import org.junit.Assert.assertEquals
import org.junit.Test

private const val TRAIN = 2
private const val BUS = 3

class StopSearchTest {

    private fun station(number: String, name: String, vehicleType: Int) =
        Stop("$number-id", name, number, isStation = true, vehicleType = vehicleType, parentStationId = null)

    private fun busStop(number: String, name: String) =
        Stop("$number-id", name, number, isStation = false, vehicleType = BUS, parentStationId = null)

    private fun platform(number: String, name: String, parent: String) =
        Stop("$number-id", name, number, isStation = false, vehicleType = TRAIN, parentStationId = "$parent-id")

    // Names and stop numbers copied from AT's real list.
    private val stops = listOf(
        station("11713", "Stop A Maungawhau Station", BUS),
        platform("9291", "Maungawhau Train Station 1", parent = "136"),
        station("136", "Maungawhau Train Station", TRAIN),
        busStop("2419", "Mangere College"),
        busStop("2390", "Mangere College"),
        busStop("1349", "New World Victoria Park"),
        station("11148", "New Lynn Station", BUS),
        station("129", "New Lynn Train Station", TRAIN),
        station("115", "Newmarket Train Station", TRAIN),
        busStop("1040", "Onehunga Station"),
        busStop("1402", "Dress Smart Onehunga"),
        busStop("1314", "Onehunga High School"),
        busStop("2205", "Reserved for future project")
    )

    private fun numbersFor(text: String): List<String> =
        searchStops(stops, text).map { it.number }

    @Test
    fun `part of a name matches, train station first and platforms hidden`() {
        assertEquals(listOf("136", "11713"), numbersFor("ungawh"))
    }

    @Test
    fun `capitals don't matter`() {
        assertEquals(listOf("136", "11713"), numbersFor("MAUNGAwhau"))
    }

    @Test
    fun `extra spaces don't matter`() {
        assertEquals(listOf("129", "11148"), numbersFor("  new   lynn "))
    }

    @Test
    fun `extra spaces in AT's own name don't matter`() {
        val spaced = listOf(busStop("1", "Queen  Street "))
        assertEquals(spaced, searchStops(spaced, "queen street"))
    }

    @Test
    fun `words can be in any order`() {
        assertEquals(listOf("136"), numbersFor("train maungawhau"))
    }

    @Test
    fun `words match a name written with hyphens`() {
        val karanga = listOf(station("1", "Karanga-a-Hape Station", BUS))
        assertEquals(karanga, searchStops(karanga, "karanga a hape"))
    }

    @Test
    fun `every word must match`() {
        assertEquals(emptyList<String>(), numbersFor("maungawhau college"))
    }

    @Test
    fun `train stations, then other stations, then stops`() {
        assertEquals(listOf("129", "115", "11148", "1349"), numbersFor("new"))
    }

    @Test
    fun `names starting with the text come first, then A to Z`() {
        assertEquals(listOf("1314", "1040", "1402"), numbersFor("onehunga"))
    }

    @Test
    fun `stops sharing a name are both kept, in number order`() {
        assertEquals(listOf("2390", "2419"), numbersFor("mangere college"))
    }

    @Test
    fun `placeholder stops are hidden`() {
        assertEquals(emptyList<String>(), numbersFor("reserved"))
    }

    @Test
    fun `no match gives an empty list`() {
        assertEquals(emptyList<String>(), numbersFor("wellington"))
    }

    @Test
    fun `empty or blank text gives no suggestions`() {
        assertEquals(emptyList<String>(), numbersFor(""))
        assertEquals(emptyList<String>(), numbersFor("   "))
    }

    @Test
    fun `stops at 20 suggestions`() {
        val many = (1..30).map { busStop("$it", "Beach Road") }
        assertEquals(20, searchStops(many, "beach").size)
    }

    @Test
    fun `finds a stop by its number`() {
        assertEquals(listOf("2419"), numbersFor("2419"))
    }

    @Test
    fun `an exact number comes first, then numbers starting with it`() {
        val numbered = listOf(station("1361", "New Lynn Train Station", TRAIN), busStop("136", "Beach Road"))
        assertEquals(listOf("136", "1361"), searchStops(numbered, "136").map { it.number })
    }

    @Test
    fun `a platform's number finds its station`() {
        assertEquals(listOf("136"), numbersFor("9291"))
    }

    @Test
    fun `a number and a name together pick one of two stops sharing the name`() {
        assertEquals(listOf("2419"), numbersFor("2419 mangere"))
    }

    @Test
    fun `editing the chosen stop's label still finds it`() {
        val label = stopLabel(stops.single { it.number == "2419" })
        assertEquals("2419 · Mangere College", label)
        assertEquals(listOf("2419"), numbersFor(label.dropLast(1)))
    }

    @Test
    fun `just the dot gives no suggestions`() {
        assertEquals(emptyList<String>(), numbersFor("·"))
    }
}
