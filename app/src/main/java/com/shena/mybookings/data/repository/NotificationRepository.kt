package com.shena.mybookings.data.repository

import com.google.firebase.firestore.Query
import com.shena.mybookings.data.model.AppNotification
import com.shena.mybookings.data.model.NotificationType
import com.shena.mybookings.data.remote.UserScope
import com.shena.mybookings.data.remote.snapshotsAsFlow
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.friendlyMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val scope: UserScope,
) {
    fun notificationsFlow(): Flow<List<AppNotification>> =
        if (scope.uid == null) flowOf(emptyList())
        else scope.notifications().orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshotsAsFlow<AppNotification>()

    suspend fun add(
        title: String,
        message: String,
        type: NotificationType,
        bookingId: String = "",
        scheduledAt: Long = 0L,
    ): Resource<Unit> = try {
        val now = System.currentTimeMillis()
        scope.notifications().add(
            AppNotification(
                bookingId = bookingId,
                title = title,
                message = message,
                type = type,
                scheduledAt = scheduledAt,
                isRead = false,
                sentAt = now,
                createdAt = now,
            ),
        ).await()
        Resource.Success(Unit)
    } catch (e: Exception) {
        Resource.Error(e.friendlyMessage(), e)
    }

    // NOTE: we re-write the whole object via the POJO serializer instead of
    // update("isRead", true). Firestore maps the Kotlin boolean getter isRead() to a
    // different stored field name, so a literal field update writes a key the deserializer
    // never reads back — leaving the notification "unread". set() keeps naming consistent.
    suspend fun markRead(notification: AppNotification) {
        runCatching {
            scope.notifications().document(notification.id)
                .set(notification.copy(isRead = true)).await()
        }
    }

    suspend fun markAllRead(notifications: List<AppNotification>) {
        runCatching {
            val batch = scope.newBatch()
            notifications.forEach { n ->
                batch.set(scope.notifications().document(n.id), n.copy(isRead = true))
            }
            batch.commit().await()
        }
    }

    suspend fun delete(id: String) {
        runCatching { scope.notifications().document(id).delete().await() }
    }
}
