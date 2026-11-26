package com.tutpro.baresip

internal enum class RegistrationState(val label: String) {
    UNREGISTERED("Unregistered"),
    REGISTERING("Registering"),
    REGISTERED("Registered"),
    AUTHENTICATION_FAILED("Authentication failed"),
    TIMEOUT("Timeout"),
    FAILED("Registration failed");

    companion object {
        fun fromFailure(reason: String): RegistrationState {
            val code = reason.substringBefore(' ').toIntOrNull()
            return when {
                code == 401 || code == 407 ||
                    reason.contains("authentication", ignoreCase = true) -> AUTHENTICATION_FAILED
                code == 408 || code == 504 ||
                    reason.contains("timed out", ignoreCase = true) ||
                    reason.contains("timeout", ignoreCase = true) -> TIMEOUT
                else -> FAILED
            }
        }
    }
}
