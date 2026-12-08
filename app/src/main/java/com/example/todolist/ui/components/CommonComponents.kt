package com.example.todolist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.CornerStyleMode
import com.example.todolist.model.LayoutDensityMode
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.TaskColorChoices
import com.example.todolist.ui.theme.adaptColorForColorblindMode
import com.example.todolist.ui.theme.applyAccessibilityToTheme

/**
 * Avatar de usuario con decodificación asíncrona en segundo plano y caché LRU en memoria (`rememberCachedImageBitmap`).
 * Nunca bloquea el hilo principal de la interfaz.
 */
@Composable
fun UserAvatarComponent(
    name: String,
    imagePath: String?,
    backgroundColor: Color,
    size: Dp,
    fontSize: TextUnit,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val density = LocalDensity.current
    val targetPx = remember(size, density.density) {
        with(density) { (size * 2).roundToPx().coerceIn(96, 512) }
    }
    val bitmap = rememberCachedImageBitmap(
        imagePath = imagePath,
        maxDimensionPx = targetPx
    )

    Box(
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier,
        contentAlignment = Alignment.BottomEnd
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Foto de perfil de $name",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = name.take(1).uppercase().ifEmpty { "U" },
                    fontSize = fontSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        if (showEditBadge) {
            Box(
                modifier = Modifier
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, backgroundColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = translatedUiString("Cambiar foto"),
                    tint = backgroundColor,
                    modifier = Modifier.size(size * 0.20f)
                )
            }
        }
    }
}

@Composable
fun TaskColorSelector(
    theme: AppThemePalette,
    selectedHex: String,
    onSelectColor: (String) -> Unit,
    compact: Boolean = false,
    colorblindMode: ColorblindMode = ColorblindMode.NONE
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TaskColorChoices.forEach { option ->
            val chosen = selectedHex.equals(option.hex, ignoreCase = true)
            val displayColor = remember(option.color, colorblindMode) {
                adaptColorForColorblindMode(option.color, colorblindMode)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onSelectColor(option.hex) }
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 26.dp else 36.dp)
                        .clip(CircleShape)
                        .background(displayColor)
                        .border(
                            width = if (chosen) 2.5.dp else 1.dp,
                            color = if (chosen) theme.textPrimary else Color.Transparent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (chosen) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = option.name,
                            tint = Color.White,
                            modifier = Modifier.size(if (compact) 14.dp else 18.dp)
                        )
                    } else if (colorblindMode != ColorblindMode.NONE) {
                        Text(
                            text = option.symbol,
                            color = Color.White,
                            fontSize = if (compact) 10.sp else 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (!compact) {
                    val translatedOptionName = translatedUiString(option.name)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (colorblindMode != ColorblindMode.NONE)
                            "${option.symbol} $translatedOptionName"
                        else
                            translatedOptionName,
                        fontSize = 10.sp,
                        fontWeight = if (chosen) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (chosen) displayColor else theme.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ThemePreviewCard(
    itemTheme: AppThemePalette,
    isSelected: Boolean,
    onClick: () -> Unit,
    colorblindMode: ColorblindMode = ColorblindMode.NONE,
    highContrast: Boolean = false,
    dyslexiaFriendly: Boolean = false,
    largeTouchTargets: Boolean = false,
    borderStyleMode: BorderStyleMode = itemTheme.borderStyle,
    cornerStyleMode: CornerStyleMode = CornerStyleMode.ROUNDED,
    layoutDensityMode: LayoutDensityMode = LayoutDensityMode.COMFORTABLE
) {
    val previewTheme = remember(
        itemTheme,
        colorblindMode,
        highContrast,
        borderStyleMode,
        cornerStyleMode,
        layoutDensityMode
    ) {
        applyAccessibilityToTheme(
            base = itemTheme,
            colorblindMode = colorblindMode,
            highContrast = highContrast,
            borderStyleMode = borderStyleMode,
            cornerStyleMode = cornerStyleMode,
            layoutDensityMode = layoutDensityMode
        )
    }
    val cardBorder = remember(isSelected, previewTheme) {
        when {
            isSelected -> BorderStroke(3.dp, previewTheme.primaryAccent)
            previewTheme.borderStyle == BorderStyleMode.NONE -> null
            else -> BorderStroke(previewTheme.borderStyle.widthDp.dp, previewTheme.surfaceBorder)
        }
    }

    Surface(
        shape = RoundedCornerShape(previewTheme.cornerRadiusDp.dp),
        color = previewTheme.cardColor,
        border = cardBorder,
        shadowElevation = if (isSelected) 6.dp else 2.dp,
        modifier = Modifier
            .width(if (largeTouchTargets) 144.dp else 126.dp)
            .heightIn(min = if (largeTouchTargets) 64.dp else 52.dp)
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val previewBoxModifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (itemTheme.isCrystalline) {
                        Modifier.background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    previewTheme.bgColor,
                                    previewTheme.primaryAccent.copy(alpha = if (itemTheme.isDark) 0.34f else 0.22f),
                                    previewTheme.cardColor
                                )
                            )
                        )
                    } else {
                        Modifier.background(previewTheme.bgColor)
                    }
                )
                .border(
                    width = if (previewTheme.borderStyle == BorderStyleMode.NONE) 0.dp else previewTheme.borderStyle.widthDp.dp,
                    color = previewTheme.surfaceBorder,
                    shape = RoundedCornerShape(12.dp)
                )

            Box(
                modifier = previewBoxModifier,
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(previewTheme.primaryAccent)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(previewTheme.secondaryAccent)
                            .border(1.dp, previewTheme.primaryAccent, CircleShape)
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = previewTheme.textPrimary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AutoTranslatedText(
                text = itemTheme.name,
                fontSize = 11.sp,
                fontWeight = if (dyslexiaFriendly) FontWeight.ExtraBold else FontWeight.Bold,
                letterSpacing = if (dyslexiaFriendly) 0.8.sp else 0.sp,
                lineHeight = if (dyslexiaFriendly) 16.sp else 14.sp,
                color = previewTheme.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AutoTranslatedText(
                text = when {
                    itemTheme.isCrystalline && itemTheme.isDark -> "💎 Cristal oscuro"
                    itemTheme.isCrystalline -> "💎 Cristal claro"
                    itemTheme.isDark -> "Modo oscuro"
                    else -> "Modo claro"
                },
                fontSize = 10.sp,
                letterSpacing = if (dyslexiaFriendly) 0.8.sp else 0.sp,
                color = previewTheme.textSecondary
            )
        }
    }
}

