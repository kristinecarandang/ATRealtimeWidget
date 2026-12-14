package com.example.atrealtimewidget

import android.util.Log
import retrofit2.HttpException
import java.util.Calendar
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "AtApi"
private const val DEPARTURES_TO_SHOW = 3
private const val HOUR_RANGE = 3

// Everything the screen needs: the station name and the next few departures.
data class DepartureBoard(val stopName: String, val rows: List<DepartureRow>)

// Loads the board. On failure, returns the exception so the screen can say what went wrong.
suspend fun loadDepartureBoard(stopId: String): Result<DepartureBoard> {
    val result = runCatching { fetchDepartureBoard(stopId) }
    result.exceptionOrNull()?.let { error ->
        // If the screen closed mid-download, let Kotlin finish cancelling instead of showing an error.
        if (error is CancellationException) throw error
        Log.e(TAG, "Failed to load departures", error)
    }
    return result
}

private suspend fun fetchDepartureBoard(stopId: String): DepartureBoard {
    val stop = AtApiClient.service.getStop(
        stopId = stopId,
        apiKey = BuildConfig.AT_API_KEY
    )

    val now = Calendar.getInstance()
    val query = serviceQueryFor(now)
    val trips = try {
        AtApiClient.service.getStopTrips(
            stopId = stopId,
            date = query.date,
            startHour = query.startHour,
            hourRange = HOUR_RANGE,
            apiKey = BuildConfig.AT_API_KEY
        ).data
    } catch (e: HttpException) {
        if (isNoTripsResponse(e)) emptyList() else throw e
    }
    val next = nextDepartures(trips, serviceSecondsOf(now), DEPARTURES_TO_SHOW)

    val live = if (next.isEmpty()) emptyMap() else liveStatusByTrip(
        AtApiClient.service.getTripUpdates(
            tripIds = next.joinToString(",") { it.tripId },
            apiKey = BuildConfig.AT_API_KEY
        )
    )

    // These two never fail the board: a failed lookup just means no label.
    val platforms = platformsByStop(next) { departureStopId ->
        AtApiClient.service.getStop(
            stopId = departureStopId,
            apiKey = BuildConfig.AT_API_KEY
        ).data.attributes.platformCode
    }
    val routes = routeLabelsByRoute(next) { routeId ->
        AtApiClient.service.getRoute(
            routeId = routeId,
            apiKey = BuildConfig.AT_API_KEY
        ).data.attributes
    }

    val board = DepartureBoard(
        stopName = stop.data.attributes.stopName,
        rows = next.map {
            toDepartureRow(it, live[it.tripId], platforms[it.stopId], routes[it.routeId])
        }
    )
    board.rows.forEach {
        Log.d(TAG, "Departs: ${departureText(it)} ${platformLabel(it.platform)}")
    }
    return board
}
