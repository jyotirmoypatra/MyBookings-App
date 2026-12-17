package com.shena.mybookings.util

/**
 * Generic wrapper for one-shot operations (sign in, save, delete, ...).
 */
sealed interface Resource<out T> {
    data object Loading : Resource<Nothing>
    data class Success<out T>(val data: T) : Resource<T>
    data class Error(val message: String, val cause: Throwable? = null) : Resource<Nothing>
}

/** Convenience to turn a throwable into a friendly message. */
fun Throwable.friendlyMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
