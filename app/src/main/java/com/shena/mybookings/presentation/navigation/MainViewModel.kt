package com.shena.mybookings.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.UserProfile
import com.shena.mybookings.data.repository.AuthRepository
import com.shena.mybookings.data.repository.NotificationRepository
import com.shena.mybookings.data.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepo: AuthRepository,
    userRepo: UserRepository,
    notificationRepo: NotificationRepository,
) : ViewModel() {

    val profile: StateFlow<UserProfile?> = userRepo.profileFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Count of unread notifications, for the top-bar bell badge. */
    val unreadCount: StateFlow<Int> = notificationRepo.notificationsFlow()
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun logout() = authRepo.logout()
}
