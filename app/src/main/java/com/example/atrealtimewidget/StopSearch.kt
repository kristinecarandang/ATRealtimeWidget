package com.example.atrealtimewidget

private const val MAX_SUGGESTIONS = 20

// AT keeps unused stops in its list under this name.
private const val PLACEHOLDER_NAME = "reserved for future project"

private val SPACES = Regex("\\s+")

// Finds the stops to suggest for what the user has typed so far, best matches first.
// Every typed word must appear somewhere in the name, in any order.
fun searchStops(
    stops: List<Stop>,
    text: String,
    limit: Int = MAX_SUGGESTIONS
): List<Stop> {
    val query = searchable(text)
    if (query.isEmpty()) return emptyList()
    val words = query.split(" ")

    return stops
        .filter { stop ->
            val name = searchable(stop.name)
            !stop.isPlatform && name != PLACEHOLDER_NAME && words.all { it in name }
        }
        .sortedWith(
            compareBy(
                { searchRank(it) },
                // false sorts before true, so names starting with the typed text come first.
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
