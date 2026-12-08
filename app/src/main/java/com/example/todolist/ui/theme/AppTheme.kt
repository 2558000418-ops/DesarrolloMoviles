package com.example.todolist.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.CornerStyleMode
import com.example.todolist.model.LayoutDensityMode
import com.example.todolist.model.TaskPriority

data class AppThemePalette(
    val id: Int,
    val name: String,
    val isDark: Boolean,
    val bgColor: Color,
    val cardColor: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val surfaceBorder: Color,
    val borderStyle: BorderStyleMode = BorderStyleMode.SUBTLE,
    val cornerRadiusDp: Int = 18,
    val spacingDp: Int = 14,
    val familyId: String = "classic",
    val familyLabel: String = "Clásica",
    val variantIndex: Int = id
) {
    val isCrystalline: Boolean
        get() = familyId.startsWith("crystal")
}

/**
 * 100 combinaciones: cinco familias con diez acentos en modo claro y oscuro.
 */
private val ExistingClassicThemes = listOf(
    // --- 5 COMBINACIONES CON BLANCO PURO (MODO CLARO: IDs 0..4) ---
    AppThemePalette(
        id = 0,
        name = "Blanco + Morado Oscuro",
        isDark = false,
        bgColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFFFFFFF),
        primaryAccent = Color(0xFF4C1D95),
        secondaryAccent = Color(0xFFEDE9FE),
        textPrimary = Color(0xFF0F0A1C),
        textSecondary = Color(0xFF334155),
        surfaceBorder = Color(0xFF2E1065)
    ),
    AppThemePalette(
        id = 1,
        name = "Blanco + Azul Marino",
        isDark = false,
        bgColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFFFFFFF),
        primaryAccent = Color(0xFF1E3A8A),
        secondaryAccent = Color(0xFFDBEAFE),
        textPrimary = Color(0xFF090D16),
        textSecondary = Color(0xFF334155),
        surfaceBorder = Color(0xFF172554)
    ),
    AppThemePalette(
        id = 2,
        name = "Blanco + Esmeralda Oscuro",
        isDark = false,
        bgColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFFFFFFF),
        primaryAccent = Color(0xFF065F46),
        secondaryAccent = Color(0xFFD1FAE5),
        textPrimary = Color(0xFF041E17),
        textSecondary = Color(0xFF334155),
        surfaceBorder = Color(0xFF064E3B)
    ),
    AppThemePalette(
        id = 3,
        name = "Blanco + Terracota Oscuro",
        isDark = false,
        bgColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFFFFFFF),
        primaryAccent = Color(0xFF9A3412),
        secondaryAccent = Color(0xFFFFEDD5),
        textPrimary = Color(0xFF1F0D05),
        textSecondary = Color(0xFF334155),
        surfaceBorder = Color(0xFF431407)
    ),
    AppThemePalette(
        id = 4,
        name = "Blanco + Carmín Oscuro",
        isDark = false,
        bgColor = Color(0xFFFFFFFF),
        cardColor = Color(0xFFFFFFFF),
        primaryAccent = Color(0xFF9F1239),
        secondaryAccent = Color(0xFFFFE4E6),
        textPrimary = Color(0xFF1F040B),
        textSecondary = Color(0xFF334155),
        surfaceBorder = Color(0xFF4C0519)
    ),

    // --- 5 COMBINACIONES CON NEGRO PROFUNDO (MODO OSCURO / AMOLED: IDs 5..9) ---
    AppThemePalette(
        id = 5,
        name = "Negro + Carmín Rojo",
        isDark = true,
        bgColor = Color(0xFF050507),
        cardColor = Color(0xFF0F0D12),
        primaryAccent = Color(0xFFBE123C),
        secondaryAccent = Color(0xFF3B0718),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        surfaceBorder = Color(0xFF4C0519)
    ),
    AppThemePalette(
        id = 6,
        name = "Negro + Morado Profundo",
        isDark = true,
        bgColor = Color(0xFF050508),
        cardColor = Color(0xFF0E0D16),
        primaryAccent = Color(0xFF7E22CE),
        secondaryAccent = Color(0xFF270E4F),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        surfaceBorder = Color(0xFF3B1A70)
    ),
    AppThemePalette(
        id = 7,
        name = "Negro + Azul Noche",
        isDark = true,
        bgColor = Color(0xFF04070D),
        cardColor = Color(0xFF0B101B),
        primaryAccent = Color(0xFF1D4ED8),
        secondaryAccent = Color(0xFF15275E),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        surfaceBorder = Color(0xFF1E3A8A)
    ),
    AppThemePalette(
        id = 8,
        name = "Negro + Verde Bosque",
        isDark = true,
        bgColor = Color(0xFF040806),
        cardColor = Color(0xFF0A120E),
        primaryAccent = Color(0xFF047857),
        secondaryAccent = Color(0xFF053326),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        surfaceBorder = Color(0xFF065F46)
    ),
    AppThemePalette(
        id = 9,
        name = "Negro + Bronce Dorado",
        isDark = true,
        bgColor = Color(0xFF070604),
        cardColor = Color(0xFF12100C),
        primaryAccent = Color(0xFFB45309),
        secondaryAccent = Color(0xFF361604),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        surfaceBorder = Color(0xFF78350F)
    )
).map { palette ->
    val variantIndex = when (palette.id) {
        5 -> 4 // Carmín
        6 -> 0 // Morado
        7 -> 1 // Azul
        8 -> 2 // Esmeralda
        9 -> 3 // Bronce / terracota
        else -> palette.id
    }
    palette.copy(
        familyId = "classic",
        familyLabel = "Clásica",
        variantIndex = variantIndex
    )
}

