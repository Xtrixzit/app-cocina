package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

@Composable
fun MyApplicationTheme(
    kitchenTheme: KitchenTheme = KitchenTheme.CLASSIC_NOTEBOOK,
    content: @Composable () -> Unit,
) {
    val spec = remember(kitchenTheme) { kitchenThemeSpec(kitchenTheme) }
    val typography = remember(kitchenTheme) { typographyFor(kitchenTheme) }

    CompositionLocalProvider(LocalKitchenTheme provides spec) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            shapes = spec.shapes,
            typography = typography,
            content = content
        )
    }
}
