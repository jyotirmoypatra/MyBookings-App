package com.shena.mybookings.presentation.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.AppNotification
import com.shena.mybookings.data.repository.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repo: NotificationRepository,
) : ViewModel() {

    val notifications = repo.notificationsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<AppNotification>())

    val unreadCount = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun markRead(notification: AppNotification) = viewModelScope.launch { repo.markRead(notification) }

    fun markAllRead() = viewModelScope.launch {
        repo.markAllRead(notifications.value.filter { !it.isRead })
    }

    fun delete(id: String) = viewModelScope.launch { repo.delete(id) }
}
