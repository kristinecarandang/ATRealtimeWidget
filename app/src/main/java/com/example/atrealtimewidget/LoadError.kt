package com.example.atrealtimewidget

import retrofit2.HttpException
import java.io.IOException

// The kinds of failure the screen can show, each with its message.
enum class LoadError(val message: String) {
    NoInternet("No internet connection"),
    AtUnavailable("Couldn't reach Auckland Transport"),
    Unknown("Something went wrong")
}

// Picks the kind of failure for an exception.
// IOException covers no connection, an unknown host and timeouts.
// HttpException means AT answered, but with an error code (e.g. 500, or 401 for a bad API key).
fun loadErrorFor(error: Throwable): LoadError = when (error) {
    is IOException -> LoadError.NoInternet
    is HttpException -> LoadError.AtUnavailable
    else -> LoadError.Unknown
}

private const val HTTP_NOT_FOUND = 404

// AT answers "404 Not Found" for a stop's trips when nothing runs in the time window
// (e.g. late at night), instead of an empty list. That means "no departures", not an error.
fun isNoTripsResponse(error: Throwable): Boolean =
    error is HttpException && error.code() == HTTP_NOT_FOUND
