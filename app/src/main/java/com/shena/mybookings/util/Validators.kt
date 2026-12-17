package com.shena.mybookings.util

import android.util.Patterns

object Validators {

    fun emailError(email: String): String? = when {
        email.isBlank() -> "Email is required"
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email"
        else -> null
    }

    fun passwordError(password: String): String? = when {
        password.isBlank() -> "Password is required"
        password.length < 6 -> "Password must be at least 6 characters"
        else -> null
    }

    fun confirmPasswordError(password: String, confirm: String): String? = when {
        confirm.isBlank() -> "Please confirm your password"
        password != confirm -> "Passwords do not match"
        else -> null
    }

    fun requiredError(value: String, field: String): String? =
        if (value.isBlank()) "$field is required" else null

    fun phoneError(phone: String, required: Boolean = true): String? {
        val digits = phone.filter { it.isDigit() }
        return when {
            phone.isBlank() -> if (required) "Phone number is required" else null
            digits.length < 7 -> "Enter a valid phone number"
            else -> null
        }
    }

    /** Parses a user-entered amount; returns null if invalid or negative. */
    fun parseAmount(text: String): Double? {
        val cleaned = text.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0.0
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value < 0) null else value
    }
}
