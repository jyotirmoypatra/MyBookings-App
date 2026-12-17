package com.shena.mybookings.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.repository.AuthRepository
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.util.AppDefaults
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.Validators
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val artistName: String = "",
    val email: String = "",
    val phone: String = "",
    val profilePhoto: String = "",
    // Business details (merged into this screen).
    val businessName: String = "",
    val businessLogo: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val currency: String = AppDefaults.DEFAULT_CURRENCY,
    val notificationsEnabled: Boolean = true,
    val remindOneDay: Boolean = true,
    val remindTwoHours: Boolean = true,
    val loading: Boolean = true,
    val uploading: Boolean = false,
    val uploadingLogo: Boolean = false,
    val saving: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepo: UserRepository,
    private val authRepo: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state = _state.asStateFlow()

    init { load() }

    /** Re-fetch the latest profile from Firebase (called when the screen is reopened). */
    fun refresh() = load()

    private fun load() {
        viewModelScope.launch {
            val p = userRepo.getProfileOnce()
            _state.update {
                it.copy(
                    loading = false,
                    artistName = p?.artistName ?: "",
                    email = p?.email ?: authRepo.currentUser?.email ?: "",
                    phone = p?.phone ?: "",
                    profilePhoto = p?.profilePhoto ?: "",
                    businessName = p?.businessName ?: "",
                    businessLogo = p?.businessLogo ?: "",
                    businessPhone = p?.businessPhone ?: "",
                    businessAddress = p?.businessAddress ?: "",
                    currency = p?.currency ?: AppDefaults.DEFAULT_CURRENCY,
                    notificationsEnabled = p?.notificationsEnabled ?: true,
                    remindOneDay = p?.remindOneDayBefore ?: true,
                    remindTwoHours = p?.remindTwoHoursBefore ?: true,
                )
            }
        }
    }

    fun onArtistName(v: String) = _state.update { it.copy(artistName = v) }
    fun onEmail(v: String) = _state.update { it.copy(email = v) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v) }
    fun onBusinessName(v: String) = _state.update { it.copy(businessName = v) }
    fun onBusinessPhone(v: String) = _state.update { it.copy(businessPhone = v) }
    fun onBusinessAddress(v: String) = _state.update { it.copy(businessAddress = v) }
    fun onCurrency(v: String) = _state.update { it.copy(currency = v) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun uploadPhoto(bytes: ByteArray) {
        _state.update { it.copy(uploading = true) }
        viewModelScope.launch {
            when (val r = userRepo.uploadImage("profile", bytes)) {
                is Resource.Success -> _state.update { it.copy(uploading = false, profilePhoto = r.data) }
                is Resource.Error -> _state.update { it.copy(uploading = false, message = r.message) }
                else -> Unit
            }
        }
    }

    fun uploadLogo(bytes: ByteArray) {
        _state.update { it.copy(uploadingLogo = true) }
        viewModelScope.launch {
            when (val r = userRepo.uploadImage("logo", bytes)) {
                is Resource.Success -> _state.update { it.copy(uploadingLogo = false, businessLogo = r.data) }
                is Resource.Error -> _state.update { it.copy(uploadingLogo = false, message = r.message) }
                else -> Unit
            }
        }
    }

    /** Saves both personal and business details together. */
    fun saveProfile() {
        val s = _state.value
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val r = userRepo.saveFullProfile(
                artistName = s.artistName.trim(),
                email = s.email.trim(),
                phone = s.phone.trim(),
                profilePhoto = s.profilePhoto,
                businessName = s.businessName.trim(),
                businessLogo = s.businessLogo,
                businessPhone = s.businessPhone.trim(),
                businessAddress = s.businessAddress.trim(),
                currency = s.currency,
            )
            _state.update {
                it.copy(saving = false, message = if (r is Resource.Error) r.message else "Profile saved")
            }
        }
    }

    fun setNotificationsEnabled(v: Boolean) {
        _state.update { it.copy(notificationsEnabled = v) }
        persistPrefs()
    }

    fun setRemindOneDay(v: Boolean) {
        _state.update { it.copy(remindOneDay = v) }
        persistPrefs()
    }

    fun setRemindTwoHours(v: Boolean) {
        _state.update { it.copy(remindTwoHours = v) }
        persistPrefs()
    }

    private fun persistPrefs() {
        val s = _state.value
        viewModelScope.launch {
            userRepo.updateNotificationPrefs(s.notificationsEnabled, s.remindOneDay, s.remindTwoHours)
        }
    }

    fun changePassword(newPassword: String) {
        val err = Validators.passwordError(newPassword)
        if (err != null) { _state.update { it.copy(message = err) }; return }
        viewModelScope.launch {
            val r = authRepo.changePassword(newPassword)
            _state.update {
                it.copy(message = if (r is Resource.Error) r.message else "Password updated")
            }
        }
    }
}
