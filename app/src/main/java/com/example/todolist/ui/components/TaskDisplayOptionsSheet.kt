package com.example.todolist.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.model.DefaultCollaborators
import com.example.todolist.model.DueDateFilter
import com.example.todolist.model.GroupByMode
import com.example.todolist.model.SortByMode
import com.example.todolist.model.TaskViewFormat
import com.example.todolist.ui.theme.AppThemePalette

/**
 * Panel Desplegable "Mostrar" modularizado en su propio archivo de componente:
 * 1. FORMATO: Tarjetas verticales con vista previa esquemática dibujada en Compose + RadioButton (Lista, Panel, Calendario, Matriz).
 * 2. ORDEN: Agrupar (`GroupByMode`) y Ordenar (`SortByMode` con modo Inteligente por defecto).
 * 3. FILTRO: Responsable (`assignee`) y Fecha límite (`DueDateFilter`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDisplayOptionsSheet(
    theme: AppThemePalette,
    selectedFormat: TaskViewFormat,
    selectedGroupBy: GroupByMode,
    selectedSortBy: SortByMode,
    selectedAssigneeFilter: String,
    selectedDueDateFilter: DueDateFilter,
    availableAssignees: List<String> = DefaultCollaborators,
    onSelectFormat: (TaskViewFormat) -> Unit,
    onSelectGroupBy: (GroupByMode) -> Unit,
    onSelectSortBy: (SortByMode) -> Unit,
    onSelectAssigneeFilter: (String) -> Unit,
    onSelectDueDateFilter: (DueDateFilter) -> Unit,
    onDismiss: () -> Unit
) {
    var expandGroupMenu by remember { mutableStateOf(false) }
    var expandSortMenu by remember { mutableStateOf(false) }
    var expandAssigneeMenu by remember { mutableStateOf(false) }
    var expandDueDateMenu by remember { mutableStateOf(false) }

    val allAssigneeOptions = remember(availableAssignees) {
        (listOf("Todos", "Solo a mí") + availableAssignees).distinct()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = theme.cardColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                AutoTranslatedText(
                    text = "Mostrar",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            }

            AutoTranslatedText(
                text = "FORMATO",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textSecondary,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TaskViewFormat.entries.forEach { format ->
                    val chosen = selectedFormat == format
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (chosen) theme.primaryAccent.copy(alpha = 0.14f) else theme.bgColor,
                        border = BorderStroke(
                            width = if (chosen) 2.dp else 1.dp,
                            color = if (chosen) theme.primaryAccent else theme.surfaceBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectFormat(format) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FormatSchematicPreview(
                                format = format,
                                accentColor = if (chosen) theme.primaryAccent else theme.textSecondary,
                                secondaryColor = theme.surfaceBorder
                            )

                            AutoTranslatedText(
                                text = format.labelEs,
                                fontSize = 12.sp,
                                fontWeight = if (chosen) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (chosen) theme.primaryAccent else theme.textPrimary,
                                maxLines = 1
                            )

                            RadioButton(
                                selected = chosen,
                                onClick = { onSelectFormat(format) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = theme.primaryAccent,
                                    unselectedColor = theme.textSecondary
                                ),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            AutoTranslatedText(
                text = "ORDEN",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textSecondary,
                letterSpacing = 1.sp
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = theme.bgColor,
                border = BorderStroke(1.dp, theme.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandGroupMenu = !expandGroupMenu }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoTranslatedText(
                            text = "Agrupar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AutoTranslatedText(
                                text = selectedGroupBy.labelEs,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (expandGroupMenu) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = theme.textSecondary
                            )
                        }
                    }

                    if (expandGroupMenu) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GroupByMode.entries.forEach { mode ->
                                val active = selectedGroupBy == mode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) theme.primaryAccent else theme.cardColor,
                                    border = BorderStroke(1.dp, if (active) theme.primaryAccent else theme.surfaceBorder),
                                    modifier = Modifier.clickable {
                                        onSelectGroupBy(mode)
                                        expandGroupMenu = false
                                    }
                                ) {
                                    AutoTranslatedText(
                                        text = mode.labelEs,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandSortMenu = !expandSortMenu }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoTranslatedText(
                            text = "Ordenar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AutoTranslatedText(
                                text = if (selectedSortBy == SortByMode.SMART)
                                    "✨ ${selectedSortBy.labelEs}"
                                else
                                    selectedSortBy.labelEs,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (expandSortMenu) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = theme.textSecondary
                            )
                        }
                    }

                    if (expandSortMenu) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SortByMode.entries.forEach { mode ->
                                val active = selectedSortBy == mode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) theme.primaryAccent else theme.cardColor,
                                    border = BorderStroke(1.dp, if (active) theme.primaryAccent else theme.surfaceBorder),
                                    modifier = Modifier.clickable {
                                        onSelectSortBy(mode)
                                        expandSortMenu = false
                                    }
                                ) {
                                    AutoTranslatedText(
                                        text = if (mode == SortByMode.SMART) "✨ ${mode.labelEs}" else mode.labelEs,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AutoTranslatedText(
                text = "FILTRO",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textSecondary,
                letterSpacing = 1.sp
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = theme.bgColor,
                border = BorderStroke(1.dp, theme.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandAssigneeMenu = !expandAssigneeMenu }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoTranslatedText(
                            text = "Responsable",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = translatedUiString(selectedAssigneeFilter),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (expandAssigneeMenu) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = theme.textSecondary
                            )
                        }
                    }

                    if (expandAssigneeMenu) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            allAssigneeOptions.forEach { person ->
                                val active = selectedAssigneeFilter.equals(person, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) theme.primaryAccent else theme.cardColor,
                                    border = BorderStroke(1.dp, if (active) theme.primaryAccent else theme.surfaceBorder),
                                    modifier = Modifier.clickable {
                                        onSelectAssigneeFilter(person)
                                        expandAssigneeMenu = false
                                    }
                                ) {
                                    Text(
                                        text = "👤 ${translatedUiString(person)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = theme.surfaceBorder.copy(alpha = 0.35f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandDueDateMenu = !expandDueDateMenu }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AutoTranslatedText(
                            text = "Fecha límite",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AutoTranslatedText(
                                text = selectedDueDateFilter.labelEs,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryAccent
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (expandDueDateMenu) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = theme.textSecondary
                            )
                        }
                    }

                    if (expandDueDateMenu) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DueDateFilter.entries.forEach { filter ->
                                val active = selectedDueDateFilter == filter
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) theme.primaryAccent else theme.cardColor,
                                    border = BorderStroke(1.dp, if (active) theme.primaryAccent else theme.surfaceBorder),
                                    modifier = Modifier.clickable {
                                        onSelectDueDateFilter(filter)
                                        expandDueDateMenu = false
                                    }
                                ) {
                                    AutoTranslatedText(
                                        text = filter.labelEs,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Color.White else theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun FormatSchematicPreview(
    format: TaskViewFormat,
    accentColor: Color,
    secondaryColor: Color
) {
    Canvas(
        modifier = Modifier
            .width(56.dp)
            .height(42.dp)
    ) {
        val w = size.width
        val h = size.height
        when (format) {
            TaskViewFormat.LIST -> {
                for (row in 0..2) {
                    val y = 6f + row * 12f
                    drawCircle(
                        color = accentColor,
                        radius = 3.5f,
                        center = Offset(7f, y + 3.5f)
                    )
                    drawRoundRect(
                        color = if (row == 0) accentColor else secondaryColor,
                        topLeft = Offset(15f, y),
                        size = Size(w - 19f, 7f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
            }
            TaskViewFormat.BOARD -> {
                val colW = (w - 12f) / 3f
                for (col in 0..2) {
                    val x = col * (colW + 6f)
                    val colH = when (col) {
                        0 -> h - 4f
                        1 -> h * 0.72f
                        else -> h * 0.88f
                    }
                    drawRoundRect(
                        color = if (col == 0) accentColor else secondaryColor,
                        topLeft = Offset(x, 2f),
                        size = Size(colW, colH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
            TaskViewFormat.CALENDAR -> {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(2f, 2f),
                    size = Size(w - 4f, 8f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                val cellW = (w - 12f) / 3f
                val cellH = (h - 18f) / 2f
                for (r in 0..1) {
                    for (c in 0..2) {
                        drawRoundRect(
                            color = if (r == 0 && c == 1) accentColor else secondaryColor,
                            topLeft = Offset(2f + c * (cellW + 4f), 14f + r * (cellH + 4f)),
                            size = Size(cellW, cellH),
                            cornerRadius = CornerRadius(2.5f, 2.5f)
                        )
                    }
                }
            }
            TaskViewFormat.MATRIX -> {
                val boxW = (w - 8f) / 2f
                val boxH = (h - 8f) / 2f
                for (r in 0..1) {
                    for (c in 0..1) {
                        drawRoundRect(
                            color = if (r == 0 && c == 0) accentColor else secondaryColor,
                            topLeft = Offset(c * (boxW + 6f), r * (boxH + 6f)),
                            size = Size(boxW, boxH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }
            }
        }
    }
}