private data class ThemeColorVariant(
    val index: Int,
    val name: String,
    val lightAccent: Color,
    val lightSecondary: Color,
    val darkAccent: Color,
    val darkSecondary: Color
)

private data class ThemeFamilyStyle(
    val id: String,
    val label: String,
    val lightBackground: Color,
    val lightCard: Color,
    val lightText: Color,
    val lightSecondaryText: Color,
    val lightBorder: Color,
    val darkBackground: Color,
    val darkCard: Color,
    val darkText: Color,
    val darkSecondaryText: Color,
    val darkBorder: Color
)

private val ThemeColorVariants = listOf(
    ThemeColorVariant(0, "Morado", Color(0xFF4C1D95), Color(0xFFEDE9FE), Color(0xFF7E22CE), Color(0xFF270E4F)),
    ThemeColorVariant(1, "Azul Marino", Color(0xFF1E3A8A), Color(0xFFDBEAFE), Color(0xFF1D4ED8), Color(0xFF15275E)),
    ThemeColorVariant(2, "Esmeralda", Color(0xFF065F46), Color(0xFFD1FAE5), Color(0xFF047857), Color(0xFF053326)),
    ThemeColorVariant(3, "Terracota", Color(0xFF9A3412), Color(0xFFFFEDD5), Color(0xFFB45309), Color(0xFF361604)),
    ThemeColorVariant(4, "Carmín", Color(0xFF9F1239), Color(0xFFFFE4E6), Color(0xFFBE123C), Color(0xFF3B0718)),
    ThemeColorVariant(5, "Turquesa", Color(0xFF0E7490), Color(0xFFCFFAFE), Color(0xFF0891B2), Color(0xFF083344)),
    ThemeColorVariant(6, "Ámbar", Color(0xFFA16207), Color(0xFFFEF3C7), Color(0xFFD97706), Color(0xFF3F1D0B)),
    ThemeColorVariant(7, "Índigo", Color(0xFF4338CA), Color(0xFFE0E7FF), Color(0xFF6366F1), Color(0xFF1E1B4B)),
    ThemeColorVariant(8, "Rosa", Color(0xFFBE185D), Color(0xFFFCE7F3), Color(0xFFDB2777), Color(0xFF500724)),
    ThemeColorVariant(9, "Grafito", Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF1E293B))
)

