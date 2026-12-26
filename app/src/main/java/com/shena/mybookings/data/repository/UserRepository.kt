package com.shena.mybookings.data.repository

import android.content.Context
import com.shena.mybookings.data.model.UserProfile
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.util.LocalImageStore
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val scope: UserScope,
    @ApplicationContext private val context: Context,
) {
    /** Streams the signed-in artist's profile document. Emits null when it does not exist. */
    fun profileFlow(): Flow<UserProfile?> = callbackFlow {
        val uid = scope.uid
        if (uid == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = scope.userDoc().addSnapshotListener { snap, err ->
            if (err != null) {
                // Don't crash on a listener error (e.g. PERMISSION_DENIED before rules deploy).
                android.util.Log.w("Firestore", "Profile listener error: ${err.message}")
                trySend(null); close(); return@addSnapshotListener
            }
            trySend(snap?.toObject(UserProfile::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun getProfileOnce(): UserProfile? = runCatching {
        scope.userDoc().get().await().toObject(UserProfile::class.java)
    }.getOrNull()

    /** Forces a server fetch so the live listener emits the freshest profile (pull-to-refresh). */
    suspend fun refresh() {
        if (scope.uid == null) return
        runCatching { scope.userDoc().get(com.google.firebase.firestore.Source.SERVER).await() }
    }

    /** Creates the user document right after registration (setup not yet complete). */
    suspend fun createInitialProfile(email: String): Resource<Unit> = try {
        val now = System.currentTimeMillis()
        val profile = UserProfile(
            uid = scope.requireUid(),
            email = email,
            isSetupCompleted = false,
            createdAt = now,
            updatedAt = now,
        )
        scope.userDoc().set(profile).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun saveBusinessSetup(
        businessName: String,
        artistName: String,
        businessPhone: String,
        businessAddress: String,
        currency: String,
        businessLogo: String,
    ): Resource<Unit> = updateFields(
        mapOf(
            "businessName" to businessName,
            "artistName" to artistName,
            "businessPhone" to businessPhone,
            "businessAddress" to businessAddress,
            "currency" to currency,
            "businessLogo" to businessLogo,
            "isSetupCompleted" to true,
        ),
    )

    suspend fun updateProfileInfo(
        artistName: String,
        email: String,
        phone: String,
        profilePhoto: String,
    ): Resource<Unit> = updateFields(
        mapOf(
            "artistName" to artistName,
            "email" to email,
            "phone" to phone,
            "profilePhoto" to profilePhoto,
        ),
    )

    suspend fun updateBusinessInfo(
        businessName: String,
        businessPhone: String,
        businessAddress: String,
        currency: String,
        businessLogo: String,
    ): Resource<Unit> = updateFields(
        mapOf(
            "businessName" to businessName,
            "businessPhone" to businessPhone,
            "businessAddress" to businessAddress,
            "currency" to currency,
            "businessLogo" to businessLogo,
            "isSetupCompleted" to true,
        ),
    )

    /** Saves the merged profile (personal + business details) in one write. */
    suspend fun saveFullProfile(
        artistName: String,
        email: String,
        phone: String,
        profilePhoto: String,
        businessName: String,
        businessLogo: String,
        businessPhone: String,
        businessAddress: String,
        currency: String,
    ): Resource<Unit> = updateFields(
        mapOf(
            "artistName" to artistName,
            "email" to email,
            "phone" to phone,
            "profilePhoto" to profilePhoto,
            "businessName" to businessName,
            "businessLogo" to businessLogo,
            "businessPhone" to businessPhone,
            "businessAddress" to businessAddress,
            "currency" to currency,
            // Setup counts as complete once a business name exists.
            "isSetupCompleted" to businessName.isNotBlank(),
        ),
    )

    suspend fun updateNotificationPrefs(
        enabled: Boolean,
        oneDayBefore: Boolean,
        twoHoursBefore: Boolean,
    ): Resource<Unit> = updateFields(
        mapOf(
            "notificationsEnabled" to enabled,
            "remindOneDayBefore" to oneDayBefore,
            "remindTwoHoursBefore" to twoHoursBefore,
        ),
    )

    private suspend fun updateFields(fields: Map<String, Any>): Resource<Unit> = try {
        val merged = fields + ("updatedAt" to System.currentTimeMillis())
        scope.userDoc().set(merged, com.google.firebase.firestore.SetOptions.merge()).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    /**
     * Saves a branding image (logo / profile photo) to the device's private storage and returns
     * its local file path.
     *
     * Firebase's free (Spark) plan has no Cloud Storage, so images are kept on-device only. The
     * returned path is stored on the profile and loaded directly by Coil across the app and by the
     * invoice renderer, so the same image appears everywhere — in the app and on bills. [folder] is
     * the image key, e.g. "logo" or "profile".
     */
    suspend fun uploadImage(folder: String, bytes: ByteArray): Resource<String> = try {
        scope.requireUid() // ensure a user is signed in before writing branding
        val path = LocalImageStore.save(context, folder, bytes)
        Resource.Success(path)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    suspend fun updateFcmToken(token: String) {
        runCatching {
            scope.userDoc().update("fcmToken", token).await()
        }
    }
}
