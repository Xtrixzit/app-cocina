package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

enum class KitchenTheme(val code: String) {
    CLASSIC_NOTEBOOK("classic_notebook"),
    BISTRO_GOURMET("bistro_gourmet"),
    PASTRY_BAKERY("pastry_bakery"),
    CHEF_CHALKBOARD("chef_chalkboard");

    val isDark: Boolean
        get() = this == CHEF_CHALKBOARD

    companion object {
        fun fromCode(code: String?): KitchenTheme =
            entries.firstOrNull { it.code.equals(code.orEmpty(), ignoreCase = true) }
                ?: CLASSIC_NOTEBOOK
    }
}

enum class KitchenBackgroundPattern {
    RULED_NOTEBOOK,
    MENU_LINEN,
    BAKERY_DOTS,
    CHALKBOARD
}

enum class KitchenBorderStyle {
    SKETCHED_DOUBLE,
    EDITORIAL_DOUBLE_FRAME,
    BAKERY_SOFT_STITCH,
    CHALK_DASHED
}

@Immutable
data class KitchenTabPalette(
    val activeBg: Color,
    val inactiveBg: Color,
    val contentInk: Color
)

@Immutable
data class KitchenThemeSpec(
    val theme: KitchenTheme,
    val isDark: Boolean,
    val backgroundPattern: KitchenBackgroundPattern,
    val borderStyle: KitchenBorderStyle,
    val allowPlayfulTilt: Boolean,
    val showWashiTape: Boolean,
    val displayFont: FontFamily,
    val bodyFont: FontFamily,
    val colorScheme: ColorScheme,
    val shapes: Shapes,
    val buttonShape: Shape,
    val chipShape: Shape,
    val cardShape: Shape,
    val dialogShape: Shape,
    val photoFrameShape: Shape,
    val tabShape: Shape,
    val backButtonShape: Shape,
    val defaultCornerRadiusDp: Float,
    val paperBackground: Color,
    val crimsonMarker: Color,
    val blueprintNavy: Color,
    val charcoalInk: Color,
    val forestGreenMarker: Color,
    val notebookRuledLine: Color,
    val notebookMarginRed: Color,
    val stickyNoteYellow: Color,
    val postItYellow: Color,
    val postItPeach: Color,
    val postItMint: Color,
    val postItSky: Color,
    val postItPink: Color,
    val postItTape: Color,
    val onPostIt: Color,
    val unselectedChipBg: Color,
    val stockGreen: Color,
    val stockYellow: Color,
    val stockRed: Color,
    val bottomBarBg: Color,
    val bottomBarBorder: Color,
    val binderHoleOuter: Color,
    val binderHoleInner: Color,
    val backStampRing: Color,
    val backStampDisc: Color,
    val tabRecipes: KitchenTabPalette,
    val tabPantry: KitchenTabPalette,
    val tabShopping: KitchenTabPalette,
    val tabProduction: KitchenTabPalette,
    val tabAssistant: KitchenTabPalette
)

