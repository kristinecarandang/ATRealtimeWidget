package com.example.atrealtimewidget

import java.io.IOException

// Runs a download, and if the connection drops or times out, tries once more.
// Any other failure (e.g. an error code from AT) is passed on straight away.
suspend fun <T> withOneRetry(download: suspend () -> T): T {
    val firstTry = runCatching { download() }
    return if (firstTry.exceptionOrNull() is IOException) download() else firstTry.getOrThrow()
}
