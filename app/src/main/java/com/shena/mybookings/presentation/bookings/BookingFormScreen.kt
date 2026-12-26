package com.shena.mybookings.presentation.bookings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.data.model.PaymentMethod
import com.shena.mybookings.data.model.ServiceCategory
import com.shena.mybookings.presentation.components.AppDropdownField
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.DateField
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.presentation.components.PhoneField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.presentation.components.SectionCard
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
    var showServiceDialog by remember { mutableStateOf(false) }

    // Pick a phone number from the device contacts and drop it into the phone field.
    val context = LocalContext.current
    val contactPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact(),
    ) { uri -> uri?.let { readContactPhone(context, it)?.let(vm::onPhone) } }
    val contactPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) contactPicker.launch(null)
        else Toast.makeText(context, "Contacts permission is needed to pick a number", Toast.LENGTH_SHORT).show()
    }
    val pickContact = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            contactPicker.launch(null)
        } else {
            contactPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    if (showServiceDialog) {
        ServiceDialog(
            s = s,
            vm = vm,
            currency = currency,
            activeCategories = activeCategories,
            onDismiss = { vm.cancelService(); showServiceDialog = false },
            onConfirm = { if (vm.commitService()) showServiceDialog = false },
        )
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // ---------- Customer ----------
        SectionCard {
            SectionHeader("Customer")
            Spacer(Modifier.height(12.dp))
            AppTextField(s.customerName, vm::onName, "Customer name", error = s.nameError,
                leadingIcon = Icons.Default.Person)
            Spacer(Modifier.height(12.dp))
            PhoneField(s.customerPhone, vm::onPhone, "Phone number", error = s.phoneError,
                leadingIcon = Icons.Default.Call, onPickContact = pickContact)
            Spacer(Modifier.height(12.dp))
            AppTextField(s.customerAddress, vm::onCustomerAddress, "Address (optional)",
                leadingIcon = Icons.Default.LocationOn, singleLine = false, minLines = 2)
        }

        // ---------- Services ----------
        SectionCard {
            SectionHeader("Services")
            Spacer(Modifier.height(10.dp))

            if (s.services.isEmpty()) {
                Text(
                    "No services added yet. Tap \"Add service\" below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                s.services.forEachIndexed { index, svc ->
                    AddedServiceRow(
                        index = index + 1,
                        title = svc.subcategoryName.ifBlank { svc.categoryName }.ifBlank { "Service" },
                        subtitle = when {
                            svc.subcategoryName.isNotBlank() && svc.categoryName.isNotBlank() -> svc.categoryName
                            svc.description.isNotBlank() -> svc.description
                            else -> null
                        },
                        qtyLine = if (svc.qty > 1) "${svc.qty} × ${formatMoney(svc.price, currency)}" else null,
                        price = formatMoney(svc.lineTotal, currency),
                        onEdit = { vm.editService(index); showServiceDialog = true },
                        onRemove = { vm.removeService(index) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            SecondaryButton(
                "Add service",
                onClick = { vm.startAddService(); showServiceDialog = true },
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ---------- Schedule ----------
        SectionCard {
            SectionHeader("Schedule")
            Spacer(Modifier.height(12.dp))
            DateField("Booking date", s.bookingDate, vm::onDate)
            Spacer(Modifier.height(12.dp))
            TimeField("Booking time", s.bookingTimeMinutes, vm::onTime)
        }

        // ---------- Pricing ----------
        SectionCard {
            SectionHeader("Pricing")
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Text(
                    formatMoney(s.services.sumOf { it.lineTotal }, currency),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (s.editingId == null) {
                Spacer(Modifier.height(14.dp))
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
        }

        // ---------- Status ----------
        SectionCard {
            SectionHeader("Status")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(BookingStatus.PENDING, BookingStatus.CONFIRMED).forEach { st ->
                    FilterChip(
                        selected = s.status == st,
                        onClick = { vm.onStatus(st) },
                        label = { Text(st.label) },
                    )
                }
            }
        }

        // ---------- Details ----------
        SectionCard {
            SectionHeader("Details")
            Spacer(Modifier.height(12.dp))
            AppTextField(s.notes, vm::onNotes, "Notes (optional)", singleLine = false, minLines = 3)
        }

        if (s.error != null) {
            Text(s.error!!, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
        }
        PrimaryButton(
            if (s.editingId == null) "Save Booking" else "Update Booking",
            onClick = vm::save, loading = s.saving, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }

    // Dim the form and show a centered loader while the booking is being saved.
    if (s.saving) {
        Box(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center,
        ) {
            LoadingBox(label = if (s.editingId == null) "Saving booking…" else "Updating…")
        }
    }
    }
}

@Composable
private fun ServiceDialog(
    s: BookingFormState,
    vm: BookingFormViewModel,
    currency: String,
    activeCategories: List<ServiceCategory>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val editing = s.editingServiceIndex != null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing) "Edit service" else "Add service") },
        text = {
            Column {
                AppDropdownField(
                    label = "Category",
                    selected = s.selectedCategory,
                    options = activeCategories,
                    optionLabel = { it.categoryName },
                    onSelected = vm::onCategory,
                    error = s.serviceError,
                    enabled = activeCategories.isNotEmpty(),
                )
                Spacer(Modifier.height(10.dp))
                AppDropdownField(
                    label = "Subcategory",
                    selected = s.selectedSub,
                    options = s.selectedCategory?.activeSubcategories ?: emptyList(),
                    optionLabel = { it.name },
                    onSelected = vm::onSub,
                    enabled = s.selectedCategory?.activeSubcategories?.isNotEmpty() == true,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(s.servicePrice, vm::onServicePrice, "Price (${currencySymbol(currency)})",
                        error = s.priceError, keyboardType = KeyboardType.Decimal, modifier = Modifier.weight(1.6f))
                    AppTextField(s.serviceQuantity, vm::onServiceQuantity, "Qty",
                        keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                AppTextField(s.serviceDescription, vm::onServiceDescription, "Description (optional)",
                    singleLine = false, minLines = 2)
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(if (editing) "Save" else "Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddedServiceRow(
    index: Int,
    title: String,
    subtitle: String?,
    qtyLine: String?,
    price: String,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text("$index", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(10.dp))
        // Name + category + quantity breakdown, each on its own line so nothing overlaps.
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!qtyLine.isNullOrBlank()) {
                Text(qtyLine, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(price, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
        IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Default.Edit, contentDescription = "Edit service",
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Default.Delete, contentDescription = "Remove service",
                tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Reads the first phone number of the picked contact and returns the last 10 digits
 * (so a leading country code like +91 is dropped). Requires READ_CONTACTS.
 */
private fun readContactPhone(context: Context, contactUri: Uri): String? {
    val cr = context.contentResolver
    cr.query(
        contactUri,
        arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.HAS_PHONE_NUMBER),
        null, null, null,
    )?.use { c ->
        if (c.moveToFirst() && c.getInt(1) > 0) {
            val id = c.getString(0)
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(id), null,
            )?.use { p ->
                if (p.moveToFirst()) {
                    val digits = (p.getString(0) ?: "").filter { it.isDigit() }
                    return if (digits.length > 10) digits.takeLast(10) else digits
                }
            }
        }
    }
    return null
}