val ClassicNotebookSpec = KitchenThemeSpec(
    theme = KitchenTheme.CLASSIC_NOTEBOOK,
    isDark = false,
    backgroundPattern = KitchenBackgroundPattern.RULED_NOTEBOOK,
    borderStyle = KitchenBorderStyle.SKETCHED_DOUBLE,
    allowPlayfulTilt = true,
    showWashiTape = true,
    displayFont = RawCaveatFontFamily,
    bodyFont = RawPatrickHandFontFamily,
    colorScheme = lightColorScheme(
        primary = Color(0xFF991B1B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEE2E2),
        onPrimaryContainer = Color(0xFF7F1D1D),
        secondary = Color(0xFF1E3A8A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDBEAFE),
        onSecondaryContainer = Color(0xFF1E3A8A),
        tertiary = Color(0xFF15803D),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCFCE7),
        onTertiaryContainer = Color(0xFF14532D),
        background = Color(0xFFFAF7F0),
        onBackground = Color(0xFF1C1917),
        surface = Color(0xFFFFFDF8),
        onSurface = Color(0xFF1C1917),
        surfaceVariant = Color(0xFFF3ECE0),
        onSurfaceVariant = Color(0xFF3B3734),
        outline = Color(0xFF57534E),
        outlineVariant = Color(0xFFD6CEBF)
    ),
    shapes = Shapes(
        extraSmall = RoundedCornerShape(3.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp)
    ),
    buttonShape = RoundedCornerShape(3.dp),
    chipShape = RoundedCornerShape(3.dp),
    cardShape = RoundedCornerShape(8.dp),
    dialogShape = RoundedCornerShape(14.dp),
    photoFrameShape = RoundedCornerShape(3.dp),
    tabShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
    backButtonShape = CircleShape,
    defaultCornerRadiusDp = 4f,
    paperBackground = Color(0xFFFAF7F0),
    crimsonMarker = Color(0xFF991B1B),
    blueprintNavy = Color(0xFF1E3A8A),
    charcoalInk = Color(0xFF1C1917),
    forestGreenMarker = Color(0xFF15803D),
    notebookRuledLine = Color(0xFFD6E4F0),
    notebookMarginRed = Color(0xFFF87171),
    stickyNoteYellow = Color(0xFFFEF9C3),
    postItYellow = Color(0xFFFEF08A),
    postItPeach = Color(0xFFFED7AA),
    postItMint = Color(0xFFBBF7D0),
    postItSky = Color(0xFFBAE6FD),
    postItPink = Color(0xFFFBCFE8),
    postItTape = Color(0x66FFFFFF),
    onPostIt = Color(0xFF18181B),
    unselectedChipBg = Color(0xFFFBF8F0),
    stockGreen = Color(0xFF166534),
    stockYellow = Color(0xFFD97706),
    stockRed = Color(0xFF991B1B),
    bottomBarBg = Color(0xFFF5F0E6),
    bottomBarBorder = Color(0xFFD6D3D1),
    binderHoleOuter = Color(0xFFD6D3D1),
    binderHoleInner = Color(0xFFE8E2D5),
    backStampRing = Color(0xFF8B1E1E),
    backStampDisc = Color(0xFFFDE68A),
    tabRecipes = KitchenTabPalette(Color(0xFFFDBA74), Color(0xFFFED7AA), Color(0xFF7C2D12)),
    tabPantry = KitchenTabPalette(Color(0xFF6EE7B7), Color(0xFFBBF7D0), Color(0xFF14532D)),
    tabShopping = KitchenTabPalette(Color(0xFF7DD3FC), Color(0xFFBAE6FD), Color(0xFF0C4A6E)),
    tabProduction = KitchenTabPalette(Color(0xFFFDE047), Color(0xFFFEF08A), Color(0xFF713F12)),
    tabAssistant = KitchenTabPalette(Color(0xFFF9A8D4), Color(0xFFFBCFE8), Color(0xFF831843))
)

