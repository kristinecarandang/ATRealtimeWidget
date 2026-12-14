package com.example.atrealtimewidget

import com.google.gson.JsonSyntaxException
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class LoadErrorTest {
    // A fake AT error response, built in memory (no network).
    private fun httpError(code: Int) =
        HttpException(Response.error<Any>(code, ResponseBody.create(null, "")))

    @Test
    fun noConnection_isNoInternet() {
        assertEquals(LoadError.NoInternet, loadErrorFor(UnknownHostException("api.at.govt.nz")))
    }

    @Test
    fun timeout_isNoInternet() {
        assertEquals(LoadError.NoInternet, loadErrorFor(SocketTimeoutException("timeout")))
    }

    @Test
    fun otherNetworkFailure_isNoInternet() {
        assertEquals(LoadError.NoInternet, loadErrorFor(IOException("connection reset")))
    }

    @Test
    fun atServerError_isAtUnavailable() {
        assertEquals(LoadError.AtUnavailable, loadErrorFor(httpError(500)))
    }

    @Test
    fun badApiKey_isAtUnavailable() {
        assertEquals(LoadError.AtUnavailable, loadErrorFor(httpError(401)))
    }

    @Test
    fun unexpectedData_isUnknown() {
        assertEquals(LoadError.Unknown, loadErrorFor(JsonSyntaxException("bad json")))
    }

    @Test
    fun anythingElse_isUnknown() {
        assertEquals(LoadError.Unknown, loadErrorFor(IllegalStateException("oops")))
    }

    @Test
    fun messages_matchWhatTheScreenShows() {
        assertEquals("No internet connection", LoadError.NoInternet.message)
        assertEquals("Couldn't reach Auckland Transport", LoadError.AtUnavailable.message)
        assertEquals("Something went wrong", LoadError.Unknown.message)
    }

    @Test
    fun notFound_isNoTrips() {
        assertEquals(true, isNoTripsResponse(httpError(404)))
    }

    @Test
    fun serverError_isNotNoTrips() {
        assertEquals(false, isNoTripsResponse(httpError(500)))
    }

    @Test
    fun badApiKey_isNotNoTrips() {
        assertEquals(false, isNoTripsResponse(httpError(401)))
    }

    @Test
    fun networkFailure_isNotNoTrips() {
        assertEquals(false, isNoTripsResponse(IOException("connection reset")))
    }
}
