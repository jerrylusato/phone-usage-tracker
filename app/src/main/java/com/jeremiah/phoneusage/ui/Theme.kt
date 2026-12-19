package com.jeremiah.phoneusage.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import com.jeremiah.phoneusage.R

@Composable
fun PhoneUsageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val forest = colorResource(R.color.usage_forest)
    val ivory = colorResource(R.color.usage_ivory)
    val mint = colorResource(R.color.usage_mint)
    val teal = colorResource(R.color.usage_teal)
    val night = Color(0xFF0B1C18)
    val softMint = Color(0xFFD9F4EB)

    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = mint, onPrimary = forest,
            primaryContainer = forest, onPrimaryContainer = mint,
            secondary = Color(0xFFA7D7C8), onSecondary = night,
            secondaryContainer = Color(0xFF205C4E), onSecondaryContainer = ivory,
            tertiary = Color(0xFFE9CE9D), onTertiary = night,
            tertiaryContainer = Color(0xFF53432B), onTertiaryContainer = ivory,
            background = night, onBackground = ivory,
            surface = night, onSurface = ivory, surfaceTint = mint,
            surfaceVariant = Color(0xFF344E46), onSurfaceVariant = Color(0xFFBDD3CB),
            surfaceContainerLowest = Color(0xFF071410),
            surfaceContainerLow = Color(0xFF132B24),
            surfaceContainer = Color(0xFF18332C),
            surfaceContainerHigh = Color(0xFF1D3A32),
            surfaceContainerHighest = Color(0xFF26443B),
            outline = Color(0xFF94ADA5), outlineVariant = Color(0xFF425E55),
            inverseSurface = ivory, inverseOnSurface = night, inversePrimary = forest,
        )
    } else {
        lightColorScheme(
            primary = forest, onPrimary = ivory,
            primaryContainer = mint, onPrimaryContainer = forest,
            secondary = teal, onSecondary = Color.White,
            secondaryContainer = Color(0xFFB5EFD9), onSecondaryContainer = forest,
            tertiary = Color(0xFF745422), onTertiary = ivory,
            tertiaryContainer = Color(0xFFFFE8BE), onTertiaryContainer = Color(0xFF503714),
            background = ivory, onBackground = forest,
            surface = ivory, onSurface = forest, surfaceTint = teal,
            surfaceVariant = Color(0xFFD6E7E0), onSurfaceVariant = Color(0xFF405D54),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White,
            surfaceContainer = Color(0xFFF0F7F3),
            surfaceContainerHigh = Color(0xFFE6F3ED),
            surfaceContainerHighest = softMint,
            outline = Color(0xFF607D74), outlineVariant = Color(0xFFBFD6CD),
            inverseSurface = forest, inverseOnSurface = ivory, inversePrimary = mint,
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
