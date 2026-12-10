package com.netmirror.netmirrortv.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.netmirror.netmirrortv.R

/**
 * Netflix Sans font family backed by the bundled OpenType weights in res/font.
 */
val NetflixSansFontFamily = FontFamily(
    Font(R.font.netflix_sans_light, FontWeight.Light),
    Font(R.font.netflix_sans_regular, FontWeight.Normal),
    Font(R.font.netflix_sans_medium, FontWeight.Medium),
    Font(R.font.netflix_sans_bold, FontWeight.Bold)
)
