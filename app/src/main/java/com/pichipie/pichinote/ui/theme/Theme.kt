package com.pichipie.pichinote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary          = Violet80,
    onPrimary        = Neutral10,
    primaryContainer = Indigo40,
    onPrimaryContainer = Indigo95,

    secondary        = Amber70,
    onSecondary      = Neutral10,
    secondaryContainer = Amber40,
    onSecondaryContainer = Amber95,

    tertiary         = Rose80,
    onTertiary       = Neutral10,

    background       = Neutral10,
    onBackground     = Neutral95,

    surface          = Neutral15,
    onSurface        = Neutral90,
    surfaceVariant   = Neutral25,
    onSurfaceVariant = Neutral70,

    outline          = Neutral40,
    outlineVariant   = Neutral30,

    error            = Rose80,
    onError          = Neutral10,
    errorContainer   = Rose40,
    onErrorContainer = Color(0xFFFFDAD6),

    inverseSurface       = Neutral90,
    inverseOnSurface     = Neutral20,
    inversePrimary       = Indigo70,

    scrim            = Color(0x99000000),
    surfaceTint      = Violet80,
)

private val LightColorScheme = lightColorScheme(
    primary          = Indigo70,
    onPrimary        = Color.White,
    primaryContainer = Indigo95,
    onPrimaryContainer = Indigo40,

    secondary        = Amber50,
    onSecondary      = Color.White,
    secondaryContainer = Amber95,
    onSecondaryContainer = Amber40,

    tertiary         = Rose60,
    onTertiary       = Color.White,

    background       = Neutral99,
    onBackground     = Neutral10,

    surface          = Color.White,
    onSurface        = Neutral20,
    surfaceVariant   = Neutral95,
    onSurfaceVariant = Neutral50,

    outline          = Neutral60,
    outlineVariant   = Neutral80,

    error            = Rose60,
    onError          = Color.White,
    errorContainer   = Color(0xFFFFDAD6),
    onErrorContainer = Rose40,

    inverseSurface       = Neutral20,
    inverseOnSurface     = Neutral95,
    inversePrimary       = Indigo90,

    scrim            = Color(0x99000000),
    surfaceTint      = Indigo70,
)

@Composable
fun PichiNoteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = PichiTypography,
        content     = content
    )
}
