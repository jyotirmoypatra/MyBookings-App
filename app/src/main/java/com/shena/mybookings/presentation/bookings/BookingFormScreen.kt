package com.shena.mybookings.presentation.bookings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.presentation.components.AppDropdownField
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.DateField
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.PhoneField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.presentation.components.SectionHeader
import com.shena.mybookings.presentation.components.TimeField
import com.shena.mybookings.util.currencySymbol
import com.shena.mybookings.util.formatMoney

@Composable
fun BookingFormScreen(onSaved: () -> Unit, vm: BookingFormViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val currency = LocalCurrencyCode.current
    androidx.compose.runtime.LaunchedEffect(s.saved) { if (s.saved) onSaved() }

    val activeCategories = categories.filter { it.isActive }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        SectionHeader("Customer")
        Spacer(Modifier.height(10.dp))
        AppTextField(s.customerName, vm::onName, "Customer name", error = s.nameError,
            leadingIcon = Icons.Default.Person)
        Spacer(Modifier.height(12.dp))
        PhoneField(s.customerPhone, vm::onPhone, "Phone number", error = s.phoneError,
            leadingIcon = Icons.Default.Call)
        Spacer(Modifier.height(12.dp))
        AppTextField(s.customerAddress, vm::onCustomerAddress, "Address (optional)",
            leadingIcon = Icons.Default.LocationOn, singleLine = false, minLines = 2)

        Spacer(Modifier.height(20.dp))
        SectionHeader("Services")
        Spacer(Modifier.height(10.dp))
        if (activeCategories.isEmpty() && s.editingId == null) {
            Text(
                "Tip: add your services in Manage Services for quick selection. You can still type a service description below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        // Services already added to this booking.
        s.services.forEachIndexed { index, svc ->
            AddedServiceRow(
                title = svc.subcategoryName.ifBlank { svc.categoryName }.ifBlank { "Service" },
                subtitle = when {
                    svc.subcategoryName.isNotBlank() && svc.categoryName.isNotBlank() -> svc.categoryName
                    svc.description.isNotBlank() -> svc.description
                    else -> null
                },
                price = formatMoney(svc.price, currency),
                onEdit = { vm.editService(index) },
                onRemove = { vm.removeService(index) },
            )
            Spacer(Modifier.height(8.dp))
        }
        if (s.services.isNotEmpty()) {
            Text(
                "Tap a service to edit its category or price.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        // Add-a-service row.
        AppDropdownField(
            label = "Category",
            selected = s.selectedCategory,
            options = activeCategories,
            optionLabel = { it.categoryName },
            onSelected = vm::onCategory,
            error = s.serviceError,
            enabled = activeCategories.isNotEmpty(),
        )
        Spacer(Modifier.height(12.dp))
        AppDropdownField(
            label = "Subcategory",
            selected = s.selectedSub,
            options = s.selectedCategory?.activeSubcategories ?: emptyList(),
            optionLabel = { it.name },
            onSelected = vm::onSub,
            enabled = s.selectedCategory?.activeSubcategories?.isNotEmpty() == true,
        )
        Spacer(Modifier.height(12.dp))
        AppTextField(s.servicePrice, vm::onServicePrice, "Price (${currencySymbol(currency)})",
            error = s.priceError, keyboardType = KeyboardType.Decimal)
        Spacer(Modifier.height(12.dp))
        AppTextField(s.serviceDescription, vm::onServiceDescription, "Service description (optional)",
            singleLine = false, minLines = 2)
        Spacer(Modifier.height(10.dp))
        SecondaryButton("+ Add service", onClick = vm::addService, modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(20.dp))
        SectionHeader("Schedule")
        Spacer(Modifier.height(10.dp))
        DateField("Booking date", s.bookingDate, vm::onDate)
        Spacer(Modifier.height(12.dp))
        TimeField("Booking time", s.bookingTimeMinutes, vm::onTime)

        Spacer(Modifier.height(20.dp))
        SectionHeader("Pricing")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total", style = MaterialTheme.typography.titleMedium)
            Text(formatMoney(s.services.sumOf { it.price }, currency),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (s.editingId == null) {
            Spacer(Modifier.height(12.dp))
            AppTextField(s.advance, vm::onAdvance, "Advance payment (optional)",
                error = s.advanceError, keyboardType = KeyboardType.Decimal)
            Spacer(Modifier.height(12.dp))
            AppDropdownField(
                label = "Payment method",
                selected = s.paymentMethod,
                options = PaymentMethod.entries,
                optionLabel = { it.label },
                onSelected = vm::onPaymentMethod,
            )
        }

        Spacer(Modifier.height(20.dp))
        SectionHeader("Details")
        Spacer(Modifier.height(10.dp))
        AppTextField(s.specialInstructions, vm::onInstructions, "Special instructions (optional)",
            singleLine = false, minLines = 2)
        Spacer(Modifier.height(12.dp))
        AppTextField(s.notes, vm::onNotes, "Notes (optional)", singleLine = false, minLines = 2)

        Spacer(Modifier.height(16.dp))
        Text("Status", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(BookingStatus.PENDING, BookingStatus.CONFIRMED).forEach { st ->
                FilterChip(
                    selected = s.status == st,
                    onClick = { vm.onStatus(st) },
                    label = { Text(st.label) },
                )
            }
        }

        if (s.error != null) {
            Text(s.error!!, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp))
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            if (s.editingId == null) "Save Booking" else "Update Booking",
            onClick = vm::save, loading = s.saving, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun AddedServiceRow(
    title: String,
    subtitle: String?,
    price: String,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Tap the service (not the remove icon) to pull it back into the editor.
        Row(
            Modifier.weight(1f).clickable(onClick = onEdit).padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(price, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        }
        IconButton(onClick = onRemove) { Icon(Icons.Default.Close, contentDescription = "Remove service") }
    }
}