val BistroGourmetSpec = KitchenThemeSpec(
    theme = KitchenTheme.BISTRO_GOURMET,
    isDark = false,
    backgroundPattern = KitchenBackgroundPattern.MENU_LINEN,
    borderStyle = KitchenBorderStyle.EDITORIAL_DOUBLE_FRAME,
    allowPlayfulTilt = false,
    showWashiTape = false,
    displayFont = RawPlayfairDisplayFontFamily,
    bodyFont = RawPlusJakartaSansFontFamily,
    colorScheme = lightColorScheme(
        primary = Color(0xFF7C2D36),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFBE7EA),
        onPrimaryContainer = Color(0xFF5C1B23),
        secondary = Color(0xFF2D4A22),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE5EFDD),
        onSecondaryContainer = Color(0xFF1E3616),
        tertiary = Color(0xFFB45309),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFEF3C7),
        onTertiaryContainer = Color(0xFF78350F),
        background = Color(0xFFFAF5EC),
        onBackground = Color(0xFF211A17),
        surface = Color(0xFFFFFDF9),
        onSurface = Color(0xFF211A17),
        surfaceVariant = Color(0xFFF1E9DC),
        onSurfaceVariant = Color(0xFF4A3F39),
        outline = Color(0xFF6B5D54),
        outlineVariant = Color(0xFFD6CBB9)
    ),
    shapes = Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(2.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(4.dp),
        extraLarge = RoundedCornerShape(6.dp)
    ),
    buttonShape = RoundedCornerShape(2.dp),
    chipShape = RoundedCornerShape(2.dp),
    cardShape = RoundedCornerShape(4.dp),
    dialogShape = RoundedCornerShape(6.dp),
    photoFrameShape = RoundedCornerShape(2.dp),
    tabShape = RoundedCornerShape(4.dp),
    backButtonShape = RoundedCornerShape(4.dp),
    defaultCornerRadiusDp = 2f,
    paperBackground = Color(0xFFFAF5EC),
    crimsonMarker = Color(0xFF7C2D36),
    blueprintNavy = Color(0xFF2D4A22),
    charcoalInk = Color(0xFF211A17),
    forestGreenMarker = Color(0xFF3F6212),
    notebookRuledLine = Color(0xFFE2D5C0),
    notebookMarginRed = Color(0xFFB88A44),
    stickyNoteYellow = Color(0xFFFCF4D6),
    postItYellow = Color(0xFFF7E39C),
    postItPeach = Color(0xFFF7CEAC),
    postItMint = Color(0xFFD3E7BE),
    postItSky = Color(0xFFCFE2EC),
    postItPink = Color(0xFFF0C6CF),
    postItTape = Color(0x73FAF0CA),
    onPostIt = Color(0xFF1F1815),
    unselectedChipBg = Color(0xFFF9F3E8),
    stockGreen = Color(0xFF2D5A27),
    stockYellow = Color(0xFFB45309),
    stockRed = Color(0xFF881337),
    bottomBarBg = Color(0xFFF2E9DA),
    bottomBarBorder = Color(0xFFCDBFA9),
    binderHoleOuter = Color(0xFFD4C8B8),
    binderHoleInner = Color(0xFFE8DFD1),
    backStampRing = Color(0xFF7C2D36),
    backStampDisc = Color(0xFFFBF3DE),
    tabRecipes = KitchenTabPalette(Color(0xFFF6BE8A), Color(0xFFFDE3C8), Color(0xFF6E2C12)),
    tabPantry = KitchenTabPalette(Color(0xFFA7D489), Color(0xFFD9EDC7), Color(0xFF1E3A17)),
    tabShopping = KitchenTabPalette(Color(0xFF9CC8DC), Color(0xFFD8E9F0), Color(0xFF143F54)),
    tabProduction = KitchenTabPalette(Color(0xFFF4CE6A), Color(0xFFFCE8AC), Color(0xFF664207)),
    tabAssistant = KitchenTabPalette(Color(0xFFE5A4B4), Color(0xFFF5D0D8), Color(0xFF6B1830))
)

