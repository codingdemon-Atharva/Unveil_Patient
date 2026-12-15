package com.unveil.core.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Starbucks Cup Warm Off-White Sanctuary Color Palette.
 * Identical across Unveil_Patient and Unveil_Doctor so both apps feel calm,
 * dignified, porcelain-warm, and clinically trustworthy.
 */
object SanctuaryColors {
    val WarmCupCream = Color(0xFFF7F4EF)      // Canvas background
    val OatMilkWhite = Color(0xFFFFFFFF)      // Primary surface cards
    val SecondaryFoam = Color(0xFFEFECE6)     // Inputs, tonal cards, secondary chips
    val ParchmentBorder = Color(0xFFE2DCD2)   // Subtle card outlines & dividers

    val SirenForestGreen = Color(0xFF006241)  // Primary Patient brand accent & CTAs
    val DoctorPineHeader = Color(0xFF1E4D3B)  // Clinical top-bar & CTA accent in Doctor App
    val MatchaSage = Color(0xFF3E7C59)        // Success, verified BLE handshake, calibrated
    val MintWash = Color(0xFFE6F0EC)          // Soft green badge fill

    val CaramelWarmth = Color(0xFFB87D4B)     // Moderate stress / emotional highlight / trauma flag
    val CaramelWash = Color(0xFFF7EFE6)       // Soft amber pill fill

    val EspressoInk = Color(0xFF1E1B18)       // Primary readable typography
    val MochaMuted = Color(0xFF635B52)        // Secondary hints & captions

    val TerracottaAlert = Color(0xFFB83A3A)   // Crisis alert, wipe countdown, sensitive risk
    val TerracottaWash = Color(0xFFFAECEC)    // Soft terracotta pill fill
}

private val PatientSanctuaryColorScheme = lightColorScheme(
    primary = SanctuaryColors.SirenForestGreen,
    onPrimary = Color.White,
    primaryContainer = SanctuaryColors.MintWash,
    onPrimaryContainer = SanctuaryColors.SirenForestGreen,
    secondary = SanctuaryColors.MatchaSage,
    onSecondary = Color.White,
    secondaryContainer = SanctuaryColors.SecondaryFoam,
    onSecondaryContainer = SanctuaryColors.EspressoInk,
    tertiary = SanctuaryColors.CaramelWarmth,
    onTertiary = Color.White,
    tertiaryContainer = SanctuaryColors.CaramelWash,
    onTertiaryContainer = SanctuaryColors.EspressoInk,
    background = SanctuaryColors.WarmCupCream,
    onBackground = SanctuaryColors.EspressoInk,
    surface = SanctuaryColors.OatMilkWhite,
    onSurface = SanctuaryColors.EspressoInk,
    surfaceVariant = SanctuaryColors.SecondaryFoam,
    onSurfaceVariant = SanctuaryColors.MochaMuted,
    outline = SanctuaryColors.ParchmentBorder,
    outlineVariant = SanctuaryColors.ParchmentBorder,
    error = SanctuaryColors.TerracottaAlert,
    onError = Color.White,
    errorContainer = SanctuaryColors.TerracottaWash,
    onErrorContainer = SanctuaryColors.TerracottaAlert
)

private val DoctorSanctuaryColorScheme = PatientSanctuaryColorScheme.copy(
    primary = SanctuaryColors.DoctorPineHeader,
    onPrimaryContainer = SanctuaryColors.DoctorPineHeader
)

val SanctuaryTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
        color = SanctuaryColors.EspressoInk
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
        color = SanctuaryColors.EspressoInk
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = SanctuaryColors.EspressoInk
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = SanctuaryColors.EspressoInk
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = SanctuaryColors.EspressoInk
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = SanctuaryColors.MochaMuted
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun UnveilSanctuaryTheme(
    isDoctorApp: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (isDoctorApp) DoctorSanctuaryColorScheme else PatientSanctuaryColorScheme,
        typography = SanctuaryTypography,
        content = content
    )
}

@Composable
fun SanctuaryCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SanctuaryColors.OatMilkWhite,
    borderColor: Color = SanctuaryColors.ParchmentBorder,
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardColors = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = SanctuaryColors.EspressoInk
    )
    val border = BorderStroke(1.dp, borderColor)
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = cardColors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = cardColors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun SanctuaryTonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SanctuaryColors.SecondaryFoam,
    borderColor: Color = SanctuaryColors.ParchmentBorder,
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun SanctuaryPillBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = SanctuaryColors.MintWash,
    contentColor: Color = SanctuaryColors.SirenForestGreen,
    borderColor: Color = Color.Transparent,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
fun SanctuarySectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SanctuaryColors.EspressoInk
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MochaMuted
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SanctuaryPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = SanctuaryColors.ParchmentBorder,
            disabledContentColor = SanctuaryColors.MochaMuted
        )
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SanctuaryOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (enabled) accentColor.copy(alpha = 0.45f) else SanctuaryColors.ParchmentBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = SanctuaryColors.OatMilkWhite,
            contentColor = accentColor,
            disabledContentColor = SanctuaryColors.MochaMuted
        )
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SanctuaryDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = SanctuaryColors.ParchmentBorder
    )
}

@Composable
fun sanctuaryTextFieldColors(
    accentColor: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = SanctuaryColors.SecondaryFoam
): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SanctuaryColors.EspressoInk,
    unfocusedTextColor = SanctuaryColors.EspressoInk,
    disabledTextColor = SanctuaryColors.MochaMuted,
    focusedContainerColor = SanctuaryColors.OatMilkWhite,
    unfocusedContainerColor = containerColor,
    disabledContainerColor = SanctuaryColors.SecondaryFoam,
    focusedBorderColor = accentColor,
    unfocusedBorderColor = SanctuaryColors.ParchmentBorder,
    focusedLabelColor = accentColor,
    unfocusedLabelColor = SanctuaryColors.MochaMuted,
    focusedPlaceholderColor = SanctuaryColors.MochaMuted.copy(alpha = 0.7f),
    unfocusedPlaceholderColor = SanctuaryColors.MochaMuted.copy(alpha = 0.7f),
    cursorColor = accentColor,
    focusedLeadingIconColor = accentColor,
    unfocusedLeadingIconColor = SanctuaryColors.MochaMuted,
    focusedTrailingIconColor = accentColor,
    unfocusedTrailingIconColor = SanctuaryColors.MochaMuted
)

@Composable
fun sanctuaryFilterChipColors(
    accentColor: Color = MaterialTheme.colorScheme.primary
): SelectableChipColors = FilterChipDefaults.filterChipColors(
    containerColor = SanctuaryColors.OatMilkWhite,
    labelColor = SanctuaryColors.MochaMuted,
    iconColor = SanctuaryColors.MochaMuted,
    selectedContainerColor = SanctuaryColors.MintWash,
    selectedLabelColor = accentColor,
    selectedLeadingIconColor = accentColor
)

@Composable
fun sanctuarySwitchColors(
    accentColor: Color = MaterialTheme.colorScheme.primary
): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = accentColor,
    uncheckedThumbColor = SanctuaryColors.MochaMuted,
    uncheckedTrackColor = SanctuaryColors.SecondaryFoam,
    uncheckedBorderColor = SanctuaryColors.ParchmentBorder
)
