package com.shena.mybookings.presentation.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.presentation.components.AppDropdownField
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.Avatar
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.PasswordField
import com.shena.mybookings.presentation.components.PhoneField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.presentation.components.SectionHeader
import com.shena.mybookings.util.CURRENCY_SYMBOLS
import com.shena.mybookings.util.currencySymbol
import com.shena.mybookings.util.readImageBytes

@Composable
fun ProfileScreen(vm: ProfileViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Pull the latest profile from Firebase each time this screen is opened.
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.refresh() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) context.readImageBytes(uri)?.let(vm::uploadPhoto)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) context.readImageBytes(uri)?.let(vm::uploadLogo)
    }
    androidx.compose.runtime.LaunchedEffect(s.message) {
        s.message?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    if (s.loading) { LoadingBox(); return }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Avatar(name = s.artistName.ifBlank { "A" }, imageUrl = s.profilePhoto, size = 96.dp)
                    if (s.uploading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
                TextButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Change photo")
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        SectionCard {
            SectionHeader("My details")
            Spacer(Modifier.height(10.dp))
            AppTextField(s.artistName, vm::onArtistName, "Artist name", leadingIcon = Icons.Default.Person)
            Spacer(Modifier.height(12.dp))
            AppTextField(s.email, vm::onEmail, "Email", leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email)
            Spacer(Modifier.height(12.dp))
            PhoneField(s.phone, vm::onPhone, "Phone", leadingIcon = Icons.Default.Call)
        }

        Spacer(Modifier.height(14.dp))
        SectionCard {
            SectionHeader("Business details")
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Avatar(name = s.businessName.ifBlank { "B" }, imageUrl = s.businessLogo, size = 84.dp)
                        if (s.uploadingLogo) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    TextButton(onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Business logo")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            AppTextField(s.businessName, vm::onBusinessName, "Business name", leadingIcon = Icons.Default.Storefront)
            Spacer(Modifier.height(12.dp))
            PhoneField(s.businessPhone, vm::onBusinessPhone, "Business phone", leadingIcon = Icons.Default.Call)
            Spacer(Modifier.height(12.dp))
            AppTextField(s.businessAddress, vm::onBusinessAddress, "Business address",
                leadingIcon = Icons.Default.LocationOn, singleLine = false, minLines = 2)
            Spacer(Modifier.height(12.dp))
            AppDropdownField(
                label = "Currency",
                selected = s.currency,
                options = CURRENCY_SYMBOLS.keys.toList(),
                optionLabel = { "$it  (${currencySymbol(it)})" },
                onSelected = vm::onCurrency,
            )
        }

        Spacer(Modifier.height(16.dp))
        PrimaryButton("Save Profile", onClick = vm::saveProfile, loading = s.saving,
            modifier = Modifier.fillMaxWidth())

        Spacer(Modifier.height(14.dp))
        SectionCard {
            SectionHeader("Reminders & notifications")
            Spacer(Modifier.height(6.dp))
            ToggleRow("Enable notifications", s.notificationsEnabled, vm::setNotificationsEnabled)
            ToggleRow("Remind one day before", s.remindOneDay, vm::setRemindOneDay, enabled = s.notificationsEnabled)
            ToggleRow("Remind two hours before", s.remindTwoHours, vm::setRemindTwoHours, enabled = s.notificationsEnabled)
        }

        Spacer(Modifier.height(14.dp))
        ChangePasswordCard(onChange = vm::changePassword)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ChangePasswordCard(onChange: (String) -> Unit) {
    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var confirmError by remember { mutableStateOf<String?>(null) }
    SectionCard {
        SectionHeader("Change password")
        Spacer(Modifier.height(10.dp))
        PasswordField(pass, { pass = it }, "New password")
        Spacer(Modifier.height(12.dp))
        PasswordField(confirm, { confirm = it; confirmError = null }, "Confirm new password", error = confirmError)
        Spacer(Modifier.height(16.dp))
        SecondaryButton("Update Password", onClick = {
            if (pass != confirm) { confirmError = "Passwords do not match"; return@SecondaryButton }
            onChange(pass)
            pass = ""; confirm = ""
        }, modifier = Modifier.fillMaxWidth())
    }
}
