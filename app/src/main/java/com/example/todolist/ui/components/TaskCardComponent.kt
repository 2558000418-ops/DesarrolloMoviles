package com.example.todolist.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.model.BorderStyleMode
import com.example.todolist.model.BuiltInTaskCategories
import com.example.todolist.model.ColorblindMode
import com.example.todolist.model.TaskPriority
import com.example.todolist.model.TaskRecurrence
import com.example.todolist.model.TodoTask
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.CrimsonHighlight
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.adaptColorForColorblindMode
import com.example.todolist.ui.theme.priorityColor
import com.example.todolist.ui.theme.taskAccent
import com.example.todolist.ui.theme.taskColorName
import com.example.todolist.ui.theme.taskColorSymbol
import com.example.todolist.util.VoiceAndShareHelper
import com.example.todolist.util.formatTaskDate

/**
 * Componente modularizado y memoizado para tarjetas de tarea (`TaskCardComponent`).
 * Evita recálculos innecesarios de colores, fechas, bordes y subtareas durante el desplazamiento en listas.
 */
@Composable
fun TaskCardComponent(
    theme: AppThemePalette,
    task: TodoTask,
    languageCode: String = "es",
    colorblindMode: ColorblindMode = ColorblindMode.NONE,
    highContrast: Boolean = false,
    dyslexiaFriendly: Boolean = false,
    largeTouchTargets: Boolean = false,
    showOrderingControls: Boolean = false,
    blockerTaskTitle: String? = null,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val accent = remember(task.colorHex, colorblindMode) {
        taskAccent(task.colorHex, colorblindMode)
    }
    val priorityEnum = remember(task.priority) {
        TaskPriority.fromLevel(task.priority)
    }
    val prioColor = remember(task.priority, colorblindMode) {
        priorityColor(task.priority, colorblindMode)
    }
    val isHighOrCritical = task.priority >= TaskPriority.HIGH.level

    val categoryLabel = if (task.category in BuiltInTaskCategories) {
        translatedUiString(task.category)
    } else {
        task.category
    }

    val borderAccent = remember(isHighOrCritical, task.isCompleted, theme.isDark, task.priority, colorblindMode, prioColor, accent) {
        if (isHighOrCritical && !task.isCompleted) {
            if (theme.isDark && task.priority == TaskPriority.CRITICAL.level)
                adaptColorForColorblindMode(CrimsonHighlight, colorblindMode)
            else prioColor
        } else accent
    }

    val symbol = remember(task.colorHex) { taskColorSymbol(task.colorHex) }
    val colorName = translatedUiString(remember(task.colorHex) { taskColorName(task.colorHex) })
    val letterSpace = if (dyslexiaFriendly) 0.8.sp else 0.sp
    val lineH = if (dyslexiaFriendly) 22.sp else 18.sp
    val actionTargetSize = if (largeTouchTargets) 52.dp else 36.dp

    val subtasks = task.subtasks
    val completedSubtasks = remember(task.subtasksJson) {
        subtasks.count { it.isCompleted }
    }
    val attachmentPaths = task.attachmentPaths
    val hasNoteText = remember(task.description) {
        task.description.isNotBlank() &&
            !task.description.equals("Sin notas adicionales.", ignoreCase = true) &&
            !task.description.equals("Creada con Entrada Inteligente NLP", ignoreCase = true)
    }
    var previewModalImagePath by remember { mutableStateOf<String?>(null) }

    val formattedDateAndTime = remember(task.dueDate, task.time, languageCode) {
        "${formatTaskDate(task.dueDate, languageCode)} · ${task.time}"
    }

    val cardBorder: BorderStroke? = remember(highContrast, theme.borderStyle, borderAccent, isHighOrCritical, task.isCompleted) {
        when {
            highContrast || theme.borderStyle == BorderStyleMode.STRONG -> BorderStroke(
                width = 2.4.dp,
                color = borderAccent
            )
            theme.borderStyle == BorderStyleMode.NONE -> null
            theme.borderStyle == BorderStyleMode.SUBTLE -> BorderStroke(
                width = 0.8.dp,
                color = borderAccent.copy(alpha = if (isHighOrCritical && !task.isCompleted) 0.45f else 0.22f)
            )
            else -> BorderStroke(
                width = 1.4.dp,
                color = borderAccent.copy(alpha = if (isHighOrCritical && !task.isCompleted) 0.85f else 0.55f)
            )
        }
    }

    Card(
        shape = RoundedCornerShape(theme.cornerRadiusDp.dp),
        colors = CardDefaults.cardColors(containerColor = theme.cardColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = if (task.isPinned) 5.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (largeTouchTargets) 16.dp else 14.dp,
                    vertical = if (largeTouchTargets) 16.dp else 12.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(if (colorblindMode != ColorblindMode.NONE) 18.dp else 6.dp)
                        .height(if (largeTouchTargets) 56.dp else 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                ) {
                    if (colorblindMode != ColorblindMode.NONE) {
                        Text(
                            text = symbol,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier.size(actionTargetSize),
                    contentAlignment = Alignment.Center
                ) {
                    Checkbox(
                        checked = task.isCompleted,
                        onCheckedChange = {
                            if (blockerTaskTitle != null && !task.isCompleted) {
                                Toast.makeText(
                                    context,
                                    "⛓️ Tarea bloqueada: completa primero '$blockerTaskTitle'",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                onToggle()
                            }
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = accent,
                            uncheckedColor = if (blockerTaskTitle != null) DangerRed else accent,
                            checkmarkColor = Color.White
                        )
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (task.isPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = translatedUiString("Fijada"),
                                tint = theme.primaryAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = task.title,
                            fontSize = if (largeTouchTargets) 17.sp else 16.sp,
                            letterSpacing = letterSpace,
                            lineHeight = lineH,
                            fontWeight = if (dyslexiaFriendly || isHighOrCritical) FontWeight.ExtraBold else FontWeight.Bold,
                            color = if (task.isCompleted) theme.textSecondary else theme.textPrimary,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        Surface(
                            color = accent.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = if (highContrast) BorderStroke(1.dp, accent) else null
                        ) {
                            Text(
                                text = if (colorblindMode != ColorblindMode.NONE)
                                    "$symbol $categoryLabel ($colorName)"
                                else
                                    "$symbol $categoryLabel",
                                color = accent,
                                fontSize = 10.sp,
                                letterSpacing = letterSpace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        Surface(
                            color = prioColor.copy(alpha = if (isHighOrCritical) 0.22f else 0.12f),
                            shape = RoundedCornerShape(6.dp),
                            border = if (isHighOrCritical || highContrast) BorderStroke(1.dp, prioColor) else null
                        ) {
                            AutoTranslatedText(
                                text = "${priorityEnum.badgeSymbol} ${priorityEnum.labelEs}",
                                color = prioColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }

                        if (task.assignee.isNotBlank() && !task.assignee.equals("Solo a mí", ignoreCase = true)) {
                            Surface(
                                color = theme.secondaryAccent,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.clickable {
                                    VoiceAndShareHelper.shareTaskViaIntent(context, task)
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = task.assignee,
                                        color = theme.primaryAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.Default.Share,
                                        contentDescription = translatedUiString("Enviar por WhatsApp al responsable"),
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(10.dp)
                                    )
                                }
                            }
                        }

                        if (task.recurrence != "NONE") {
                            val rec = remember(task.recurrence) { TaskRecurrence.fromCode(task.recurrence) }
                            Surface(
                                color = theme.secondaryAccent,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    AutoTranslatedText(
                                        text = rec.labelEs,
                                        color = theme.primaryAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (task.focusMinutes > 0) {
                            Surface(
                                color = theme.secondaryAccent,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${task.focusMinutes}m",
                                        color = theme.primaryAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (attachmentPaths.isNotEmpty()) {
                            Surface(
                                color = theme.secondaryAccent,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = theme.primaryAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    if (attachmentPaths.size == 1) {
                                        AutoTranslatedText(
                                            text = "Foto",
                                            color = theme.primaryAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        AutoTranslatedTemplate(
                                            "{0} fotos",
                                            attachmentPaths.size.toString(),
                                            color = theme.primaryAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (blockerTaskTitle != null && !task.isCompleted) {
                            Surface(
                                color = DangerRed.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, DangerRed)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = DangerRed,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    AutoTranslatedTemplate(
                                        "⛓️ Bloqueada por: {0}",
                                        blockerTaskTitle,
                                        color = DangerRed,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = formattedDateAndTime,
                        fontSize = 11.sp,
                        letterSpacing = letterSpace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = theme.textSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onTogglePin != null) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.size(actionTargetSize)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = translatedUiString("Fijar tarea"),
                                tint = if (task.isPinned) theme.primaryAccent else theme.textSecondary.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(actionTargetSize)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = translatedUiString("Enviar a Papelera"),
                            tint = theme.textSecondary
                        )
                    }
                }
            }

            if (hasNoteText || attachmentPaths.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.bgColor.copy(alpha = 0.7f),
                    border = BorderStroke(0.8.dp, theme.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasNoteText) {
                            Text(
                                text = task.description,
                                fontSize = 12.sp,
                                color = theme.textSecondary,
                                letterSpacing = letterSpace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (attachmentPaths.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                attachmentPaths.forEachIndexed { idx, imgPath ->
                                    val thumb = rememberCachedImageBitmap(
                                        imagePath = imgPath,
                                        maxDimensionPx = 220
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(width = 66.dp, height = 52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(theme.cardColor)
                                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                            .clickable { previewModalImagePath = imgPath }
                                    ) {
                                        if (thumb != null) {
                                            Image(
                                                bitmap = thumb,
                                                contentDescription = "Imagen ${idx + 1} de la nota",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (subtasks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val progress = completedSubtasks.toFloat() / subtasks.size.toFloat()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = accent,
                        trackColor = theme.surfaceBorder,
                        strokeCap = StrokeCap.Round
                    )
                    AutoTranslatedTemplate(
                        "✓ {0}/{1} subtareas",
                        completedSubtasks.toString(),
                        subtasks.size.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            if (showOrderingControls && (onMoveUp != null || onMoveDown != null)) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoTranslatedText(
                        text = "Posición manual:",
                        fontSize = 11.sp,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { onMoveUp?.invoke() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = translatedUiString("Subir"), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        AutoTranslatedText("Subir", fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    OutlinedButton(
                        onClick = { onMoveDown?.invoke() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = translatedUiString("Bajar"), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        AutoTranslatedText("Bajar", fontSize = 10.sp)
                    }
                }
            }
        }
    }

    if (previewModalImagePath != null) {
        NoteImagePreviewDialog(
            theme = theme,
            imagePath = previewModalImagePath!!,
            noteText = task.description,
            onDismiss = { previewModalImagePath = null }
        )
    }
}
