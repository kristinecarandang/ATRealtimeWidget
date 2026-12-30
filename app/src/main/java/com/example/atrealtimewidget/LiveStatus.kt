package com.example.atrealtimewidget

private const val SECONDS_PER_MINUTE = 60
private const val MAJOR_DELAY_MINUTES = 5

data class LiveStatus(val cancelled: Boolean, val delaySeconds: Int?)

fun liveStatusByTrip(response: TripUpdatesResponse): Map<String, LiveStatus> =
    (response.response?.entity ?: emptyList())
        .mapNotNull { it.tripUpdate }
        .associate { update ->
            update.trip.tripId to LiveStatus(
                cancelled = update.trip.scheduleRelationship == 3,
                delaySeconds = update.delay ?: update.stopTimeUpdate?.departure?.delay
            )
        }

fun describe(status: LiveStatus?): String = when {
    status == null -> "Scheduled (no live data)"
    status.cancelled -> "Cancelled"
    status.delaySeconds == null -> "Scheduled (no live data)"
    status.delaySeconds >= SECONDS_PER_MINUTE -> "${status.delaySeconds / SECONDS_PER_MINUTE} min late"
    status.delaySeconds <= -SECONDS_PER_MINUTE -> "${-status.delaySeconds / SECONDS_PER_MINUTE} min early"
    else -> "On time"
}

// How serious a status is. The screen picks its colour from this.
enum class StatusLevel { OnTime, Minor, Major, NoLiveData }

// Minor: 1 to 4 min late, or running early (you could miss it). Major: 5+ min late, or cancelled.
fun statusLevel(status: LiveStatus?): StatusLevel {
    val minutesLate = status?.delaySeconds?.let { it / SECONDS_PER_MINUTE }
    return when {
        status?.cancelled == true -> StatusLevel.Major
        minutesLate == null -> StatusLevel.NoLiveData
        minutesLate >= MAJOR_DELAY_MINUTES -> StatusLevel.Major
        minutesLate == 0 -> StatusLevel.OnTime
        else -> StatusLevel.Minor
    }
}