/**
 * Icono vectorial multicolor estilo Google Drive (triángulo verde, amarillo y azul) dibujado con Canvas.
 */
@Composable
fun GoogleDriveTriangleIcon(modifier: Modifier = Modifier.size(34.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val greenPath = Path().apply {
            moveTo(w * 0.34f, h * 0.10f)
            lineTo(w * 0.66f, h * 0.10f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w * 0.06f, h * 0.64f)
            close()
        }
        drawPath(path = greenPath, color = Color(0xFF0F9D58))

        val yellowPath = Path().apply {
            moveTo(w * 0.38f, h * 0.10f)
            lineTo(w * 0.66f, h * 0.10f)
            lineTo(w * 0.94f, h * 0.64f)
            lineTo(w * 0.64f, h * 0.64f)
            close()
        }
        drawPath(path = yellowPath, color = Color(0xFFF4B400))

        val bluePath = Path().apply {
            moveTo(w * 0.22f, h * 0.64f)
            lineTo(w * 0.94f, h * 0.64f)
            lineTo(w * 0.78f, h * 0.90f)
            lineTo(w * 0.06f, h * 0.90f)
            close()
        }
        drawPath(path = bluePath, color = Color(0xFF4285F4))
    }
}

/** Shows purchase status without offering simulated billing or ads. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProPaywallSheet(
    theme: AppThemePalette,
    featureName: String = "Funciones Avanzadas",
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = theme.cardColor,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = theme.primaryAccent,
                modifier = Modifier.size(42.dp)
            )
            AutoTranslatedText(
                text = "Compras no disponibles",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary
            )
            AutoTranslatedTemplate(
                "Información de “{0}”.",
                featureName,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary
            )
            AutoTranslatedText(
                text = "Esta versión no procesa pagos ni muestra anuncios. No se ha activado ninguna suscripción.",
                fontSize = 12.sp,
                color = theme.textSecondary
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
            ) {
                AutoTranslatedText(
                    text = "Entendido",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
