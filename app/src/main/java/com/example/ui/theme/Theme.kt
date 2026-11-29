package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AurumExtendedColors(
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val breakeven: Color,
    val breakevenContainer: Color,
    val goldAccent: Color,
    val goldBorder: Color,
    val goldBright: Color,
    val categoryGold: Color,
    val categorySilver: Color,
    val categoryForex: Color,
    val categoryCrypto: Color,
    val mutedText: Color,
    val elevatedCard: Color
)

val LocalAurumColors = staticCompositionLocalOf {
    AurumExtendedColors(
        profit = ProfitEmerald,
        profitContainer = ProfitEmeraldContainer,
        loss = LossCrimson,
        lossContainer = LossCrimsonContainer,
        breakeven = BreakevenSlate,
        breakevenContainer = BreakevenContainer,
        goldAccent = AurumGold,
        goldBorder = ObsidianOutlineGold,
        goldBright = AurumGoldBright,
        categoryGold = CategoryGoldColor,
        categorySilver = CategorySilverColor,
        categoryForex = CategoryForexColor,
        categoryCrypto = CategoryCryptoColor,
        mutedText = SlateMuted,
        elevatedCard = ObsidianSurfaceElevated
    )
}

private val AurumDarkColorScheme = darkColorScheme(
    primary = AurumGold,
    onPrimary = OnAurumGold,
    primaryContainer = AurumGoldContainer,
    onPrimaryContainer = OnAurumGoldContainer,
    secondary = ProfitEmerald,
    onSecondary = OnProfitEmerald,
    secondaryContainer = ProfitEmeraldContainer,
    onSecondaryContainer = IvoryPrimary,
    tertiary = CategoryForexColor,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = ObsidianSurfaceElevated,
    onTertiaryContainer = IvoryPrimary,
    background = ObsidianCanvas,
    onBackground = IvoryPrimary,
    surface = ObsidianSurface,
    onSurface = IvoryPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineGold,
    error = LossCrimson,
    onError = OnLossCrimson,
    errorContainer = LossCrimsonContainer,
    onErrorContainer = IvoryPrimary
)

private val AurumShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AurumLedgerTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = AurumExtendedColors(
        profit = ProfitEmerald,
        profitContainer = ProfitEmeraldContainer,
        loss = LossCrimson,
        lossContainer = LossCrimsonContainer,
        breakeven = BreakevenSlate,
        breakevenContainer = BreakevenContainer,
        goldAccent = AurumGold,
        goldBorder = ObsidianOutlineGold,
        goldBright = AurumGoldBright,
        categoryGold = CategoryGoldColor,
        categorySilver = CategorySilverColor,
        categoryForex = CategoryForexColor,
        categoryCrypto = CategoryCryptoColor,
        mutedText = SlateMuted,
        elevatedCard = ObsidianSurfaceElevated
    )

    CompositionLocalProvider(LocalAurumColors provides extendedColors) {
        MaterialTheme(
            colorScheme = AurumDarkColorScheme,
            typography = AurumTypography,
            shapes = AurumShapes,
            content = content
        )
    }
}
