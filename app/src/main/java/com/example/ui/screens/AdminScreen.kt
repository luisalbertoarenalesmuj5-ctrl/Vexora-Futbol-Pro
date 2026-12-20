package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SportChannel
import com.example.data.util.DateTimeHelper
import com.example.ui.VexoraUiState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.LiveRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated
import com.example.ui.theme.PitchSurfaceHigh
import com.example.ui.theme.SlateWhite

@Composable
fun AdminScreen(
    state: VexoraUiState,
    onSetupPin: (pin: String, confirmPin: String) -> Unit,
    onVerifyPin: (pin: String) -> Unit,
    onLock: () -> Unit,
    onResetPin: () -> Unit,
    onAddAnnouncement: (title: String, body: String, priority: String) -> Unit,
    onDeleteAnnouncement: (Long) -> Unit,
    onPinFeaturedMatch: (String?) -> Unit,
    onToggleChannelEnabled: (SportChannel) -> Unit,
    onToggleChannelVerified: (SportChannel) -> Unit,
    onDeleteChannel: (SportChannel) -> Unit,
    onClearAuditLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isAdminUnlocked) {
        AdminLockGate(
            hasPinConfigured = state.settings.hasAdminPin,
            message = state.adminAuthMessage,
            isError = state.adminAuthIsError,
            onSetupPin = onSetupPin,
            onVerifyPin = onVerifyPin,
            modifier = modifier,
        )
    } else {
        AdminDashboardContent(
            state = state,
            onLock = onLock,
            onResetPin = onResetPin,
            onAddAnnouncement = onAddAnnouncement,
            onDeleteAnnouncement = onDeleteAnnouncement,
            onPinFeaturedMatch = onPinFeaturedMatch,
            onToggleChannelEnabled = onToggleChannelEnabled,
            onToggleChannelVerified = onToggleChannelVerified,
            onDeleteChannel = onDeleteChannel,
            onClearAuditLogs = onClearAuditLogs,
            modifier = modifier,
        )
    }
}

