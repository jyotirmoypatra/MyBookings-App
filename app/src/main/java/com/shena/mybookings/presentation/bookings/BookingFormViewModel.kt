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
    val services: List<ServiceSnapshot> = emptyList(),
    val bookingDate: Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    val bookingTimeMinutes: Int = 600,
    val advance: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val specialInstructions: String = "",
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
                    specialInstructions = b.specialInstructions,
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
        it.copy(selectedCategory = c, selectedSub = null, serviceError = null)
    }
    fun onSub(s: SubCategory) = _state.update {
        it.copy(
            selectedSub = s,
            serviceError = null,
            servicePrice = if (it.servicePrice.isBlank() && s.defaultPrice > 0) s.defaultPrice.toLong().toString() else it.servicePrice,
            serviceDescription = it.serviceDescription.ifBlank { s.description },
        )
    }
    fun onServiceDescription(v: String) = _state.update { it.copy(serviceDescription = v) }
    fun onDate(v: Long) = _state.update { it.copy(bookingDate = v) }
    fun onTime(v: Int) = _state.update { it.copy(bookingTimeMinutes = v) }
    fun onServicePrice(v: String) = _state.update { it.copy(servicePrice = v.sanitizeAmount(), priceError = null) }
    fun onAdvance(v: String) = _state.update { it.copy(advance = v.sanitizeAmount(), advanceError = null) }

    /** Adds the currently selected service (category/subcategory + price) to the booking's list. */
    fun addService() {
        val s = _state.value
        val price = Validators.parseAmount(s.servicePrice)
        val serviceErr = if (s.selectedCategory == null && s.serviceDescription.isBlank()) "Choose a service" else null
        val priceErr = if (price == null || price <= 0) "Enter a valid price" else null
        if (serviceErr != null || priceErr != null) {
            _state.update { it.copy(serviceError = serviceErr, priceError = priceErr) }
            return
        }
        val snapshot = buildSnapshot(s, price!!)
        _state.update {
            it.copy(
                services = it.services + snapshot,
                selectedCategory = null,
                selectedSub = null,
                serviceDescription = "",
                servicePrice = "",
                serviceError = null,
                priceError = null,
            )
        }
    }

    fun removeService(index: Int) = _state.update {
        it.copy(services = it.services.filterIndexed { i, _ -> i != index })
    }

    /** Pulls an already-added service back into the editor so its category/price can be changed. */
    fun editService(index: Int) {
        val svc = _state.value.services.getOrNull(index) ?: return
        val cat = categories.value.firstOrNull { it.id == svc.categoryId }
        val sub = cat?.subcategories?.firstOrNull { it.id == svc.subcategoryId }
        _state.update {
            it.copy(
                services = it.services.filterIndexed { i, _ -> i != index },
                selectedCategory = cat,
                selectedSub = sub,
                serviceDescription = svc.description,
                servicePrice = if (svc.price > 0) svc.price.toLong().toString() else "",
                serviceError = null,
                priceError = null,
            )
        }
    }
    fun onPaymentMethod(m: PaymentMethod) = _state.update { it.copy(paymentMethod = m) }
    fun onInstructions(v: String) = _state.update { it.copy(specialInstructions = v) }
    fun onNotes(v: String) = _state.update { it.copy(notes = v) }
    fun onStatus(s: BookingStatus) = _state.update { it.copy(status = s) }

    fun save() {
        val s = _state.value
        val nameErr = Validators.requiredError(s.customerName, "Customer name")
        val phoneErr = Validators.phoneError(s.customerPhone)
        // Include a service that was filled in the add-row but not yet tapped "Add".
        val pending = run {
            val p = Validators.parseAmount(s.servicePrice)
            if ((s.selectedCategory != null || s.serviceDescription.isNotBlank()) && p != null && p > 0)
                buildSnapshot(s, p) else null
        }
        val allServices = s.services + listOfNotNull(pending)
        val serviceErr = if (allServices.isEmpty()) "Add at least one service" else null
        val total = allServices.sumOf { it.price }
        val advance = Validators.parseAmount(s.advance) ?: 0.0
        val advanceErr = when {
            s.advance.isNotBlank() && Validators.parseAmount(s.advance) == null -> "Invalid amount"
            total > 0 && advance > total -> "Advance can't exceed total"
            else -> null
        }
        if (nameErr != null || phoneErr != null || serviceErr != null || advanceErr != null) {
            _state.update {
                it.copy(nameError = nameErr, phoneError = phoneErr,
                    serviceError = serviceErr, advanceError = advanceErr)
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
                    specialInstructions = s.specialInstructions.trim(),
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
                    specialInstructions = s.specialInstructions.trim(),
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