private val ThemeFamilies = listOf(
    ThemeFamilyStyle(
        id = "classic", label = "Clásica", lightBackground = Color(0xFFFFFFFF), lightCard = Color(0xFFFFFFFF),
        lightText = Color(0xFF0F172A), lightSecondaryText = Color(0xFF475569), lightBorder = Color(0xFFCBD5E1),
        darkBackground = Color(0xFF050507), darkCard = Color(0xFF0F0D12), darkText = Color(0xFFFFFFFF),
        darkSecondaryText = Color(0xFFCBD5E1), darkBorder = Color(0xFF334155)
    ),
    ThemeFamilyStyle(
        id = "ocean", label = "Océano", lightBackground = Color(0xFFF0F7FC), lightCard = Color(0xFFFBFDFF),
        lightText = Color(0xFF0C1B28), lightSecondaryText = Color(0xFF405367), lightBorder = Color(0xFFB6D2E5),
        darkBackground = Color(0xFF06111B), darkCard = Color(0xFF0C1B28), darkText = Color(0xFFF5FAFF),
        darkSecondaryText = Color(0xFFBACBDD), darkBorder = Color(0xFF1B4660)
    ),
    ThemeFamilyStyle(
        id = "forest", label = "Bosque", lightBackground = Color(0xFFF3F8F2), lightCard = Color(0xFFFCFEFB),
        lightText = Color(0xFF152418), lightSecondaryText = Color(0xFF4A5D4D), lightBorder = Color(0xFFC5D7C6),
        darkBackground = Color(0xFF07110B), darkCard = Color(0xFF101C13), darkText = Color(0xFFF4FBF4),
        darkSecondaryText = Color(0xFFB9CBB9), darkBorder = Color(0xFF294231)
    ),
    ThemeFamilyStyle(
        id = "sunset", label = "Atardecer", lightBackground = Color(0xFFFFF7F1), lightCard = Color(0xFFFFFCFA),
        lightText = Color(0xFF28150E), lightSecondaryText = Color(0xFF665147), lightBorder = Color(0xFFE9CBB9),
        darkBackground = Color(0xFF170B08), darkCard = Color(0xFF25120D), darkText = Color(0xFFFFF6F0),
        darkSecondaryText = Color(0xFFD7BEB1), darkBorder = Color(0xFF633A2B)
    ),
    ThemeFamilyStyle(
        id = "lavender", label = "Lavanda", lightBackground = Color(0xFFFAF7FF), lightCard = Color(0xFFFFFEFF),
        lightText = Color(0xFF231B30), lightSecondaryText = Color(0xFF5C526C), lightBorder = Color(0xFFD7CCE8),
        darkBackground = Color(0xFF100B18), darkCard = Color(0xFF1C1428), darkText = Color(0xFFF9F5FF),
        darkSecondaryText = Color(0xFFC5B9D7), darkBorder = Color(0xFF49375F)
    ),
    ThemeFamilyStyle(
        id = "crystal_ice",
        label = "💎 Cristal Hielo",
        lightBackground = Color(0xFFE0F2FE),
        lightCard = Color(0xDCF7FDFF),
        lightText = Color(0xFF071E31),
        lightSecondaryText = Color(0xFF335C7D),
        lightBorder = Color(0xFF38BDF8),
        darkBackground = Color(0xFF05111D),
        darkCard = Color(0xD60E263D),
        darkText = Color(0xFFF0F9FF),
        darkSecondaryText = Color(0xFF93C5FD),
        darkBorder = Color(0xFF38BDF8)
    ),
    ThemeFamilyStyle(
        id = "crystal_aurora",
        label = "✨ Cristal Aurora",
        lightBackground = Color(0xFFEDE9FE),
        lightCard = Color(0xDCFAF8FF),
        lightText = Color(0xFF17102B),
        lightSecondaryText = Color(0xFF53457A),
        lightBorder = Color(0xFFA78BFA),
        darkBackground = Color(0xFF090618),
        darkCard = Color(0xD6191338),
        darkText = Color(0xFFF5F3FF),
        darkSecondaryText = Color(0xFFC4B5FD),
        darkBorder = Color(0xFFA78BFA)
    ),
    ThemeFamilyStyle(
        id = "crystal_jade",
        label = "🧪 Cristal Jade",
        lightBackground = Color(0xFFD1FAE5),
        lightCard = Color(0xDCF6FFFC),
        lightText = Color(0xFF06231B),
        lightSecondaryText = Color(0xFF2D6353),
        lightBorder = Color(0xFF34D399),
        darkBackground = Color(0xFF041410),
        darkCard = Color(0xD60B2A22),
        darkText = Color(0xFFECFDF5),
        darkSecondaryText = Color(0xFF6EE7B7),
        darkBorder = Color(0xFF34D399)
    )
)

