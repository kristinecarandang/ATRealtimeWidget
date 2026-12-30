package com.example.atrealtimewidget

import android.util.Log
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "AtApi"

// AT's codes for the kind of place and the kind of vehicle.
private const val LOCATION_TYPE_STATION = 1
private const val VEHICLE_TYPE_TRAIN = 2

// Goes between the stop number and name.
const val LABEL_SEPARATOR = " · "

// One place from AT's stop list: a station, a platform inside a station, or a stand-alone stop.
data class Stop(
    val id: String,
    val name: String,
    // The stop number riders see on the sign, e.g. "2419".
    val number: String,
    val isStation: Boolean,
    // AT's vehicle number (e.g. 2 = train, 3 = bus, 4 = ferry), or null when AT doesn't say.
    val vehicleType: Int?,
    // Set only for platforms: the ID of the station they belong to.
    val parentStationId: String?
) {
    val isTrainStation: Boolean get() = isStation && vehicleType == VEHICLE_TYPE_TRAIN
    val isPlatform: Boolean get() = parentStationId != null
}

// "2419 · Mangere College". The number comes first because stops can share a name.
fun stopLabel(stop: Stop): String = "${stop.number}$LABEL_SEPARATOR${stop.name}"

fun toStops(response: StopsResponse): List<Stop> =
    response.data.map { stop ->
        val attributes = stop.attributes
        Stop(
            id = attributes.stopId,
            name = attributes.stopName,
            number = attributes.stopCode,
            isStation = attributes.locationType.toInt() == LOCATION_TYPE_STATION,
            vehicleType = attributes.vehicleType?.toInt(),
            parentStationId = attributes.parentStation
        )
    }

// Downloads every stop. On failure, returns the exception so the screen can say what went wrong.
suspend fun loadStops(): Result<List<Stop>> {
    val result = runCatching {
        toStops(withOneRetry { AtApiClient.service.getStops(apiKey = BuildConfig.AT_API_KEY) })
    }
    result.exceptionOrNull()?.let { error ->
        // If the screen closed mid-download, let Kotlin finish cancelling instead of showing an error.
        if (error is CancellationException) throw error
        Log.e(TAG, "Failed to load stops", error)
    }
    return result
}
