package com.example.playlistmaker.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.playlistmaker.R

val YsDisplay = FontFamily(
    Font(R.font.ys_display_regular, FontWeight.Normal),
    Font(R.font.ys_display_medium, FontWeight.Medium),
    Font(R.font.ys_display_bold, FontWeight.Bold),
)

val YsText = FontFamily(
    Font(R.font.ys_text_regular, FontWeight.Normal),
    Font(R.font.ys_text_medium, FontWeight.Medium),
    Font(R.font.ys_text_bold, FontWeight.Bold),
)

private fun displayStyle(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(
        fontFamily = YsDisplay,
        fontWeight = weight,
        fontSize = size.sp,
        letterSpacing = 0.sp,
    )

val PlaylistMakerTypography = Typography(
    titleLarge = displayStyle(22, FontWeight.Medium),
    titleMedium = displayStyle(19, FontWeight.Medium),
    titleSmall = displayStyle(14, FontWeight.Medium),
    bodyLarge = displayStyle(16),
    bodyMedium = displayStyle(14),
    bodySmall = displayStyle(11),
    labelLarge = displayStyle(14, FontWeight.Medium),
    labelMedium = displayStyle(13),
    labelSmall = displayStyle(11),
)
