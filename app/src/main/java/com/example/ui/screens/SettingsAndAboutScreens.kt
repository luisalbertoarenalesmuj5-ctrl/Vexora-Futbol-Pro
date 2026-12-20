package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VexoraLeagues
import com.example.data.util.DateTimeHelper
import com.example.ui.VexoraUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.VexoraLogoBadge
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonGreenSoft
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PitchBorder
import com.example.ui.theme.PitchSurfaceElevated
import com.example.ui.theme.SlateWhite
import com.example.util.NotificationHelper

@Composable
fun SettingsScreen(
    state: VexoraUiState,
    onSetTimezone: (String) -> Unit,
    onSetAutoRefresh: (Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onClearCache: () -> Unit,
    onOpenAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showTzDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onSetNotificationsEnabled(granted)
        if (granted) onSendTestNotification()
    }

    val activeTzLabel = remember(state.settings.timezoneId) {
        VexoraLeagues.timeZones.firstOrNull { it.id == state.settings.timezoneId }?.label
            ?: DateTimeHelper.resolveTimeZone(state.settings.timezoneId).id
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(title = "Configuración", subtitle = "Personaliza horarios, actualizaciones y alertas")
        }

        // Timezone
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTzDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, PitchBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = NeonGreen)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Zona horaria", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                        Text(activeTzLabel, style = MaterialTheme.typography.bodySmall, color = NeonGreen)
                    }
                    Text("Cambiar", style = MaterialTheme.typography.labelLarge, color = SlateWhite)
                }
            }
        }

        // Auto refresh interval
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, PitchBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = NeonGreen)
                        Text("Actualización automática", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30 to "30s", 60 to "60s", 120 to "2m", 0 to "Manual").forEach { (sec, label) ->
                            val selected = state.settings.autoRefreshSeconds == sec
                            FilterChip(
                                selected = selected,
                                onClick = { onSetAutoRefresh(sec) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonGreen,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = CarbonSurface,
                                    labelColor = SlateWhite,
                                ),
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, PitchBorder),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = NeonGreen)
                            Column {
                                Text("Notificaciones de partidos", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                Text("Alertas 15 minutos antes del inicio", style = MaterialTheme.typography.bodySmall, color = MutedAsh)
                            }
                        }
                        Switch(
                            checked = state.settings.notificationsEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetNotificationsEnabled(wantEnable)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = NeonGreen, checkedThumbColor = ObsidianBlack),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !NotificationHelper.hasNotificationPermission(context)
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        border = BorderStroke(1.dp, PitchBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text("Enviar notificación de prueba", color = BroadcastWhite)
                    }
                }
            }
        }

        // Security & Admin Shortcut
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAdmin),
                shape = RoundedCornerShape(16.dp),
                color = NeonGreenSoft,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = NeonGreen)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Panel de administración seguro", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                        Text(
                            text = if (state.settings.hasAdminPin) "Protegido con PIN SHA-256" else "Configura un PIN para proteger el acceso",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonGreen,
                        )
                    }
                }
            }
        }

        // Clear cache
        item {
            Button(
                onClick = onClearCache,
                colors = ButtonDefaults.buttonColors(containerColor = PitchSurfaceElevated, contentColor = BroadcastWhite),
                border = BorderStroke(1.dp, PitchBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Limpiar caché y recargar datos")
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showTzDialog) {
        AlertDialog(
            onDismissRequest = { showTzDialog = false },
            containerColor = CarbonSurface,
            title = { Text("Seleccionar zona horaria", color = BroadcastWhite) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(VexoraLeagues.timeZones, key = { it.id }) { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetTimezone(option.id)
                                    showTzDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = state.settings.timezoneId == option.id,
                                onClick = {
                                    onSetTimezone(option.id)
                                    showTzDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = NeonGreen, unselectedColor = MutedAsh),
                            )
                            Text(option.flagEmoji, fontSize = 18.sp, modifier = Modifier.padding(end = 8.dp))
                            Text(option.label, style = MaterialTheme.typography.bodyMedium, color = BroadcastWhite)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTzDialog = false }) {
                    Text("Cerrar", color = NeonGreen)
                }
            },
        )
    }
}

@Composable
fun AboutScreen(
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = PitchSurfaceElevated,
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VexoraLogoBadge(size = 64.dp, showWordmark = true)
                    Text(
                        text = "VERSIÓN 1.0.0 PRO",
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonGreen,
                    )
                    Text(
                        text = "VEXORA FUTBOL PRO es una aplicación nativa Android diseñada para seguir marcadores en directo, horarios locales, competiciones internacionales y transmisiones autorizadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateWhite,
                    )
                }
            }
        }

        item {
            InfoCard(
                icon = Icons.Filled.Public,
                title = "Fuente deportiva y competiciones",
                body = "Los resultados, horarios y estados de partidos se consultan en tiempo real desde endpoints deportivos públicos para Argentina, México, Ecuador, Chile, España, Uruguay, Bolivia, Perú, UEFA Champions League, UEFA Europa League y ligas internacionales.",
            )
        }

        item {
            InfoCard(
                icon = Icons.Filled.VerifiedUser,
                title = "Transmisiones y listas M3U autorizadas",
                body = "El reproductor nativo Media3 ExoPlayer admite únicamente enlaces y listas M3U/M3U8 provistos y autorizados por el usuario. La aplicación no elude protecciones ni distribuye contenido protegido de sitios externos.",
            )
        }

        item {
            InfoCard(
                icon = Icons.Filled.Security,
                title = "Seguridad y privacidad",
                body = "Tus favoritos, canales, avisos y caché se guardan localmente en Room y DataStore (sin copias de respaldo externas). El panel de administración protege el acceso con PIN cifrado mediante SHA-256 con sal aleatoria, bloqueo temporal ante intentos fallidos y registro de auditoría.",
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun InfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = PitchSurfaceElevated,
        border = BorderStroke(1.dp, PitchBorder),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(22.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                Text(body, style = MaterialTheme.typography.bodySmall, color = SlateWhite)
            }
        }
    }
}
