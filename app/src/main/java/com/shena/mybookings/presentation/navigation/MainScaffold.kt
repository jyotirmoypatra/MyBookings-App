package com.shena.mybookings.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shena.mybookings.data.model.UserProfile
import com.shena.mybookings.presentation.components.Avatar
import com.shena.mybookings.presentation.components.LocalCurrencyCode
import com.shena.mybookings.util.AppDefaults
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(onLoggedOut: () -> Unit, vm: MainViewModel = hiltViewModel()) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val unread by vm.unreadCount.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val baseRoute = currentRoute?.substringBefore("/")?.substringBefore("?")
    val isTopLevel = drawerDestinations.any { it.route == baseRoute }
    val showBottomBar = bottomBarDestinations.any { it.route == baseRoute }

    fun navigateTopLevel(route: String) {
        nav.navigate(route) {
            // Always collapse back to the dashboard root, so a tab (or Home) lands on a single,
            // fresh instance — no stale saved state from a dashboard drill-in.
            popUpTo(Routes.DASHBOARD)
            launchSingleTop = true
        }
    }

    CompositionLocalProvider(LocalCurrencyCode provides (profile?.currency ?: AppDefaults.DEFAULT_CURRENCY)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DrawerContent(
                    profile = profile,
                    currentRoute = baseRoute,
                    onSelect = { route ->
                        scope.launch { drawerState.close() }
                        navigateTopLevel(route)
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        vm.logout()
                        onLoggedOut()
                    },
                )
            },
        ) {
            Scaffold(
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text(titleFor(baseRoute, profile)) },
                        navigationIcon = {
                            if (isTopLevel) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu")
                                }
                            } else {
                                IconButton(onClick = { nav.navigateUp() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        },
                        actions = {
                            // Bell with unread badge, shown on every top-level tab.
                            if (isTopLevel) {
                                IconButton(onClick = {
                                    nav.navigate(Routes.NOTIFICATIONS) { launchSingleTop = true }
                                }) {
                                    BadgedBox(badge = {
                                        if (unread > 0) Badge { Text(if (unread > 99) "99+" else "$unread") }
                                    }) {
                                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                                    }
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    if (showBottomBar) {
                        NavigationBar {
                            bottomBarDestinations.forEach { dest ->
                                NavigationBarItem(
                                    selected = baseRoute == dest.route,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label) },
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                MainNavGraph(nav = nav, modifier = Modifier.padding(padding))
            }
        }
    }
}

private fun titleFor(baseRoute: String?, profile: UserProfile?): String =
    drawerDestinations.firstOrNull { it.route == baseRoute }?.label
        ?: when (baseRoute) {
            Routes.DASHBOARD -> profile?.displayBusinessName ?: AppDefaults.BRAND_NAME
            Routes.NOTIFICATIONS -> "Notifications"
            Routes.BOOKING_ADD -> "New Booking"
            Routes.BOOKING_EDIT -> "Edit Booking"
            Routes.BOOKING_DETAIL -> "Booking Details"
            Routes.INVOICE -> "Invoice"
            Routes.BUSINESS_SETUP -> "Business Profile"
            else -> AppDefaults.BRAND_NAME
        }

@Composable
private fun DrawerContent(
    profile: UserProfile?,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    onLogout: () -> Unit,
) {
    ModalDrawerSheet(modifier = Modifier.fillMaxWidth(0.8f)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(
                    name = profile?.displayBusinessName ?: AppDefaults.BRAND_NAME,
                    imageUrl = profile?.businessLogo,
                    size = 56.dp,
                    fallbackIcon = Icons.Default.Person,
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        profile?.displayBusinessName ?: AppDefaults.BRAND_NAME,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    val artist = profile?.artistName?.takeIf { it.isNotBlank() }
                    if (artist != null) {
                        Text(
                            artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        drawerDestinations.forEach { dest ->
            NavigationDrawerItem(
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(dest.label) },
                selected = currentRoute == dest.route,
                onClick = { onSelect(dest.route) },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        NavigationDrawerItem(
            icon = { Icon(logoutIcon, contentDescription = null) },
            label = { Text("Logout") },
            selected = false,
            onClick = onLogout,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        Spacer(Modifier.height(12.dp))
    }
}
