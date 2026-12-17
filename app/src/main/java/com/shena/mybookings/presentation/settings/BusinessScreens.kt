package com.shena.mybookings.presentation.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.presentation.components.AppDropdownField
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.Avatar
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.PhoneField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.util.CURRENCY_SYMBOLS
import com.shena.mybookings.util.currencySymbol
import com.shena.mybookings.util.readImageBytes

@Composable
private fun BusinessForm(
    s: BusinessUiState,
    vm: BusinessViewModel,
    showArtist: Boolean = true,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) context.readImageBytes(uri)?.let(vm::uploadLogo)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Avatar(name = s.businessName.ifBlank { "B" }, imageUrl = s.businessLogo, size = 92.dp)
            if (s.uploading) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            }
        }
        TextButton(onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }) {
            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  Upload Business Logo")
        }
    }
    Spacer(Modifier.height(8.dp))
    AppTextField(s.businessName, vm::onBusinessName, "Business Name", error = s.nameError,
        leadingIcon = Icons.Default.Storefront)
    if (showArtist) {
        Spacer(Modifier.height(12.dp))
        AppTextField(s.artistName, vm::onArtistName, "Artist Name")
    }
    Spacer(Modifier.height(12.dp))
    PhoneField(s.businessPhone, vm::onPhone, "Business Phone", leadingIcon = Icons.Default.Call)
    Spacer(Modifier.height(12.dp))
    AppTextField(s.businessAddress, vm::onAddress, "Business Address", leadingIcon = Icons.Default.LocationOn,
        singleLine = false, minLines = 2)
    Spacer(Modifier.height(12.dp))
    AppDropdownField(
        label = "Currency",
        selected = s.currency,
        options = CURRENCY_SYMBOLS.keys.toList(),
        optionLabel = { "$it  (${currencySymbol(it)})" },
        onSelected = vm::onCurrency,
    )
    if (s.error != null) {
        Text(s.error!!, color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
    }
}

/** First-run onboarding — skippable. */
@Composable
fun BusinessSetupScreen(onDone: () -> Unit, vm: BusinessViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(s.saved) { if (s.saved) onDone() }

    if (s.loading) { LoadingBox(); return }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Set up your business", style = MaterialTheme.typography.headlineSmall)
        Text(
            "This personalises your dashboard and invoices. You can skip and do it later.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp),
        )
        BusinessForm(s, vm)
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Save & Continue", onClick = vm::save, loading = s.saving,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Skip for Now") }
        Spacer(Modifier.height(24.dp))
    }
}
