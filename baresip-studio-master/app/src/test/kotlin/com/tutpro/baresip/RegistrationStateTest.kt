package com.tutpro.baresip

import org.junit.Assert.assertEquals
import org.junit.Test

class RegistrationStateTest {
    @Test
    fun distinguishesFinalAuthenticationErrorsFromPolicyRejections() {
        assertEquals(RegistrationState.AUTHENTICATION_FAILED, RegistrationState.fromFailure("401 Unauthorized"))
        assertEquals(RegistrationState.AUTHENTICATION_FAILED, RegistrationState.fromFailure("407 Proxy Authentication Required"))
        assertEquals(RegistrationState.FAILED, RegistrationState.fromFailure("403 Forbidden"))
    }

    @Test
    fun recognizesNativeAndSipTimeouts() {
        assertEquals(RegistrationState.TIMEOUT, RegistrationState.fromFailure("Connection timed out"))
        assertEquals(RegistrationState.TIMEOUT, RegistrationState.fromFailure("408 Request Timeout"))
        assertEquals(RegistrationState.TIMEOUT, RegistrationState.fromFailure("504 Server Time-out"))
        assertEquals(RegistrationState.FAILED, RegistrationState.fromFailure("Network is unreachable"))
    }
}
