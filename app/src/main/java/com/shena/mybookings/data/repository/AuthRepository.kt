package com.shena.mybookings.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    val currentUid: String? get() = auth.currentUser?.uid

    /** Emits the signed-in user (or null) and updates on sign-in / sign-out. */
    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun register(email: String, password: String): Resource<String> = try {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val uid = result.user?.uid ?: error("Registration failed")
        Resource.Success(uid)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun login(email: String, password: String): Resource<Unit> = try {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun sendPasswordReset(email: String): Resource<Unit> = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun changePassword(newPassword: String): Resource<Unit> = try {
        val user = auth.currentUser ?: error("Not signed in")
        user.updatePassword(newPassword).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(
            "Couldn't change password. You may need to sign out and sign in again first.",
            e,
        )
    }

    fun logout() = auth.signOut()
}
