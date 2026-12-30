package com.example.atrealtimewidget

private const val MAX_SUGGESTIONS = 20

// AT keeps unused stops in its list under this name.
private const val PLACEHOLDER_NAME = "reserved for future project"

private val SPACES = Regex("\\s+")

// Finds the stops to suggest for what the user has typed so far, best matches first.
// Every typed word must be somewhere in the name, or be the start of the stop number, in any order.
fun searchStops(
    stops: List<Stop>,
    text: String,
    limit: Int = MAX_SUGGESTIONS
): List<Stop> {
    val query = searchable(text)
    // The box shows "2419 · Mangere College" after a choice, so skip the dot when that text is edited.
    val words = query.split(" ").filter { it.isNotEmpty() && it != LABEL_SEPARATOR.trim() }
    if (words.isEmpty()) return emptyList()
    // Signs at a station show the platform's own number, so that finds the station.
    val stationWithPlatform = stops.find { it.isPlatform && it.number == query }?.parentStationId

    fun isExactNumber(stop: Stop) = stop.number == query || stop.id == stationWithPlatform

    return stops
        .filter { stop ->
            val name = searchable(stop.name)
            !stop.isPlatform && name != PLACEHOLDER_NAME &&
                (words.all { it in name || stop.number.startsWith(it) } || isExactNumber(stop))
        }
        .sortedWith(
            compareBy(
                // false sorts before true, so an exact stop number comes first.
                { !isExactNumber(it) },
                { searchRank(it) },
                // Then names starting with the typed text.
                { !searchable(it.name).startsWith(query) },
                { searchable(it.name) },
                // Stops can share a name, so the number keeps their order steady.
                { it.number }
            )
        )
        .take(limit)
}

// Train stations first, then other stations, then stand-alone stops.
private fun searchRank(stop: Stop): Int = when {
    stop.isTrainStation -> 0
    stop.isStation -> 1
    else -> 2
}

// Ignores capitals and extra spaces.
private fun searchable(text: String): String =
    text.trim().replace(SPACES, " ").lowercase()
