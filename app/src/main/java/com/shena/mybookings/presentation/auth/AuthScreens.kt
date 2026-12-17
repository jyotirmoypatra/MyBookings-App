package com.shena.mybookings.presentation.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.presentation.components.AppTextField
import com.shena.mybookings.presentation.components.EmptyState
import com.shena.mybookings.presentation.components.PasswordField
import com.shena.mybookings.presentation.components.PrimaryButton
import com.shena.mybookings.presentation.components.SecondaryButton
import com.shena.mybookings.util.AppDefaults
import androidx.compose.ui.text.input.KeyboardType

@Composable
private fun BrandMark(subtitle: Boolean = true) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Spa,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            )
        }
        Text(
            AppDefaults.BRAND_NAME,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 14.dp),
        )
        if (subtitle) {
            Text(
                AppDefaults.TAGLINE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
fun WelcomeScreen(onCreateAccount: () -> Unit, onLogin: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(40.dp))
        BrandMark()
        Spacer(Modifier.height(56.dp))
        PrimaryButton("Create Your Account", onClick = onCreateAccount, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        SecondaryButton("Already Have an Account? Login", onClick = onLogin, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onRegister: () -> Unit,
    onForgot: () -> Unit,
    vm: AuthViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(s.success) { if (s.success) onSuccess() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(48.dp))
        BrandMark(subtitle = false)
        Spacer(Modifier.height(8.dp))
        Text("Welcome back", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(28.dp))
        AppTextField(s.email, vm::onEmail, "Email", error = s.emailError,
            leadingIcon = Icons.Default.Email, keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        PasswordField(s.password, vm::onPassword, "Password", error = s.passwordError,
            leadingIcon = Icons.Default.Lock)
        if (s.error != null) ErrorText(s.error!!)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onForgot) { Text("Forgot password?") }
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Login", onClick = vm::login, loading = s.loading, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onRegister) { Text("New here? Create an account") }
    }
}

@Composable
fun RegisterScreen(
    onSuccess: () -> Unit,
    onBackToLogin: () -> Unit,
    vm: AuthViewModel = hiltViewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(s.success) { if (s.success) onSuccess() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))
        BrandMark(subtitle = false)
        Spacer(Modifier.height(8.dp))
        Text("Create your account", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))
        AppTextField(s.email, vm::onEmail, "Email", error = s.emailError,
            leadingIcon = Icons.Default.Email, keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        PasswordField(s.password, vm::onPassword, "Password", error = s.passwordError,
            leadingIcon = Icons.Default.Lock)
        Spacer(Modifier.height(12.dp))
        PasswordField(s.confirm, vm::onConfirm, "Confirm Password", error = s.confirmError,
            leadingIcon = Icons.Default.Lock)
        if (s.error != null) ErrorText(s.error!!)
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Create Account", onClick = vm::register, loading = s.loading, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBackToLogin) { Text("Already have an account? Login") }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(Modifier.fillMaxWidth().padding(8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (s.resetSent) {
                EmptyState(
                    icon = Icons.Default.MarkEmailRead,
                    title = "Check your email",
                    message = "We've sent a password reset link to ${s.email}.",
                    action = { PrimaryButton("Back to Login", onClick = onBack) },
                )
            } else {
                Spacer(Modifier.height(24.dp))
                Text("Reset password", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold)
                Text(
                    "Enter your account email and we'll send you a reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(s.email, vm::onEmail, "Email", error = s.emailError,
                    leadingIcon = Icons.Default.Email, keyboardType = KeyboardType.Email)
                if (s.error != null) ErrorText(s.error!!)
                Spacer(Modifier.height(20.dp))
                PrimaryButton("Send Reset Link", onClick = vm::sendReset, loading = s.loading,
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}
