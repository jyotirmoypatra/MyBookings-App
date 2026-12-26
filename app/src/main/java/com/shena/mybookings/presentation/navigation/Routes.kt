package com.shena.mybookings.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DesignServices
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

object Routes {
    // Auth / onboarding (outer graph)
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot"
    const val BUSINESS_SETUP = "business_setup"
    const val MAIN = "main"

    // Main (inner graph)
    const val DASHBOARD = "dashboard"
    const val BOOKINGS = "bookings"
    const val CALENDAR = "calendar"
    const val SERVICES = "services"
    const val EARNINGS = "earnings"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val CHANGE_PASSWORD = "change_password"
    const val NOTIFICATION_SETTINGS = "notification_settings"

    const val BOOKING_ADD = "booking_add"
    const val BOOKING_EDIT = "booking_edit" // booking_edit/{bookingId}
    const val BOOKING_DETAIL = "booking_detail" // booking_detail/{bookingId}
    const val INVOICE = "invoice" // invoice/{bookingId}

    fun bookingsView(view: String) = "$BOOKINGS?view=$view"
    fun bookingEdit(id: String) = "$BOOKING_EDIT/$id"
    fun bookingDetail(id: String) = "$BOOKING_DETAIL/$id"
    fun invoice(id: String) = "$INVOICE/$id"
}

/** A destination shown in the navigation drawer. */
data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

val drawerDestinations = listOf(
    DrawerDestination(Routes.DASHBOARD, "Dashboard", Icons.Default.GridView),
    DrawerDestination(Routes.BOOKINGS, "Bookings", Icons.AutoMirrored.Filled.ListAlt),
    DrawerDestination(Routes.CALENDAR, "Calendar", Icons.Default.CalendarMonth),
    DrawerDestination(Routes.SERVICES, "Manage Services", Icons.Default.DesignServices),
    DrawerDestination(Routes.EARNINGS, "Earnings", Icons.Default.Payments),
    DrawerDestination(Routes.PROFILE, "My Profile", Icons.Default.Person),
    DrawerDestination(Routes.CHANGE_PASSWORD, "Change Password", Icons.Default.Lock),
    DrawerDestination(Routes.NOTIFICATION_SETTINGS, "Reminder & Notification Settings", Icons.Default.Notifications),
)

/** Primary destinations that show the bottom navigation bar. */
val bottomBarDestinations = listOf(
    DrawerDestination(Routes.DASHBOARD, "Home", Icons.Default.GridView),
    DrawerDestination(Routes.BOOKINGS, "Bookings", Icons.AutoMirrored.Filled.ListAlt),
    DrawerDestination(Routes.CALENDAR, "Calendar", Icons.Default.CalendarMonth),
    DrawerDestination(Routes.EARNINGS, "Earnings", Icons.Default.Payments),
)

val logoutIcon: ImageVector = Icons.AutoMirrored.Filled.Logout
