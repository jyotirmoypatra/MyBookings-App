package com.shena.mybookings

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import com.google.firebase.messaging.FirebaseMessaging
import com.shena.mybookings.data.repository.AuthRepository
import com.shena.mybookings.data.repository.UserRepository
import com.shena.mybookings.presentation.navigation.RootNavHost
import com.shena.mybookings.ui.theme.ArtistryBookTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var authRepo: AuthRepository
    @Inject lateinit var userRepo: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArtistryBookTheme {
                Surface(
                    // imePadding() lifts content above the on-screen keyboard. With edge-to-edge
                    // the system no longer resizes the window for the IME, so we handle it here;
                    // scrollable screens then bring the focused field into view automatically.
                    modifier = Modifier.fillMaxSize().imePadding(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val focusManager = LocalFocusManager.current
                    // Tapping any empty area clears field focus, which dismisses the keyboard.
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTapGestures(onTap = { focusManager.clearFocus() })
                        },
                    ) {
                        NotificationPermissionEffect()
                        FcmTokenEffect(authRepo, userRepo)
                        RootNavHost(authRepo)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionEffect() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* result handled by the OS; app degrades gracefully if denied */ }
    LaunchedEffect(Unit) {
        launcher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable
private fun FcmTokenEffect(authRepo: AuthRepository, userRepo: UserRepository) {
    val uid = authRepo.currentUid
    LaunchedEffect(uid) {
        if (uid != null) {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                userRepo.updateFcmToken(token)
            }
        }
    }
}
