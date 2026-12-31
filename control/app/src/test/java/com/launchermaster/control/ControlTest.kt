package com.launchermaster.control

import java.time.ZoneId
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ControlTest {
    private fun request(id: Long, status: String) = Recovery(id, "Ana", "Honor", true, false, status, "")

    @Test
    fun notifiesOnlyNewPendingRequestsInOrder() {
        val all = listOf(request(5, "pending"), request(4, "approved"), request(3, "pending"), request(2, "pending"))
        assertEquals(listOf(3L, 5L), newRequests(all, 2).map { it.id })
        assertTrue(newRequests(all, 5).isEmpty())
    }

    @Test
    fun checksTheNewAccountForm() {
        assertNull(signUpProblem("Luna_1", "a@b.com", "unaclavelarga"))
        assertNotNull(signUpProblem("ab", "a@b.com", "unaclavelarga"))
        assertNotNull(signUpProblem("Luna", "ab.com", "unaclavelarga"))
        assertNotNull(signUpProblem("Luna", "a@b.com", "corta"))
    }

    @Test
    fun formatsDatesAndKeepsStrangeOnes() {
        assertTrue(whenText("2026-12-31T22:30:00.123456+00:00", ZoneId.of("America/Mexico_City")).startsWith("31 de diciembre, 4:30"))
        assertEquals("hola", whenText("hola"))
    }

    @Test
    fun explainsErrorsInSpanish() {
        assertTrue("contraseña" in explain(ApiError(400, "invalid_credentials", "")))
        assertTrue("internet" in explain(java.io.IOException()))
    }
}