private fun createGeneratedTheme(
    id: Int,
    family: ThemeFamilyStyle,
    variant: ThemeColorVariant,
    isDark: Boolean
): AppThemePalette {
    val backgroundLabel = when (family.id) {
        "classic" -> if (isDark) "Negro" else "Blanco"
        else -> if (isDark) "${family.label} Oscuro" else family.label
    }
    return AppThemePalette(
        id = id,
        name = "$backgroundLabel + ${variant.name}",
        isDark = isDark,
        bgColor = if (isDark) family.darkBackground else family.lightBackground,
        cardColor = if (isDark) family.darkCard else family.lightCard,
        primaryAccent = if (isDark) variant.darkAccent else variant.lightAccent,
        secondaryAccent = if (isDark) variant.darkSecondary else variant.lightSecondary,
        textPrimary = if (isDark) family.darkText else family.lightText,
        textSecondary = if (isDark) family.darkSecondaryText else family.lightSecondaryText,
        surfaceBorder = if (isDark) family.darkBorder else family.lightBorder,
        familyId = family.id,
        familyLabel = family.label,
        variantIndex = variant.index
    )
}

val AvailableThemes = buildList {
    addAll(ExistingClassicThemes)

    val classicFamily = ThemeFamilies.first()
    ThemeColorVariants.filter { it.index >= 5 }.forEach { variant ->
        val extraIndex = variant.index - 5
        add(createGeneratedTheme(10 + extraIndex, classicFamily, variant, isDark = false))
        add(createGeneratedTheme(15 + extraIndex, classicFamily, variant, isDark = true))
    }

    var nextId = 20
    ThemeFamilies.drop(1).forEach { family ->
        ThemeColorVariants.forEach { variant ->
            add(createGeneratedTheme(nextId++, family, variant, isDark = false))
        }
        ThemeColorVariants.forEach { variant ->
            add(createGeneratedTheme(nextId++, family, variant, isDark = true))
        }
    }
}

val AccentGreen = Color(0xFF047857)
val AccentOrange = Color(0xFFB45309)
val DangerRed = Color(0xFFB91C1C)
val CrimsonHighlight = Color(0xFFBE123C)

data class TaskColorChoice(
    val tagIndex: Int,
    val name: String,
    val hex: String,
    val color: Color,
    val symbol: String
)

val TaskColorChoices = listOf(
    TaskColorChoice(0, "Morado", "#7C3AED", Color(0xFF5B21B6), "●"),
    TaskColorChoice(1, "Azul", "#2563EB", Color(0xFF1E40AF), "▲"),
    TaskColorChoice(2, "Verde", "#059669", Color(0xFF065F46), "■"),
    TaskColorChoice(3, "Carmín", "#E11D48", Color(0xFF9F1239), "◆"),
    TaskColorChoice(4, "Naranja", "#EA580C", Color(0xFF9A3412), "★"),
    TaskColorChoice(5, "Dorado", "#CA8A04", Color(0xFF854D0E), "⬢"),
    TaskColorChoice(6, "Turquesa", "#0891B2", Color(0xFF155E75), "◉")
)

