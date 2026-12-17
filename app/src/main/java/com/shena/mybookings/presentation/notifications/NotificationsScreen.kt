package com.shena.mybookings.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shena.mybookings.data.model.AppNotification
import com.shena.mybookings.presentation.components.EmptyState
import com.shena.mybookings.presentation.components.SectionCard
import com.shena.mybookings.util.formatDate

@Composable
fun NotificationsScreen(vm: NotificationsViewModel = hiltViewModel()) {
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val unread by vm.unreadCount.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        if (notifications.isEmpty()) {
            EmptyState(
                icon = Icons.Default.NotificationsNone,
                title = "No notifications",
                message = "New bookings, payment updates and reminders will appear here.",
                modifier = Modifier.align(Alignment.Center),
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (unread > 0) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("$unread unread", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary)
                            TextButton(onClick = vm::markAllRead) { Text("Mark all read") }
                        }
                    }
                }
                items(notifications, key = { it.id }) { n ->
                    NotificationCard(
                        n = n,
                        onClick = { if (!n.isRead) vm.markRead(n.id) },
                        onDelete = { vm.delete(n.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(n: AppNotification, onClick: () -> Unit, onDelete: () -> Unit) {
    SectionCard(Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.Top) {
            if (!n.isRead) {
                Box(Modifier.padding(top = 6.dp, end = 10.dp).size(8.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary))
            }
            Column(Modifier.weight(1f)) {
                Text(n.title, style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (n.isRead) FontWeight.Medium else FontWeight.SemiBold)
                Text(n.message, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                Text(formatDate(n.createdAt), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, "Delete", modifier = Modifier.size(18.dp))
            }
        }
    }
}
