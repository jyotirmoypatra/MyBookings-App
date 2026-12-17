package com.shena.mybookings.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shena.mybookings.data.repository.AuthRepository
import com.shena.mybookings.presentation.auth.ForgotPasswordScreen
import com.shena.mybookings.presentation.auth.LoginScreen
import com.shena.mybookings.presentation.auth.RegisterScreen
import com.shena.mybookings.presentation.auth.WelcomeScreen
import com.shena.mybookings.presentation.settings.BusinessSetupScreen

/**
 * Top-level navigation: auth + onboarding routes, plus the [MainScaffold] host.
 * Start destination is chosen from the persisted Firebase auth state.
 */
@Composable
fun RootNavHost(authRepo: AuthRepository) {
    val nav = rememberNavController()
    val start = if (authRepo.currentUser != null) Routes.MAIN else Routes.WELCOME

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onCreateAccount = { nav.navigate(Routes.REGISTER) },
                onLogin = { nav.navigate(Routes.LOGIN) },
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onSuccess = {
                    nav.navigate(Routes.MAIN) { popUpTo(Routes.WELCOME) { inclusive = true } }
                },
                onRegister = { nav.navigate(Routes.REGISTER) },
                onForgot = { nav.navigate(Routes.FORGOT) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onSuccess = {
                    nav.navigate(Routes.BUSINESS_SETUP) { popUpTo(Routes.WELCOME) { inclusive = true } }
                },
                onBackToLogin = { nav.navigate(Routes.LOGIN) { popUpTo(Routes.WELCOME) } },
            )
        }
        composable(Routes.FORGOT) {
            ForgotPasswordScreen(onBack = { nav.navigateUp() })
        }
        composable(Routes.BUSINESS_SETUP) {
            BusinessSetupScreen(
                onDone = {
                    nav.navigate(Routes.MAIN) { popUpTo(Routes.BUSINESS_SETUP) { inclusive = true } }
                },
            )
        }
        composable(Routes.MAIN) {
            MainScaffold(
                onLoggedOut = {
                    nav.navigate(Routes.WELCOME) { popUpTo(Routes.MAIN) { inclusive = true } }
                },
            )
        }
    }
}