fun adaptColorForColorblindMode(original: Color, mode: ColorblindMode): Color {
    if (mode == ColorblindMode.NONE) return original
    val r = original.red
    val g = original.green
    val b = original.blue

    return when (mode) {
        ColorblindMode.NONE -> original
        ColorblindMode.PROTANOPIA -> Color(
            red = (0.56f * r + 0.44f * g).coerceIn(0f, 1f),
            green = (0.55f * r + 0.45f * g).coerceIn(0f, 1f),
            blue = (0.24f * g + 0.76f * b).coerceIn(0f, 1f),
            alpha = original.alpha
        )
        ColorblindMode.DEUTERANOPIA -> Color(
            red = (0.625f * r + 0.375f * g).coerceIn(0f, 1f),
            green = (0.70f * r + 0.30f * g).coerceIn(0f, 1f),
            blue = (0.30f * g + 0.70f * b).coerceIn(0f, 1f),
            alpha = original.alpha
        )
        ColorblindMode.TRITANOPIA -> Color(
            red = (0.95f * r + 0.05f * g).coerceIn(0f, 1f),
            green = (0.43f * g + 0.57f * b).coerceIn(0f, 1f),
            blue = (0.475f * g + 0.525f * b).coerceIn(0f, 1f),
            alpha = original.alpha
        )
        ColorblindMode.ACHROMATOPSIA -> {
            val lum = (0.299f * r + 0.587f * g + 0.114f * b).coerceIn(0.15f, 0.85f)
            Color(lum, lum, lum, original.alpha)
        }
    }
}

fun applyAccessibilityToTheme(
    base: AppThemePalette,
    colorblindMode: ColorblindMode,
    highContrast: Boolean,
    borderStyleMode: BorderStyleMode = BorderStyleMode.SUBTLE,
    cornerStyleMode: CornerStyleMode = CornerStyleMode.ROUNDED,
    layoutDensityMode: LayoutDensityMode = LayoutDensityMode.COMFORTABLE
): AppThemePalette {
    val adaptedPrimary = adaptColorForColorblindMode(base.primaryAccent, colorblindMode)
    val adaptedSecondary = adaptColorForColorblindMode(base.secondaryAccent, colorblindMode)

    val effectiveBorderStyle = if (highContrast) BorderStyleMode.STRONG else borderStyleMode
    val border = when (effectiveBorderStyle) {
        BorderStyleMode.NONE -> Color.Transparent
        BorderStyleMode.SUBTLE -> {
            val alpha = when {
                base.isCrystalline && base.isDark -> 0.58f
                base.isCrystalline -> 0.52f
                base.isDark -> 0.32f
                else -> 0.20f
            }
            base.surfaceBorder.copy(alpha = alpha)
        }
        BorderStyleMode.MEDIUM -> {
            val alpha = when {
                base.isCrystalline -> 0.85f
                base.isDark -> 0.65f
                else -> 0.50f
            }
            base.surfaceBorder.copy(alpha = alpha)
        }
        BorderStyleMode.STRONG -> if (highContrast) {
            if (base.isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
        } else {
            base.surfaceBorder.copy(alpha = 1.0f)
        }
    }

    val textSec = if (highContrast) {
        if (base.isDark) Color(0xFFFFFFFF) else Color(0xFF000000)
    } else {
        base.textSecondary
    }

    return base.copy(
        primaryAccent = adaptedPrimary,
        secondaryAccent = adaptedSecondary,
        surfaceBorder = border,
        textSecondary = textSec,
        borderStyle = effectiveBorderStyle,
        cornerRadiusDp = cornerStyleMode.radiusDp,
        spacingDp = layoutDensityMode.spacingDp
    )
}

fun priorityColor(priority: Int, colorblindMode: ColorblindMode = ColorblindMode.NONE): Color {
    val base = when (TaskPriority.fromLevel(priority)) {
        TaskPriority.LOW -> Color(0xFF334155)
        TaskPriority.MEDIUM -> Color(0xFF1E40AF)
        TaskPriority.HIGH -> Color(0xFF9A3412)
        TaskPriority.CRITICAL -> CrimsonHighlight
    }
    return adaptColorForColorblindMode(base, colorblindMode)
}

fun taskAccent(hex: String, colorblindMode: ColorblindMode = ColorblindMode.NONE): Color {
    val raw = TaskColorChoices.firstOrNull { it.hex.equals(hex, ignoreCase = true) }?.color
        ?: TaskColorChoices.first().color
    return adaptColorForColorblindMode(raw, colorblindMode)
}

fun taskColorSymbol(hex: String): String =
    TaskColorChoices.firstOrNull { it.hex.equals(hex, ignoreCase = true) }?.symbol ?: "●"

fun taskColorName(hex: String): String =
    TaskColorChoices.firstOrNull { it.hex.equals(hex, ignoreCase = true) }?.name ?: "Morado"

fun hexToColorTag(hex: String): Int =
    TaskColorChoices.firstOrNull { it.hex.equals(hex, ignoreCase = true) }?.tagIndex ?: 0

fun resolveThemeIdForMode(currentThemeId: Int, targetDarkMode: Boolean): Int {
    val current = AvailableThemes.find { it.id == currentThemeId } ?: AvailableThemes[0]
    if (current.isDark == targetDarkMode) return current.id
    return AvailableThemes.firstOrNull {
        it.familyId == current.familyId &&
            it.variantIndex == current.variantIndex &&
            it.isDark == targetDarkMode
    }?.id ?: AvailableThemes.first { it.isDark == targetDarkMode }.id
}

@Composable
fun appTextFieldColors(
    theme: AppThemePalette,
    accent: Color = theme.primaryAccent,
    isError: Boolean = false,
    containerColor: Color = theme.cardColor
): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = theme.textPrimary,
    unfocusedTextColor = theme.textPrimary,
    disabledTextColor = theme.textSecondary,
    errorTextColor = theme.textPrimary,
    focusedContainerColor = containerColor,
    unfocusedContainerColor = containerColor,
    disabledContainerColor = containerColor,
    errorContainerColor = containerColor,
    cursorColor = if (isError) DangerRed else accent,
    errorCursorColor = DangerRed,
    focusedBorderColor = if (isError) DangerRed else accent,
    unfocusedBorderColor = if (isError) DangerRed else if (theme.borderStyle == BorderStyleMode.NONE) accent.copy(alpha = 0.25f) else theme.surfaceBorder,
    errorBorderColor = DangerRed,
    focusedLabelColor = if (isError) DangerRed else accent,
    unfocusedLabelColor = if (isError) DangerRed else theme.textSecondary,
    errorLabelColor = DangerRed,
    focusedPlaceholderColor = theme.textSecondary,
    unfocusedPlaceholderColor = theme.textSecondary,
    errorPlaceholderColor = theme.textSecondary,
    focusedLeadingIconColor = accent,
    unfocusedLeadingIconColor = theme.textSecondary,
    focusedTrailingIconColor = accent,
    unfocusedTrailingIconColor = theme.textSecondary
)

