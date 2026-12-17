package com.shena.mybookings.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class BusinessUiState(
    val businessName: String = "",
    val artistName: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val currency: String = AppDefaults.DEFAULT_CURRENCY,
    val businessLogo: String = "",
    val nameError: String? = null,
    val loading: Boolean = true,
    val uploading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class BusinessViewModel @Inject constructor(
    private val userRepo: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BusinessUiState())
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
                    businessName = p?.businessName ?: "",
                    artistName = p?.artistName ?: "",
                    businessPhone = p?.businessPhone ?: "",
                    businessAddress = p?.businessAddress ?: "",
                    currency = p?.currency ?: AppDefaults.DEFAULT_CURRENCY,
                    businessLogo = p?.businessLogo ?: "",
                )
            }
        }
    }

    fun onBusinessName(v: String) = _state.update { it.copy(businessName = v, nameError = null) }
    fun onArtistName(v: String) = _state.update { it.copy(artistName = v) }
    fun onPhone(v: String) = _state.update { it.copy(businessPhone = v) }
    fun onAddress(v: String) = _state.update { it.copy(businessAddress = v) }
    fun onCurrency(v: String) = _state.update { it.copy(currency = v) }

    fun uploadLogo(bytes: ByteArray) {
        _state.update { it.copy(uploading = true, error = null) }
        viewModelScope.launch {
            when (val r = userRepo.uploadImage("logo", bytes)) {
                is Resource.Success -> _state.update { it.copy(uploading = false, businessLogo = r.data) }
                is Resource.Error -> _state.update { it.copy(uploading = false, error = r.message) }
                else -> Unit
            }
        }
    }

    fun save() {
        val s = _state.value
        val nameErr = Validators.requiredError(s.businessName, "Business name")
        if (nameErr != null) {
            _state.update { it.copy(nameError = nameErr) }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val r = userRepo.saveBusinessSetup(
                businessName = s.businessName,
                artistName = s.artistName,
                businessPhone = s.businessPhone,
                businessAddress = s.businessAddress,
                currency = s.currency,
                businessLogo = s.businessLogo,
            )
            when (r) {
                is Resource.Success -> _state.update { it.copy(saving = false, saved = true) }
                is Resource.Error -> _state.update { it.copy(saving = false, error = r.message) }
                else -> Unit
            }
        }
    }
}
