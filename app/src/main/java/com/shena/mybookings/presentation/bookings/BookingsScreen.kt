package com.shena.mybookings.presentation.bookings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.presentation.components.EmptyState
import com.shena.mybookings.presentation.components.LoadingBox
import com.shena.mybookings.presentation.components.PullRefresh

@Composable
fun BookingsScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    vm: BookingsViewModel = hiltViewModel(),
) {
    val ui by vm.bookings.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = vm::setQuery,
                placeholder = { Text("Search bookings") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(16.dp, 12.dp, 16.dp, 4.dp),
            )
            if (filter.view != BookingView.ALL) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = { vm.setView(BookingView.ALL) },
                        label = { Text(filter.view.label) },
                        trailingIcon = {
                            Icon(Icons.Default.Close, contentDescription = "Clear filter",
                                modifier = Modifier.size(18.dp))
                        },
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filter.status == null && filter.view == BookingView.ALL,
                    onClick = { vm.setStatus(null) },
                    label = { Text("All") },
                )
                BookingStatus.entries.forEach { st ->
                    FilterChip(
                        selected = filter.status == st,
                        onClick = { vm.setStatus(st) },
                        label = { Text(st.label) },
                    )
                }
            }
            when {
                ui.loading -> LoadingBox(Modifier.weight(1f))
                else -> PullRefresh(
                    refreshing = refreshing,
                    onRefresh = vm::refresh,
                    modifier = Modifier.weight(1f),
                ) {
                    if (ui.list.isEmpty()) {
                        LazyColumn(Modifier.fillMaxSize()) {
                            item {
                                EmptyState(
                                    icon = Icons.AutoMirrored.Filled.ListAlt,
                                    title = "No bookings here",
                                    message = "Create a booking or lead to see it listed with its payments.",
                                    modifier = Modifier.fillParentMaxSize(),
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(ui.list, key = { it.booking.id }) { bf ->
                                BookingRow(bf = bf, onClick = { onOpen(bf.booking.id) })
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAdd,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Booking") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}
