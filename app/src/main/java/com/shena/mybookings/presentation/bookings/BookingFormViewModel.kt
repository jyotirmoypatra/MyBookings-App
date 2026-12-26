package com.shena.mybookings.presentation.bookings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shena.mybookings.data.model.Booking
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.NotificationType
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.data.model.ServiceCategory
import com.shena.mybookings.data.model.ServiceSnapshot
import com.shena.mybookings.data.model.SubCategory
import com.shena.mybookings.data.repository.BookingRepository
import com.shena.mybookings.data.repository.CustomerRepository
import com.shena.mybookings.data.repository.NotificationRepository
import com.shena.mybookings.data.repository.ServiceRepository
import com.shena.mybookings.domain.reminders.ReminderScheduler
import com.shena.mybookings.util.Resource
import com.shena.mybookings.util.Validators
import com.shena.mybookings.util.formatDate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class BookingFormState(
    val editingId: String? = null,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val selectedCategory: ServiceCategory? = null,
    val selectedSub: SubCategory? = null,
    val serviceDescription: String = "",
    val servicePrice: String = "",
    val serviceQuantity: String = "1",
    val services: List<ServiceSnapshot> = emptyList(),
    val editingServiceIndex: Int? = null, // null = adding a new service in the dialog
    val bookingDate: Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    val bookingTimeMinutes: Int = 600,
    val advance: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val notes: String = "",
    val status: BookingStatus = BookingStatus.PENDING,
    val nameError: String? = null,
    val phoneError: String? = null,
    val serviceError: String? = null,
    val priceError: String? = null,
    val advanceError: String? = null,
    val saving: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class BookingFormViewModel @Inject constructor(
    private val bookingRepo: BookingRepository,
    private val customerRepo: CustomerRepository,
    private val notificationRepo: NotificationRepository,
    private val reminderScheduler: ReminderScheduler,
    serviceRepo: ServiceRepository,
    savedState: SavedStateHandle,
) : ViewModel() {

    private val editingId: String? = savedState["bookingId"]

    val categories = serviceRepo.servicesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow(BookingFormState(editingId = editingId))
    val state = _state.asStateFlow()

    init {
        if (editingId != null) loadForEdit(editingId)
    }

    private fun loadForEdit(id: String) {
        viewModelScope.launch {
            val b = bookingRepo.getBooking(id) ?: return@launch
            _state.update {
                it.copy(
                    customerName = b.customerName,
                    customerPhone = b.customerPhone,
                    customerAddress = b.customerAddress,
                    services = b.serviceList,
                    bookingDate = b.bookingDate,
                    bookingTimeMinutes = b.bookingTimeMinutes,
                    notes = b.notes,
                    status = b.status,
                )
            }
        }
    }

    fun onName(v: String) = _state.update { it.copy(customerName = v, nameError = null) }
    fun onPhone(v: String) = _state.update { it.copy(customerPhone = v, phoneError = null) }
    fun onCustomerAddress(v: String) = _state.update { it.copy(customerAddress = v) }
    fun onCategory(c: ServiceCategory) = _state.update {
        // Changing the category resets the sub-selection and refreshes the price to the
        // category's default (cleared if it has none), so a new choice starts fresh.
        it.copy(
            selectedCategory = c,
            selectedSub = null,
            serviceError = null,
            servicePrice = if (c.defaultPrice > 0) c.defaultPrice.toLong().toString() else "",
            serviceDescription = c.description,
        )
    }
    fun onSub(s: SubCategory) = _state.update {
        // Always take the newly selected subcategory's price/description, even on a re-select.
        it.copy(
            selectedSub = s,
            serviceError = null,
            servicePrice = if (s.defaultPrice > 0) s.defaultPrice.toLong().toString() else it.servicePrice,
            serviceDescription = s.description.ifBlank { it.serviceDescription },
        )
    }
    fun onServiceDescription(v: String) = _state.update { it.copy(serviceDescription = v) }
    fun onDate(v: Long) = _state.update { it.copy(bookingDate = v) }
    fun onTime(v: Int) = _state.update { it.copy(bookingTimeMinutes = v) }
    fun onServicePrice(v: String) = _state.update { it.copy(servicePrice = v.sanitizeAmount(), priceError = null) }
    fun onServiceQuantity(v: String) = _state.update { it.copy(serviceQuantity = v.filter { c -> c.isDigit() }.take(4)) }
    fun onAdvance(v: String) = _state.update { it.copy(advance = v.sanitizeAmount(), advanceError = null) }

    /** Clears the service editor fields for a fresh "Add service" dialog. */
    fun startAddService() = _state.update {
        it.copy(
            editingServiceIndex = null,
            selectedCategory = null, selectedSub = null,
            serviceDescription = "", servicePrice = "", serviceQuantity = "1",
            serviceError = null, priceError = null,
        )
    }

    /** Loads an existing service into the editor so the dialog can edit it in place. */
    fun editService(index: Int) {
        val svc = _state.value.services.getOrNull(index) ?: return
        val cat = categories.value.firstOrNull { it.id == svc.categoryId }
        val sub = cat?.subcategories?.firstOrNull { it.id == svc.subcategoryId }
        _state.update {
            it.copy(
                editingServiceIndex = index,
                selectedCategory = cat,
                selectedSub = sub,
                serviceDescription = svc.description,
                servicePrice = if (svc.price > 0) svc.price.toLong().toString() else "",
                serviceQuantity = svc.qty.toString(),
                serviceError = null,
                priceError = null,
            )
        }
    }

    /** Dismisses the dialog without changing the list. */
    fun cancelService() = startAddService()

    /**
     * Validates and commits the dialog's service — appends a new one, or replaces the one being
     * edited. Returns true when the dialog should close.
     */
    fun commitService(): Boolean {
        val s = _state.value
        val price = Validators.parseAmount(s.servicePrice)
        val serviceErr = if (s.selectedCategory == null && s.serviceDescription.isBlank()) "Choose a service" else null
        val priceErr = if (price == null || price <= 0) "Enter a valid price" else null
        if (serviceErr != null || priceErr != null) {
            _state.update { it.copy(serviceError = serviceErr, priceError = priceErr) }
            return false
        }
        val snapshot = buildSnapshot(s, price!!)
        _state.update {
            val list = if (s.editingServiceIndex != null)
                s.services.mapIndexed { i, old -> if (i == s.editingServiceIndex) snapshot else old }
            else s.services + snapshot
            it.copy(
                services = list,
                editingServiceIndex = null,
                selectedCategory = null, selectedSub = null,
                serviceDescription = "", servicePrice = "", serviceQuantity = "1",
                serviceError = null, priceError = null,
            )
        }
        return true
    }

    fun removeService(index: Int) = _state.update {
        it.copy(services = it.services.filterIndexed { i, _ -> i != index })
    }
    fun onPaymentMethod(m: PaymentMethod) = _state.update { it.copy(paymentMethod = m) }
    fun onNotes(v: String) = _state.update { it.copy(notes = v) }
    fun onStatus(s: BookingStatus) = _state.update { it.copy(status = s) }

    fun save() {
        val s = _state.value
        val nameErr = Validators.requiredError(s.customerName, "Customer name")
        val phoneErr = Validators.phoneError(s.customerPhone)
        val allServices = s.services
        val total = allServices.sumOf { it.lineTotal }
        val advance = Validators.parseAmount(s.advance) ?: 0.0
        val advanceErr = when {
            s.advance.isNotBlank() && Validators.parseAmount(s.advance) == null -> "Invalid amount"
            total > 0 && advance > total -> "Advance can't exceed total"
            else -> null
        }
        val noServices = allServices.isEmpty()
        if (nameErr != null || phoneErr != null || noServices || advanceErr != null) {
            _state.update {
                it.copy(nameError = nameErr, phoneError = phoneErr, advanceError = advanceErr,
                    error = if (noServices) "Add at least one service." else it.error)
            }
            return
        }
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            // Dedupe / create the customer by phone.
            val customerId = when (val r = customerRepo.ensureCustomer(s.customerName.trim(), s.customerPhone.trim())) {
                is Resource.Success -> r.data
                is Resource.Error -> { _state.update { it.copy(saving = false, error = r.message) }; return@launch }
                else -> ""
            }

            if (s.editingId != null) {
                val existing = bookingRepo.getBooking(s.editingId)
                val updated = (existing ?: Booking(id = s.editingId)).copy(
                    id = s.editingId,
                    customerId = customerId,
                    customerName = s.customerName.trim(),
                    customerPhone = s.customerPhone.trim(),
                    customerAddress = s.customerAddress.trim(),
                    bookingDate = s.bookingDate,
                    bookingTimeMinutes = s.bookingTimeMinutes,
                    serviceSnapshot = allServices.first(),
                    services = allServices,
                    totalPrice = total,
                    status = s.status,
                    notes = s.notes.trim(),
                )
                finish(bookingRepo.updateBooking(updated).toUnitResource(), s.editingId, updated, isNew = false)
            } else {
                val booking = Booking(
                    customerId = customerId,
                    customerName = s.customerName.trim(),
                    customerPhone = s.customerPhone.trim(),
                    customerAddress = s.customerAddress.trim(),
                    bookingDate = s.bookingDate,
                    bookingTimeMinutes = s.bookingTimeMinutes,
                    serviceSnapshot = allServices.first(),
                    services = allServices,
                    totalPrice = total,
                    status = s.status,
                    notes = s.notes.trim(),
                )
                when (val r = bookingRepo.createBooking(booking, advance, s.paymentMethod, s.bookingDate)) {
                    is Resource.Success -> {
                        notificationRepo.add(
                            title = "New booking added",
                            message = "${booking.customerName} • ${booking.serviceLabel} on ${formatDate(booking.bookingDate)}",
                            type = NotificationType.NEW_BOOKING,
                            bookingId = r.data,
                        )
                        reminderScheduler.schedule(booking.copy(id = r.data))
                        _state.update { it.copy(saving = false, saved = true) }
                    }
                    is Resource.Error -> _state.update { it.copy(saving = false, error = r.message) }
                    else -> Unit
                }
            }
        }
    }

    private fun buildSnapshot(s: BookingFormState, price: Double): ServiceSnapshot {
        val cat = s.selectedCategory
        val sub = s.selectedSub
        return ServiceSnapshot(
            categoryId = cat?.id ?: "",
            categoryName = cat?.categoryName ?: "Custom service",
            subcategoryId = sub?.id ?: "",
            subcategoryName = sub?.name ?: "",
            description = s.serviceDescription.trim(),
            price = price,
            quantity = s.serviceQuantity.toIntOrNull()?.coerceAtLeast(1) ?: 1,
        )
    }

    private fun finish(r: Resource<Unit>, id: String, booking: Booking, isNew: Boolean) {
        viewModelScope.launch {
            when (r) {
                is Resource.Success -> {
                    reminderScheduler.schedule(booking.copy(id = id))
                    _state.update { it.copy(saving = false, saved = true) }
                }
                is Resource.Error -> _state.update { it.copy(saving = false, error = r.message) }
                else -> Unit
            }
        }
    }
}

private fun String.sanitizeAmount(): String = filter { it.isDigit() || it == '.' }
private fun Resource<Unit>.toUnitResource(): Resource<Unit> = this