val PastryBakerySpec = KitchenThemeSpec(
    theme = KitchenTheme.PASTRY_BAKERY,
    isDark = false,
    backgroundPattern = KitchenBackgroundPattern.BAKERY_DOTS,
    borderStyle = KitchenBorderStyle.BAKERY_SOFT_STITCH,
    allowPlayfulTilt = false,
    showWashiTape = false,
    displayFont = RawFredokaFontFamily,
    bodyFont = RawNunitoFontFamily,
    colorScheme = lightColorScheme(
        primary = Color(0xFFBE185D),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFCE7F3),
        onPrimaryContainer = Color(0xFF831843),
        secondary = Color(0xFF5D4037),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1E5DF),
        onSecondaryContainer = Color(0xFF3E2723),
        tertiary = Color(0xFFC2410C),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFEDD5),
        onTertiaryContainer = Color(0xFF7C2D12),
        background = Color(0xFFFFF6F0),
        onBackground = Color(0xFF2D1B17),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF2D1B17),
        surfaceVariant = Color(0xFFFCECE3),
        onSurfaceVariant = Color(0xFF57423B),
        outline = Color(0xFF785E55),
        outlineVariant = Color(0xFFEBD2C5)
    ),
    shapes = Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(28.dp)
    ),
    buttonShape = RoundedCornerShape(999.dp),
    chipShape = RoundedCornerShape(999.dp),
    cardShape = RoundedCornerShape(22.dp),
    dialogShape = RoundedCornerShape(28.dp),
    photoFrameShape = RoundedCornerShape(16.dp),
    tabShape = RoundedCornerShape(22.dp),
    backButtonShape = CircleShape,
    defaultCornerRadiusDp = 20f,
    paperBackground = Color(0xFFFFF6F0),
    crimsonMarker = Color(0xFFBE185D),
    blueprintNavy = Color(0xFF5D4037),
    charcoalInk = Color(0xFF2D1B17),
    forestGreenMarker = Color(0xFF047857),
    notebookRuledLine = Color(0xFFF1D2C3),
    notebookMarginRed = Color(0xFFEC7A9E),
    stickyNoteYellow = Color(0xFFFEF9C3),
    postItYellow = Color(0xFFFEF08A),
    postItPeach = Color(0xFFFFD6B8),
    postItMint = Color(0xFFBCF0DA),
    postItSky = Color(0xFFD2DCFF),
    postItPink = Color(0xFFFBCFE8),
    postItTape = Color(0x70FFFFFF),
    onPostIt = Color(0xFF241714),
    unselectedChipBg = Color(0xFFFFFBF8),
    stockGreen = Color(0xFF047857),
    stockYellow = Color(0xFFD97706),
    stockRed = Color(0xFFBE123C),
    bottomBarBg = Color(0xFFFCEBE2),
    bottomBarBorder = Color(0xFFE7CFC3),
    binderHoleOuter = Color(0xFFEAD3C7),
    binderHoleInner = Color(0xFFF7E5DC),
    backStampRing = Color(0xFFBE185D),
    backStampDisc = Color(0xFFFFEDD5),
    tabRecipes = KitchenTabPalette(Color(0xFFFDBA74), Color(0xFFFFDFC2), Color(0xFF7C2D12)),
    tabPantry = KitchenTabPalette(Color(0xFF6EE7B7), Color(0xFFC7F5E3), Color(0xFF065F46)),
    tabShopping = KitchenTabPalette(Color(0xFFA5B4FC), Color(0xFFD8E2FF), Color(0xFF312E81)),
    tabProduction = KitchenTabPalette(Color(0xFFFDE047), Color(0xFFFEF08A), Color(0xFF713F12)),
    tabAssistant = KitchenTabPalette(Color(0xFFF472B6), Color(0xFFFAD2E4), Color(0xFF831843))
)