@Composable
private fun AdminLockGate(
    hasPinConfigured: Boolean,
    message: String?,
    isError: Boolean,
    onSetupPin: (String, String) -> Unit,
    onVerifyPin: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = PitchSurfaceElevated,
            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(NeonGreenSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Acceso protegido",
                        tint = NeonGreen,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = if (hasPinConfigured) "PANEL ADMIN PROTEGIDO" else "CONFIGURAR PIN SEGURO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BroadcastWhite,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (hasPinConfigured) {
                        "Ingresa tu PIN administrativo (protegido con hash SHA-256 + sal y bloqueo ante intentos fallidos)."
                    } else {
                        "Crea un PIN numérico de 4 a 8 dígitos para proteger la gestión de avisos, canales autorizados y partidos destacados."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedAsh,
                    textAlign = TextAlign.Center,
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pin = it },
                    label = { Text(if (hasPinConfigured) "PIN administrativo" else "Nuevo PIN (4-8 dígitos)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = vexoraTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (!hasPinConfigured) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirmar PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = vexoraTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!message.isNullOrBlank()) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) LiveRed else NeonGreen,
                        textAlign = TextAlign.Center,
                    )
                }

                Button(
                    onClick = {
                        if (hasPinConfigured) onVerifyPin(pin) else onSetupPin(pin, confirmPin)
                        pin = ""
                        confirmPin = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = if (hasPinConfigured) Icons.Filled.LockOpen else Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasPinConfigured) "DESBLOQUEAR PANEL" else "GUARDAR PIN Y ENTRAR",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminDashboardContent(
    state: VexoraUiState,
    onLock: () -> Unit,
    onResetPin: () -> Unit,
    onAddAnnouncement: (String, String, String) -> Unit,
    onDeleteAnnouncement: (Long) -> Unit,
    onPinFeaturedMatch: (String?) -> Unit,
    onToggleChannelEnabled: (SportChannel) -> Unit,
    onToggleChannelVerified: (SportChannel) -> Unit,
    onDeleteChannel: (SportChannel) -> Unit,
    onClearAuditLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annAlert by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = NeonGreenSoft,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NeonGreen)
                        Column {
                            Text("SESIÓN SEGURA ACTIVA", fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonGreen)
                            Text("Auto-bloqueo por inactividad en 10 min", style = MaterialTheme.typography.bodySmall, color = SlateWhite)
                        }
                    }
                    OutlinedButton(
                        onClick = onLock,
                        border = BorderStroke(1.dp, NeonGreen),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Bloquear", color = NeonGreen, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Announcements manager
        item {
            SectionHeader(title = "Avisos en Inicio", subtitle = "Publica notificaciones visibles para los usuarios")
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, PitchBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = annTitle,
                        onValueChange = { annTitle = it },
                        label = { Text("Título del aviso") },
                        singleLine = true,
                        colors = vexoraTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = annBody,
                        onValueChange = { annBody = it },
                        label = { Text("Mensaje") },
                        colors = vexoraTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(
                                checked = annAlert,
                                onCheckedChange = { annAlert = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = NeonGreen, checkedThumbColor = ObsidianBlack),
                            )
                            Text("Prioridad alta", style = MaterialTheme.typography.bodySmall, color = SlateWhite)
                        }
                        Button(
                            onClick = {
                                onAddAnnouncement(annTitle, annBody, if (annAlert) "ALERT" else "INFO")
                                annTitle = ""
                                annBody = ""
                            },
                            enabled = annTitle.isNotBlank() && annBody.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Publicar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        items(state.announcements, key = { "ann_${it.id}" }) { ann ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = PitchSurfaceHigh,
                border = BorderStroke(1.dp, PitchBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ann.title, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MutedAsh)
                    }
                    IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar aviso", tint = LiveRed)
                    }
                }
            }
        }

        // Pin Featured Match
        item {
            SectionHeader(
                title = "Partido destacado",
                subtitle = if (state.settings.featuredMatchId == null) "Modo automático" else "Fijado manualmente",
                actionLabel = if (state.settings.featuredMatchId != null) "Auto" else null,
                onActionClick = { onPinFeaturedMatch(null) },
            )
        }
        items(state.matches.take(5), key = { "pin_${it.id}" }) { match ->
            val isPinned = state.settings.featuredMatchId == match.id
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isPinned) NeonGreenSoft else PitchSurfaceElevated,
                border = BorderStroke(1.dp, if (isPinned) NeonGreen else PitchBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${match.flagEmoji} ${match.homeShort} vs ${match.awayShort}", style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                        Text(match.leagueName, style = MaterialTheme.typography.bodySmall, color = MutedAsh)
                    }
                    IconButton(onClick = { onPinFeaturedMatch(if (isPinned) null else match.id) }) {
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Fijar partido en Inicio",
                            tint = if (isPinned) NeonGreen else MutedAsh,
                        )
                    }
                }
            }
        }

        // Channels Management
        item {
            SectionHeader(
                title = "Gestión de canales",
                subtitle = "${state.channels.size} canales registrados",
            )
        }
        if (state.channels.isEmpty()) {
            item {
                Text(
                    "Importa listas M3U desde la sección Canales para verificarlas o habilitarlas aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedAsh,
                )
            }
        } else {
            items(state.channels, key = { "adm_ch_${it.id}" }) { ch ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PitchSurfaceElevated,
                    border = BorderStroke(1.dp, PitchBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ch.sourceLabel, fontFamily = MonoFontFamily, fontSize = 10.sp, color = MutedAsh)
                        }
                        IconButton(onClick = { onToggleChannelVerified(ch) }) {
                            Icon(
                                Icons.Filled.VerifiedUser,
                                contentDescription = "Marcar como verificado",
                                tint = if (ch.isVerified) NeonGreen else MutedAsh,
                            )
                        }
                        Switch(
                            checked = ch.isEnabled,
                            onCheckedChange = { onToggleChannelEnabled(ch) },
                            colors = SwitchDefaults.colors(checkedTrackColor = NeonGreen, checkedThumbColor = ObsidianBlack),
                        )
                        IconButton(onClick = { onDeleteChannel(ch) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = LiveRed)
                        }
                    }
                }
            }
        }

        // Security Audit Logs
        item {
            SectionHeader(
                title = "Auditoría de seguridad",
                subtitle = "Últimas acciones administrativas registradas",
                actionLabel = if (state.auditLogs.isNotEmpty()) "Limpiar" else null,
                onActionClick = onClearAuditLogs,
            )
        }
        items(state.auditLogs.take(12), key = { "log_${it.id}" }) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(log.action, fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonGreen)
                    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = SlateWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = DateTimeHelper.formatTimestamp(log.timestampMs, state.settings.timezoneId),
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = MutedAsh,
                )
            }
        }

        item {
            TextButton(
                onClick = onResetPin,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Restablecer PIN administrativo", color = LiveRed)
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}
