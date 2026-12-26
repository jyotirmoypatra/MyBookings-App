package com.shena.mybookings.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.shena.mybookings.presentation.bookings.BookingDetailScreen
import com.shena.mybookings.presentation.bookings.BookingFormScreen
import com.shena.mybookings.presentation.bookings.BookingsScreen
import com.shena.mybookings.presentation.calendar.CalendarScreen
import com.shena.mybookings.presentation.dashboard.DashboardScreen
import com.shena.mybookings.presentation.earnings.EarningsScreen
import com.shena.mybookings.presentation.invoice.InvoiceScreen
import com.shena.mybookings.presentation.notifications.NotificationsScreen
import com.shena.mybookings.presentation.profile.ChangePasswordScreen
import com.shena.mybookings.presentation.profile.NotificationSettingsScreen
import com.shena.mybookings.presentation.profile.ProfileScreen
import com.shena.mybookings.presentation.services.ServicesScreen

@Composable
fun MainNavGraph(nav: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = nav,
        startDestination = Routes.DASHBOARD,
        modifier = modifier,
    ) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onAddBooking = { nav.navigate(Routes.BOOKING_ADD) },
                onViewCalendar = { nav.navigate(Routes.CALENDAR) },
                onViewEarnings = { nav.navigate(Routes.EARNINGS) },
                onOpenBooking = { nav.navigate(Routes.bookingDetail(it)) },
                onOpenBookings = { view ->
                    nav.navigate(Routes.bookingsView(view)) {
                        popUpTo(Routes.DASHBOARD)
                        launchSingleTop = true
                    }
                },
                onCompleteProfile = { nav.navigate(Routes.PROFILE) },
            )
        }
        composable(Routes.CALENDAR) {
            CalendarScreen(onOpen = { nav.navigate(Routes.bookingDetail(it)) })
        }
        composable(
            "${Routes.BOOKINGS}?view={view}",
            arguments = listOf(navArgument("view") { type = NavType.StringType; defaultValue = "ALL" }),
        ) {
            BookingsScreen(
                onAdd = { nav.navigate(Routes.BOOKING_ADD) },
                onOpen = { nav.navigate(Routes.bookingDetail(it)) },
            )
        }
        composable(Routes.SERVICES) { ServicesScreen() }
        composable(Routes.EARNINGS) { EarningsScreen() }
        composable(Routes.NOTIFICATIONS) { NotificationsScreen() }
        composable(Routes.PROFILE) { ProfileScreen() }
        composable(Routes.CHANGE_PASSWORD) { ChangePasswordScreen() }
        composable(Routes.NOTIFICATION_SETTINGS) { NotificationSettingsScreen() }

        composable(Routes.BOOKING_ADD) {
            BookingFormScreen(onSaved = { nav.navigateUp() })
        }
        composable(
            "${Routes.BOOKING_EDIT}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
        ) { BookingFormScreen(onSaved = { nav.navigateUp() }) }
        composable(
            "${Routes.BOOKING_DETAIL}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
        ) {
            BookingDetailScreen(
                onEdit = { nav.navigate(Routes.bookingEdit(it)) },
                onInvoice = { nav.navigate(Routes.invoice(it)) },
                onBack = { nav.navigateUp() },
            )
        }
        composable(
            "${Routes.INVOICE}/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType }),
        ) { InvoiceScreen() }
    }
}

@Composable
private fun Placeholder(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