val ChefChalkboardSpec = KitchenThemeSpec(
    theme = KitchenTheme.CHEF_CHALKBOARD,
    isDark = true,
    backgroundPattern = KitchenBackgroundPattern.CHALKBOARD,
    borderStyle = KitchenBorderStyle.CHALK_DASHED,
    allowPlayfulTilt = false,
    showWashiTape = false,
    displayFont = RawBitterFontFamily,
    bodyFont = RawWorkSansFontFamily,
    colorScheme = darkColorScheme(
        primary = Color(0xFFFB923C),
        onPrimary = Color(0xFF1A120B),
        primaryContainer = Color(0xFF4A2B16),
        onPrimaryContainer = Color(0xFFFFDDBF),
        secondary = Color(0xFFFDE047),
        onSecondary = Color(0xFF1F1D0E),
        secondaryContainer = Color(0xFF3C3618),
        onSecondaryContainer = Color(0xFFFEF9C3),
        tertiary = Color(0xFF4ADE80),
        onTertiary = Color(0xFF0B2414),
        tertiaryContainer = Color(0xFF1A3826),
        onTertiaryContainer = Color(0xFFBBF7D0),
        background = Color(0xFF17191B),
        onBackground = Color(0xFFF5F2EB),
        surface = Color(0xFF23272A),
        onSurface = Color(0xFFF5F2EB),
        surfaceVariant = Color(0xFF2E3337),
        onSurfaceVariant = Color(0xFFD4D0C7),
        outline = Color(0xFF939A9E),
        outlineVariant = Color(0xFF454C50),
        error = Color(0xFFF87171),
        onError = Color(0xFF2A0909),
        errorContainer = Color(0xFF4C1919),
        onErrorContainer = Color(0xFFFEE2E2)
    ),
    shapes = Shapes(
        extraSmall = CutCornerShape(4.dp),
        small = CutCornerShape(6.dp),
        medium = CutCornerShape(10.dp),
        large = CutCornerShape(12.dp),
        extraLarge = CutCornerShape(16.dp)
    ),
    buttonShape = CutCornerShape(7.dp),
    chipShape = CutCornerShape(6.dp),
    cardShape = CutCornerShape(10.dp),
    dialogShape = CutCornerShape(14.dp),
    photoFrameShape = CutCornerShape(6.dp),
    tabShape = CutCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 2.dp, bottomEnd = 2.dp),
    backButtonShape = CutCornerShape(11.dp),
    defaultCornerRadiusDp = 8f,
    paperBackground = Color(0xFF17191B),
    crimsonMarker = Color(0xFFFB923C),
    blueprintNavy = Color(0xFFFDE047),
    charcoalInk = Color(0xFFF5F2EB),
    forestGreenMarker = Color(0xFF4ADE80),
    notebookRuledLine = Color(0xFF394044),
    notebookMarginRed = Color(0xFFFB923C),
    stickyNoteYellow = Color(0xFF3C351B),
    postItYellow = Color(0xFF3E3618),
    postItPeach = Color(0xFF462A1B),
    postItMint = Color(0xFF1A3B2B),
    postItSky = Color(0xFF1B3344),
    postItPink = Color(0xFF412134),
    postItTape = Color(0x3DF4F1EA),
    onPostIt = Color(0xFFFAF7F0),
    unselectedChipBg = Color(0xFF2A2E31),
    stockGreen = Color(0xFF4ADE80),
    stockYellow = Color(0xFFFBBF24),
    stockRed = Color(0xFFF87171),
    bottomBarBg = Color(0xFF121415),
    bottomBarBorder = Color(0xFF3D4347),
    binderHoleOuter = Color(0xFF363C40),
    binderHoleInner = Color(0xFF1E2123),
    backStampRing = Color(0xFFEA580C),
    backStampDisc = Color(0xFFFEF08A),
    tabRecipes = KitchenTabPalette(Color(0xFF9A3412), Color(0xFF4D2313), Color(0xFFFFF7ED)),
    tabPantry = KitchenTabPalette(Color(0xFF166534), Color(0xFF143B24), Color(0xFFECFDF5)),
    tabShopping = KitchenTabPalette(Color(0xFF075985), Color(0xFF153449), Color(0xFFF0F9FF)),
    tabProduction = KitchenTabPalette(Color(0xFFA16207), Color(0xFF483311), Color(0xFFFEFCE8)),
    tabAssistant = KitchenTabPalette(Color(0xFF9D174D), Color(0xFF49182D), Color(0xFFFDF2F8))
)

fun kitchenThemeSpec(theme: KitchenTheme): KitchenThemeSpec = when (theme) {
    KitchenTheme.CLASSIC_NOTEBOOK -> ClassicNotebookSpec
    KitchenTheme.BISTRO_GOURMET -> BistroGourmetSpec
    KitchenTheme.PASTRY_BAKERY -> PastryBakerySpec
    KitchenTheme.CHEF_CHALKBOARD -> ChefChalkboardSpec
}

val LocalKitchenTheme = staticCompositionLocalOf { ClassicNotebookSpec }

val NotebookPaperBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.paperBackground

val CrimsonMarker: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.crimsonMarker

val BlueprintNavy: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.blueprintNavy

val CharcoalInk: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.charcoalInk

val ForestGreenMarker: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.forestGreenMarker

val NotebookRuledLine: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.notebookRuledLine

val NotebookMarginRed: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.notebookMarginRed

val StickyNoteYellow: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.stickyNoteYellow

val PostItYellow: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItYellow

val PostItPeach: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItPeach

val PostItMint: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItMint

val PostItSky: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItSky

val PostItPink: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItPink

val PostItTape: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.postItTape

val StockGreen: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.stockGreen

val StockYellow: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.stockYellow

val StockRed: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.stockRed
