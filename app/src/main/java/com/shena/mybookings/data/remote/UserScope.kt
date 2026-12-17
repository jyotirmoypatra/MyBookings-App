package com.shena.mybookings.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import com.shena.mybookings.util.FsPaths
import javax.inject.Inject
import javax.inject.Singleton

/** Resolves Firestore references scoped to the signed-in artist (users/{uid}/...). */
@Singleton
class UserScope @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val uid: String? get() = auth.currentUser?.uid

    fun requireUid(): String = uid ?: throw IllegalStateException("You are signed out.")

    fun userDoc(): DocumentReference = db.collection(FsPaths.USERS).document(requireUid())

    fun services(): CollectionReference = userDoc().collection(FsPaths.SERVICES)
    fun customers(): CollectionReference = userDoc().collection(FsPaths.CUSTOMERS)
    fun bookings(): CollectionReference = userDoc().collection(FsPaths.BOOKINGS)
    fun transactions(): CollectionReference = userDoc().collection(FsPaths.TRANSACTIONS)
    fun invoices(): CollectionReference = userDoc().collection(FsPaths.INVOICES)
    fun notifications(): CollectionReference = userDoc().collection(FsPaths.NOTIFICATIONS)

    fun newBatch(): WriteBatch = db.batch()
}
