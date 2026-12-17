package com.shena.mybookings.presentation.services

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.ServiceCategory
import com.shena.mybookings.data.model.SubCategory
import com.shena.mybookings.data.repository.ServiceRepository
import com.shena.mybookings.util.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServicesViewModel @Inject constructor(
    private val repo: ServiceRepository,
) : ViewModel() {

    val services = repo.servicesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    fun clearMessage() { _message.value = null }

    private fun run(block: suspend () -> Resource<Unit>) {
        viewModelScope.launch {
            val r = block()
            if (r is Resource.Error) _message.value = r.message
        }
    }

    fun addCategory(name: String, description: String, price: Double) =
        run { repo.addCategory(name, description, price) }

    fun updateCategory(id: String, name: String, description: String, price: Double) =
        run { repo.updateCategory(id, name, description, price) }

    fun setCategoryActive(id: String, active: Boolean) =
        run { repo.setCategoryActive(id, active) }

    fun deleteCategory(id: String) = run { repo.deleteCategory(id) }

    fun addSubcategory(categoryId: String, name: String, description: String, price: Double) =
        run { repo.addSubcategory(categoryId, SubCategory(name = name, description = description, defaultPrice = price)) }

    fun updateSubcategory(categoryId: String, sub: SubCategory) =
        run { repo.updateSubcategory(categoryId, sub) }

    fun deleteSubcategory(categoryId: String, subId: String) =
        run { repo.deleteSubcategory(categoryId, subId) }
}
