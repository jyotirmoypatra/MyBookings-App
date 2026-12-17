package com.shena.mybookings.presentation.components

import androidx.compose.runtime.compositionLocalOf
import com.shena.mybookings.util.AppDefaults

/** Current artist's currency code, provided at the app shell so any screen can format money. */
val LocalCurrencyCode = compositionLocalOf { AppDefaults.DEFAULT_CURRENCY }
