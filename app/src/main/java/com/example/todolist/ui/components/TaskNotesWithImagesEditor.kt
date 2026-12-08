package com.example.todolist.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.todolist.model.parseAttachmentPaths
import com.example.todolist.model.serializeAttachmentPaths
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.appTextFieldColors
import com.example.todolist.util.saveTaskAttachmentImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Editor unificado de Notas / Descripción con soporte para adjuntar una o varias imágenes
 * directamente dentro de la nota de la actividad (tanto al crear como al editar una tarea).
 */
@Composable
fun TaskNotesWithImagesEditor(
    theme: AppThemePalette,
    accentColor: Color = theme.primaryAccent,
    description: String,
    onDescriptionChange: (String) -> Unit,
    attachmentImagePath: String?,
    onAttachmentPathChange: (String?) -> Unit,
    taskIdSeed: Int = 0,
    label: String = "Notas o descripción de la actividad",
    placeholder: String = "Escribe aquí los detalles, apuntes o instrucciones y adjunta imágenes para esta actividad...",
    minTextHeightDp: Int = 92
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val imagePaths = remember(attachmentImagePath) {
        parseAttachmentPaths(attachmentImagePath)
    }
    var isSavingImages by remember { mutableStateOf(false) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            isSavingImages = true
            coroutineScope.launch {
                val newlySaved = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        saveTaskAttachmentImage(
                            context = context,
                            uri = uri,
                            taskId = if (taskIdSeed > 0) taskIdSeed else (System.currentTimeMillis() % 100000).toInt()
                        )
                    }
                }
                isSavingImages = false
                if (newlySaved.isNotEmpty()) {
                    val combined = (imagePaths + newlySaved).distinct()
                    onAttachmentPathChange(serializeAttachmentPaths(combined))
                    Toast.makeText(
                        context,
                        "📷 Se adjuntaron ${newlySaved.size} imagen(es) en las notas",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Campo de texto de la nota/descripción
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                label = {
                    AutoTranslatedText(
                        text = label,
                        color = theme.textSecondary
                    )
                },
                placeholder = {
                    AutoTranslatedText(
                        text = placeholder,
                        fontSize = 12.sp,
                        color = theme.textSecondary.copy(alpha = 0.75f)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minTextHeightDp.dp),
                colors = appTextFieldColors(
                    theme = theme,
                    accent = accentColor,
                    containerColor = theme.cardColor
                )
            )

            // Galería de imágenes adjuntas dentro de la nota
            if (imagePaths.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.cardColor)
                        .border(1.dp, theme.surfaceBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AutoTranslatedTemplate(
                                "Imágenes en esta nota ({0})",
                                imagePaths.size.toString(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.textPrimary
                            )
                        }

                        TextButton(
                            onClick = { onAttachmentPathChange(null) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            AutoTranslatedText(
                                text = "Quitar todas",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = DangerRed
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        imagePaths.forEachIndexed { index, path ->
                            val thumbBitmap = rememberCachedImageBitmap(
                                imagePath = path,
                                maxDimensionPx = 420
                            )
                            Box(
                                modifier = Modifier
                                    .width(128.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(theme.bgColor)
                                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable { previewImagePath = path }
                            ) {
                                if (thumbBitmap != null) {
                                    Image(
                                        bitmap = thumbBitmap,
                                        contentDescription = "Imagen ${index + 1} de la nota",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = accentColor
                                        )
                                    }
                                }

                                // Etiqueta inferior "Foto #N" + icono de ampliar
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(topEnd = 8.dp),
                                    modifier = Modifier.align(Alignment.BottomStart)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${translatedUiString("Foto")} ${index + 1}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                // Botón "✕" para quitar esta imagen de la nota
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.68f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                        .size(24.dp)
                                        .clickable {
                                            val updated = imagePaths.filterIndexed { i, _ -> i != index }
                                            onAttachmentPathChange(serializeAttachmentPaths(updated))
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = translatedUiString("Quitar imagen"),
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Barra inferior dentro de la nota para adjuntar imágenes y combinar con el texto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        multiImagePickerLauncher.launch("image/*")
                    },
                    enabled = !isSavingImages,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = accentColor.copy(alpha = 0.14f),
                        contentColor = accentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (isSavingImages) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = accentColor
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    AutoTranslatedText(
                        text = if (imagePaths.isEmpty())
                            "Adjuntar imagen en la nota"
                        else
                            "Agregar otra imagen (${imagePaths.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                AutoTranslatedText(
                    text = if (imagePaths.isEmpty())
                        "Texto + imágenes"
                    else
                        "Toca una foto para ampliar",
                    fontSize = 11.sp,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (previewImagePath != null) {
        NoteImagePreviewDialog(
            theme = theme,
            imagePath = previewImagePath!!,
            noteText = description,
            onDismiss = { previewImagePath = null }
        )
    }
}

@Composable
fun NoteImagePreviewDialog(
    theme: AppThemePalette,
    imagePath: String,
    noteText: String = "",
    onDismiss: () -> Unit
) {
    val fullBitmap = rememberCachedImageBitmap(
        imagePath = imagePath,
        maxDimensionPx = 1080
    )

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = theme.cardColor),
            border = BorderStroke(1.5.dp, theme.primaryAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoTranslatedText(
                        text = "Imagen de la Nota",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = translatedUiString("Cerrar"),
                            tint = theme.textSecondary
                        )
                    }
                }

                if (fullBitmap != null) {
                    Image(
                        bitmap = fullBitmap,
                        contentDescription = translatedUiString("Vista previa de imagen adjunta"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.bgColor)
                    )
                }

                if (noteText.isNotBlank() && noteText != "Sin notas adicionales.") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.bgColor,
                        border = BorderStroke(1.dp, theme.surfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = noteText,
                            fontSize = 13.sp,
                            color = theme.textPrimary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText(
                        text = "Cerrar vista previa",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
