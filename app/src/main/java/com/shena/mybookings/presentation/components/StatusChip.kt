package com.shena.mybookings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shena.mybookings.data.model.BookingStatus
import com.shena.mybookings.ui.theme.StatusCancelled
import com.shena.mybookings.ui.theme.StatusCancelledBg
import com.shena.mybookings.ui.theme.StatusCompleted
import com.shena.mybookings.ui.theme.StatusCompletedBg
import com.shena.mybookings.ui.theme.StatusConfirmed
import com.shena.mybookings.ui.theme.StatusConfirmedBg
import com.shena.mybookings.ui.theme.StatusPending
import com.shena.mybookings.ui.theme.StatusPendingBg

fun statusColors(status: BookingStatus): Pair<Color, Color> = when (status) {
    BookingStatus.PENDING -> StatusPending to StatusPendingBg
    BookingStatus.CONFIRMED -> StatusConfirmed to StatusConfirmedBg
    BookingStatus.COMPLETED -> StatusCompleted to StatusCompletedBg
    BookingStatus.CANCELLED -> StatusCancelled to StatusCancelledBg
}

@Composable
fun StatusChip(status: BookingStatus, modifier: Modifier = Modifier) {
    val (fg, bg) = statusColors(status)
    Pill(text = status.label, fg = fg, bg = bg, modifier = modifier)
}

@Composable
fun Pill(
    text: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelSmall,
) {
    Text(
        text = text,
        style = style,
        fontWeight = FontWeight.SemiBold,
        color = fg,
        modifier = modifier
            .background(bg, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}
