package com.shena.mybookings.presentation.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.presentation.components.PasswordField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.presentation.components.SectionHeader

@Composable
fun ChangePasswordScreen(vm: ProfileViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(s.message) {
        s.message?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            vm.clearMessage()
        }
    }

    var pass by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var confirmError by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        SectionCard {
            SectionHeader("Change password")
            Spacer(Modifier.height(4.dp))
            Text(
                "Enter a new password for your account.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PasswordField(pass, { pass = it }, "New password")
            Spacer(Modifier.height(12.dp))
            PasswordField(confirm, { confirm = it; confirmError = null }, "Confirm new password", error = confirmError)
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Update Password", onClick = {
                if (pass != confirm) { confirmError = "Passwords do not match"; return@PrimaryButton }
                vm.changePassword(pass)
                pass = ""; confirm = ""
            }, modifier = Modifier.fillMaxWidth())
        }
    }
}
