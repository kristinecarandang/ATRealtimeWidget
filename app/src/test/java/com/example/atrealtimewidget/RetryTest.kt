package com.example.atrealtimewidget

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException

class RetryTest {
    private var tries = 0

    @Test
    fun success_isNotRepeated() = runTest {
        assertEquals("stops", withOneRetry { tries++; "stops" })
        assertEquals(1, tries)
    }

    @Test
    fun timeout_isTriedOnceMore() = runTest {
        val result = withOneRetry {
            tries++
            if (tries == 1) throw SocketTimeoutException("timeout")
            "stops"
        }
        assertEquals("stops", result)
        assertEquals(2, tries)
    }

    @Test
    fun secondTimeout_givesUp() = runTest {
        val result = runCatching {
            withOneRetry<String> { tries++; throw SocketTimeoutException("timeout") }
        }
        assertTrue(result.exceptionOrNull() is SocketTimeoutException)
        assertEquals(2, tries)
    }

    @Test
    fun otherFailure_isNotRetried() = runTest {
        val result = runCatching {
            withOneRetry<String> { tries++; error("unexpected") }
        }
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertEquals(1, tries)
    }
}
