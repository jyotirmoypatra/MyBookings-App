package com.shena.mybookings.data.remote

import android.util.Log
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Emits the current list of documents mapped to [T] whenever the query result changes.
 * Deserialization failures for a single document are skipped rather than crashing the stream.
 *
 * A listener error (e.g. PERMISSION_DENIED before the security rules are deployed, a missing
 * index, or a transient offline state) must never crash the app: we log it, emit an empty list,
 * and complete the flow cleanly instead of propagating the exception to collectors.
 */
inline fun <reified T : Any> Query.snapshotsAsFlow(): Flow<List<T>> = callbackFlow {
    val registration = addSnapshotListener { snapshot, error ->
        if (error != null) {
            Log.w("Firestore", "Snapshot listener error: ${error.message}")
            trySend(emptyList())
            close()
            return@addSnapshotListener
        }
        val items = snapshot?.documents?.mapNotNull { doc ->
            runCatching { doc.toObject(T::class.java) }.getOrNull()
        }.orEmpty()
        trySend(items)
    }
    awaitClose { registration.remove() }
}
