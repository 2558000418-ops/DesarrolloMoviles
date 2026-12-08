package com.example.todolist.ui.screens

import com.example.todolist.ui.components.translatedUiString

import com.example.todolist.ui.components.AutoTranslatedText
import com.example.todolist.ui.components.AutoTranslatedTemplate

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.todolist.R
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.todolist.model.UserAccount
import com.example.todolist.ui.components.UserAvatarComponent
import com.example.todolist.ui.theme.AccentGreen
import com.example.todolist.ui.theme.AppThemePalette
import com.example.todolist.ui.theme.AvailableThemes
import com.example.todolist.ui.theme.DangerRed
import com.example.todolist.ui.theme.appTextFieldColors
import com.example.todolist.util.CredentialHasher

@Composable
fun AuthAndUserPickerScreen(
    theme: AppThemePalette,
    savedUsers: List<UserAccount>,
    onSelectSavedUser: (UserAccount) -> Unit,
    onDeleteSavedUser: (UserAccount) -> Unit,
    onLoginAttempt: suspend (String, String) -> Boolean,
    onRegisterAttempt: suspend (String, String, String) -> Boolean,
    onGoogleSignIn: suspend (googleEmail: String, displayName: String?) -> Boolean = { _, _ -> false },
    initialServerUrl: String = "",
    onServerUrlChanged: (String) -> Unit = {},
    onTestServerConnection: suspend (String) -> Pair<Boolean, String> = { true to "" }
) {
    val coroutineScope = rememberCoroutineScope()
    var showSavedAccountsList by remember(savedUsers.size) {
        mutableStateOf(savedUsers.isNotEmpty())
    }
    var isLoginMode by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var serverIpUrl by remember(initialServerUrl) { mutableStateOf(initialServerUrl) }
    var showServerSection by remember { mutableStateOf(initialServerUrl.isNotBlank()) }
    var serverTestFeedback by remember { mutableStateOf("") }
    var serverTestOk by remember { mutableStateOf(false) }
    var isTestingServer by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    var pendingPinUser by remember { mutableStateOf<UserAccount?>(null) }
    var pendingDeleteUser by remember { mutableStateOf<UserAccount?>(null) }
    var isCheckingPin by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var pinErrorMsg by remember { mutableStateOf("") }

    var showGoogleManualDialog by remember { mutableStateOf(false) }
    var googleDraftEmail by remember { mutableStateOf("") }
    var googleDraftName by remember { mutableStateOf("") }
    var googleDialogError by remember { mutableStateOf("") }

    // Selector nativo de cuentas Google del sistema Android (sin requerir permisos peligrosos)
    val googleAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val selectedEmail = result.data
                ?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
                ?.trim()
                .orEmpty()
            if (selectedEmail.isNotBlank()) {
                val existingWithPin = savedUsers.firstOrNull {
                    it.email.equals(selectedEmail, ignoreCase = true) && !it.pinCode.isNullOrBlank()
                }
                if (existingWithPin != null) {
                    pendingPinUser = existingWithPin
                    enteredPin = ""
                    pinErrorMsg = ""
                } else {
                    coroutineScope.launch {
                        isSubmitting = true
                        errorMsg = ""
                        val ok = runCatching { onGoogleSignIn(selectedEmail, null) }.getOrDefault(false)
                        if (!ok) {
                            errorMsg = "No se pudo vincular la cuenta de Google seleccionada."
                        }
                        isSubmitting = false
                    }
                }
            }
        } else {
            // Si el dispositivo no tiene cuenta Google configurada o se canceló el selector nativo,
            // abrimos el cuadro rápido para ingresar o confirmar el correo de Google
            googleDialogError = ""
            showGoogleManualDialog = true
        }
    }

    fun launchGoogleSignInFlow() {
        runCatching {
            @Suppress("DEPRECATION")
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
            googleAccountPickerLauncher.launch(intent)
        }.onFailure {
            googleDialogError = ""
            showGoogleManualDialog = true
        }
    }

    if (pendingPinUser != null) {
        val targetUser = pendingPinUser!!
        AlertDialog(
            onDismissRequest = {
                if (!isCheckingPin) {
                    pendingPinUser = null
                    enteredPin = ""
                    pinErrorMsg = ""
                }
            },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedTemplate(
                    "PIN para el perfil de {0}",
                    targetUser.name,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoTranslatedText(text = "Ingresa el PIN de 4 dígitos para acceder a este perfil:",
                        fontSize = 13.sp,
                        color = theme.textSecondary
                    )
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = {
                            if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                enteredPin = it
                                pinErrorMsg = ""
                            }
                        },
                        label = { AutoTranslatedText("PIN de 4 dígitos", color = theme.textSecondary) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        colors = appTextFieldColors(theme = theme, containerColor = theme.bgColor)
                    )
                    if (pinErrorMsg.isNotEmpty()) {
                        AutoTranslatedText(
                            text = pinErrorMsg,
                            color = DangerRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isCheckingPin,
                    onClick = {
                        val pinAttempt = enteredPin
                        val storedPin = targetUser.pinCode
                        coroutineScope.launch {
                            isCheckingPin = true
                            val matches = withContext(Dispatchers.IO) {
                                storedPin?.let { CredentialHasher.verify(pinAttempt, it) } == true
                            }
                            if (matches) {
                                pendingPinUser = null
                                enteredPin = ""
                                pinErrorMsg = ""
                                onSelectSavedUser(targetUser)
                            } else {
                                pinErrorMsg = "PIN incorrecto. Inténtalo de nuevo."
                            }
                            isCheckingPin = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Desbloquear", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isCheckingPin,
                    onClick = {
                        pendingPinUser = null
                        enteredPin = ""
                        pinErrorMsg = ""
                    }
                ) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }

    pendingDeleteUser?.let { targetUser ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            containerColor = theme.cardColor,
            title = {
                AutoTranslatedText(
                    text = "Eliminar perfil y datos locales",
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary
                )
            },
            text = {
                AutoTranslatedTemplate(
                    "Se borrarán del dispositivo el perfil de {0}, sus tareas y las fotos guardadas. No se puede deshacer.",
                    targetUser.name,
                    color = theme.textSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSavedUser(targetUser)
                        pendingDeleteUser = null
                    }
                ) {
                    AutoTranslatedText("Eliminar perfil", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }

    if (showGoogleManualDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showGoogleManualDialog = false },
            containerColor = theme.cardColor,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleBrandGIcon(modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    AutoTranslatedText(
                        text = "Vincular cuenta de Google",
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AutoTranslatedText(
                        text = "Ingresa tu correo de Google para crear o abrir tu perfil automáticamente y vincularlo para sincronización:",
                        fontSize = 12.sp,
                        color = theme.textSecondary
                    )
                    OutlinedTextField(
                        value = googleDraftEmail,
                        onValueChange = {
                            googleDraftEmail = it
                            googleDialogError = ""
                        },
                        label = { AutoTranslatedText("Correo de Google (ej. user@gmail.com)", color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = appTextFieldColors(theme = theme, containerColor = theme.bgColor)
                    )
                    OutlinedTextField(
                        value = googleDraftName,
                        onValueChange = { googleDraftName = it },
                        label = { AutoTranslatedText("Tu nombre (opcional)", color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = appTextFieldColors(theme = theme, containerColor = theme.bgColor)
                    )
                    if (googleDialogError.isNotEmpty()) {
                        AutoTranslatedText(
                            text = googleDialogError,
                            color = DangerRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val rawEmail = googleDraftEmail.trim().lowercase()
                        val finalEmail = if (rawEmail.isNotBlank() && !rawEmail.contains("@")) {
                            "$rawEmail@gmail.com"
                        } else rawEmail
                        if (finalEmail.isBlank() || !finalEmail.contains("@")) {
                            googleDialogError = "Escribe un correo de Google válido."
                        } else {
                            val existingWithPin = savedUsers.firstOrNull {
                                it.email.equals(finalEmail, ignoreCase = true) && !it.pinCode.isNullOrBlank()
                            }
                            if (existingWithPin != null) {
                                showGoogleManualDialog = false
                                pendingPinUser = existingWithPin
                                enteredPin = ""
                                pinErrorMsg = ""
                            } else {
                                coroutineScope.launch {
                                    isSubmitting = true
                                    val ok = runCatching {
                                        onGoogleSignIn(finalEmail, googleDraftName.trim().takeIf { it.isNotBlank() })
                                    }.getOrDefault(false)
                                    isSubmitting = false
                                    if (ok) {
                                        showGoogleManualDialog = false
                                    } else {
                                        googleDialogError = "No se pudo vincular la cuenta de Google."
                                    }
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
                ) {
                    AutoTranslatedText("Continuar con Google", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSubmitting,
                    onClick = { showGoogleManualDialog = false }
                ) {
                    AutoTranslatedText("Cancelar", color = theme.textSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.bgColor)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, theme.primaryAccent.copy(alpha = 0.45f)),
            modifier = Modifier.size(92.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_kairos_logo),
                contentDescription = "Logo de Kairós",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = theme.primaryAccent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.4f))
        ) {
            Text(
                text = "KAIRÓS • AGENDA & FOCUS",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.1.sp,
                color = theme.primaryAccent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (showSavedAccountsList && savedUsers.isNotEmpty()) {
            AutoTranslatedText(text = "Perfiles de este dispositivo",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            AutoTranslatedText(text = "Selecciona tu perfil o entra en un toque con tu cuenta de Google",
                fontSize = 13.sp,
                color = theme.textSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                AutoTranslatedTemplate(
                    "PERFILES GUARDADOS ({0})", savedUsers.size.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
            ) {
                items(savedUsers, key = { it.id }) { account ->
                    val userPalette =
                        AvailableThemes.find { it.id == account.themeId } ?: AvailableThemes[0]
                    val isGoogleAccount = account.email.endsWith("@gmail.com", ignoreCase = true) ||
                        account.email.endsWith("@googlemail.com", ignoreCase = true)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = theme.cardColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!account.pinCode.isNullOrBlank()) {
                                    pendingPinUser = account
                                    enteredPin = ""
                                    pinErrorMsg = ""
                                } else {
                                    onSelectSavedUser(account)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatarComponent(
                                name = account.name,
                                imagePath = account.profileImagePath,
                                backgroundColor = userPalette.primaryAccent,
                                size = 48.dp,
                                fontSize = 20.sp
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (!account.pinCode.isNullOrBlank()) "${account.name} 🔒" else account.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary
                                    )
                                    if (isGoogleAccount) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AccentGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "G • Google",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = AccentGreen,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (account.email.endsWith("@local.invalid")) {
                                    AutoTranslatedTemplate(
                                        "Perfil local • {0}",
                                        userPalette.name,
                                        fontSize = 12.sp,
                                        color = theme.textSecondary
                                    )
                                } else {
                                    Text(
                                        text = "${account.email} • ${translatedUiString(userPalette.name)}",
                                        fontSize = 12.sp,
                                        color = theme.textSecondary
                                    )
                                }
                            }

                            IconButton(onClick = { pendingDeleteUser = account }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = translatedUiString("Eliminar sesión"),
                                    tint = theme.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            GoogleSignInButton(
                theme = theme,
                enabled = !isSubmitting,
                onClick = { launchGoogleSignInFlow() }
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    isLoginMode = false
                    name = ""
                    email = ""
                    password = ""
                    errorMsg = ""
                    showSavedAccountsList = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, theme.primaryAccent),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.primaryAccent)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                AutoTranslatedText(text = "Crear perfil con correo y contraseña",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            AutoTranslatedText(
                text = if (isLoginMode) "Iniciar Sesión" else "Agregar Nuevo Usuario",
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            AutoTranslatedText(
                text = "Conecta tu cuenta de Google en 1 toque o usa tu correo",
                fontSize = 13.sp,
                color = theme.textSecondary
            )

            Spacer(modifier = Modifier.height(16.dp))

            GoogleSignInButton(
                theme = theme,
                enabled = !isSubmitting,
                onClick = { launchGoogleSignInFlow() }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = theme.surfaceBorder.copy(alpha = 0.4f))
                AutoTranslatedText(
                    text = "o con correo y contraseña",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.textSecondary
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = theme.surfaceBorder.copy(alpha = 0.4f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.surfaceBorder)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isLoginMode) theme.cardColor else Color.Transparent)
                        .clickable {
                            isLoginMode = false
                            errorMsg = ""
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AutoTranslatedText(text = "Nuevo Usuario",
                        fontWeight = FontWeight.SemiBold,
                        color = if (!isLoginMode) theme.primaryAccent else theme.textSecondary,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isLoginMode) theme.cardColor else Color.Transparent)
                        .clickable {
                            isLoginMode = true
                            errorMsg = ""
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AutoTranslatedText(text = "Ya tengo cuenta",
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLoginMode) theme.primaryAccent else theme.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (!isLoginMode) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { AutoTranslatedText("Nombre del usuario", color = theme.textSecondary) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = theme.primaryAccent
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = appTextFieldColors(theme = theme, containerColor = theme.cardColor)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { AutoTranslatedText("Correo electrónico", color = theme.textSecondary) },
                leadingIcon = {
                    Icon(
                        Icons.Default.Email,
                        contentDescription = null,
                        tint = theme.primaryAccent
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = appTextFieldColors(theme = theme, containerColor = theme.cardColor)
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { AutoTranslatedText("Contraseña", color = theme.textSecondary) },
                leadingIcon = {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = theme.primaryAccent
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = appTextFieldColors(theme = theme, containerColor = theme.cardColor)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tarjeta para conectar con servidor local en PC por IP o servidor remoto
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = theme.cardColor,
                border = BorderStroke(1.dp, theme.surfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showServerSection = !showServerSection },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            AutoTranslatedText(
                                text = "Servidor HTTP / IP de PC (TodoListServer)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = theme.primaryAccent
                            )
                            AutoTranslatedText(
                                text = if (serverIpUrl.isNotBlank())
                                    "Activo: $serverIpUrl"
                                else
                                    "Opcional: guarda usuarios y sube datos a tu PC o servidor remoto",
                                fontSize = 11.sp,
                                color = theme.textSecondary
                            )
                        }
                        Text(
                            text = if (showServerSection) "▲" else "▼",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.primaryAccent
                        )
                    }

                    if (showServerSection) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = serverIpUrl,
                            onValueChange = {
                                serverIpUrl = it
                                onServerUrlChanged(it)
                                serverTestFeedback = ""
                            },
                            label = { AutoTranslatedText("IP o URL del servidor (http:// o https://)", color = theme.textSecondary) },
                            placeholder = { Text(com.example.todolist.data.remote.TaskSyncClient.FALLBACK_PC_WIFI_URL, fontSize = 12.sp, color = theme.textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = appTextFieldColors(theme = theme, containerColor = theme.bgColor)
                        )
                        val isHttpWithoutS = remember(serverIpUrl) {
                            val clean = serverIpUrl.trim()
                            clean.isNotBlank() && !clean.startsWith("https://", ignoreCase = true)
                        }
                        if (isHttpWithoutS) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AutoTranslatedText(
                                    text = "Aviso de seguridad: Esta dirección usa HTTP (sin HTTPS). Se permite el acceso para servidores locales o por IP, pero ten en cuenta que conectarse sin HTTPS puede tener riesgos si usas una red pública.",
                                    fontSize = 11.sp,
                                    color = theme.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                enabled = !isTestingServer,
                                onClick = {
                                    coroutineScope.launch {
                                        isTestingServer = true
                                        serverTestFeedback = "Buscando PC en la red Wi-Fi..."
                                        val (foundUrl, msg) = com.example.todolist.data.remote.TaskSyncClient.discoverLocalServer()
                                        if (!foundUrl.isNullOrBlank()) {
                                            serverIpUrl = foundUrl
                                            onServerUrlChanged(foundUrl)
                                            serverTestOk = true
                                        } else {
                                            serverIpUrl = com.example.todolist.data.remote.TaskSyncClient.FALLBACK_PC_WIFI_URL
                                            onServerUrlChanged(serverIpUrl)
                                            serverTestOk = false
                                        }
                                        serverTestFeedback = msg
                                        isTestingServer = false
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("Buscar PC", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    serverIpUrl = "http://10.0.2.2:8080"
                                    onServerUrlChanged(serverIpUrl)
                                    serverTestFeedback = ""
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text("Emulador PC", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                enabled = !isTestingServer && serverIpUrl.isNotBlank(),
                                onClick = {
                                    coroutineScope.launch {
                                        isTestingServer = true
                                        onServerUrlChanged(serverIpUrl)
                                        val (ok, msg) = onTestServerConnection(serverIpUrl)
                                        serverTestOk = ok
                                        serverTestFeedback = msg
                                        isTestingServer = false
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                AutoTranslatedText(
                                    text = if (isTestingServer) "..." else "Probar IP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        if (serverTestFeedback.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = serverTestFeedback,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (serverTestOk) AccentGreen else DangerRed
                            )
                        }
                    }
                }
            }

            if (errorMsg.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                AutoTranslatedText(
                    text = errorMsg,
                    color = DangerRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isLoginMode) {
                        if (email.isBlank() || password.isBlank()) {
                            errorMsg = "Por favor ingresa tu correo y contraseña."
                        } else {
                            coroutineScope.launch {
                                isSubmitting = true
                                errorMsg = ""
                                val ok = try {
                                    onLoginAttempt(email, password)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    false
                                }
                                if (!ok) errorMsg = "Credenciales incorrectas o usuario no encontrado."
                                isSubmitting = false
                            }
                        }
                    } else {
                        if (name.isBlank() || email.isBlank() || password.isBlank()) {
                            errorMsg = "Completa todos los campos para registrar al usuario."
                        } else {
                            coroutineScope.launch {
                                isSubmitting = true
                                errorMsg = ""
                                val ok = try {
                                    onRegisterAttempt(name, email, password)
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    false
                                }
                                if (!ok) errorMsg = "Ese correo ya está registrado. Usa 'Ya tengo cuenta'."
                                isSubmitting = false
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent)
            ) {
                AutoTranslatedText(
                    text = if (isLoginMode) "Entrar a mi Cuenta" else "Guardar Usuario y Entrar",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            if (savedUsers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(onClick = {
                    errorMsg = ""
                    showSavedAccountsList = true
                }) {
                    AutoTranslatedText(text = "← Volver a la lista de usuarios guardados",
                        color = theme.primaryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    theme: AppThemePalette,
    enabled: Boolean = true,
    label: String = "Continuar con Google",
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.cardColor,
        border = BorderStroke(1.5.dp, theme.primaryAccent.copy(alpha = 0.65f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                GoogleBrandGIcon(modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            AutoTranslatedText(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary
            )
        }
    }
}

/**
 * Icono vectorial multicolor de la 'G' de Google dibujado en Compose Canvas (Azul, Rojo, Amarillo y Verde).
 */
@Composable
fun GoogleBrandGIcon(modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.22f
        val diameter = size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)
        val style = Stroke(width = stroke, cap = StrokeCap.Butt)

        // Rojo superior (#EA4335)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -45f,
            sweepAngle = -115f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Amarillo izquierdo (#FBBC05)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = -160f,
            sweepAngle = -75f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Verde inferior (#34A853)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 125f,
            sweepAngle = -85f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Azul derecho (#4285F4)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = 40f,
            sweepAngle = -45f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = style
        )
        // Barra horizontal azul de la 'G'
        val cy = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, cy),
            end = Offset(size.width * 0.94f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