@Composable
fun ProvideDynamicAppTheme(
    theme: AppThemePalette,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(theme) {
        if (theme.isDark) {
            darkColorScheme(
                primary = theme.primaryAccent,
                onPrimary = Color.White,
                primaryContainer = theme.secondaryAccent,
                onPrimaryContainer = Color.White,
                secondary = theme.primaryAccent,
                onSecondary = Color.White,
                secondaryContainer = theme.secondaryAccent,
                onSecondaryContainer = Color.White,
                background = theme.bgColor,
                onBackground = Color.White,
                surface = theme.cardColor,
                onSurface = Color.White,
                surfaceVariant = theme.cardColor,
                onSurfaceVariant = theme.textSecondary,
                outline = theme.surfaceBorder,
                error = DangerRed,
                onError = Color.White
            )
        } else {
            lightColorScheme(
                primary = theme.primaryAccent,
                onPrimary = Color.White,
                primaryContainer = theme.secondaryAccent,
                onPrimaryContainer = theme.primaryAccent,
                secondary = theme.primaryAccent,
                onSecondary = Color.White,
                secondaryContainer = theme.secondaryAccent,
                onSecondaryContainer = theme.primaryAccent,
                background = theme.bgColor,
                onBackground = theme.textPrimary,
                surface = theme.cardColor,
                onSurface = theme.textPrimary,
                surfaceVariant = theme.cardColor,
                onSurfaceVariant = theme.textSecondary,
                outline = theme.surfaceBorder,
                error = DangerRed,
                onError = Color.White
            )
        }
    }

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(LocalContentColor provides theme.textPrimary) {
            content()
        }
    }
}
