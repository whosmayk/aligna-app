package com.aligna.health.presentation.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.data.repository.SyncResult
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.CloudViewModel
import com.aligna.health.presentation.vm.HistoryViewModel
import com.aligna.health.presentation.vm.ProfileViewModel
import java.text.SimpleDateFormat
import java.util.*

private const val SUPPORT_PHONE = "+5215500000000"
private const val SUPPORT_EMAIL = "soporte@aligna.health"
private const val SUPPORT_WA = "5215500000000"

/** Contacto: apps externas (WhatsApp, correo, llamada, SMS) + mensajes CRUD en la nube. */
@Composable
fun ContactScreen(cloudVm: CloudViewModel = hiltViewModel()) {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf("") }
    var sentState by remember { mutableStateOf<SyncResult?>(null) }
    val messages by cloudVm.messages.collectAsState()
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) { cloudVm.refreshMessages() }

    fun open(uri: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (_: Exception) { }
    }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(stringResource(R.string.contact_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.contact_body), style = MaterialTheme.typography.bodyMedium)
        }
        item {
            ContactRow(Icons.Filled.Send, stringResource(R.string.contact_whatsapp)) {
                open("https://wa.me/$SUPPORT_WA?text=${Uri.encode("Hola Aligna, necesito ayuda")}")
            }
        }
        item {
            ContactRow(Icons.Filled.Email, stringResource(R.string.contact_email)) {
                open("mailto:$SUPPORT_EMAIL?subject=${Uri.encode("Soporte Aligna")}")
            }
        }
        item {
            ContactRow(Icons.Filled.Call, stringResource(R.string.contact_call)) {
                open("tel:$SUPPORT_PHONE")
            }
        }
        item {
            ContactRow(Icons.Filled.Email, stringResource(R.string.contact_sms)) {
                open("smsto:$SUPPORT_PHONE")
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(stringResource(R.string.contact_message))
                    OutlinedTextField(
                        value = msg, onValueChange = { msg = it; sentState = null },
                        modifier = Modifier.fillMaxWidth(), minLines = 3,
                        shape = MaterialTheme.shapes.medium
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { cloudVm.sendMessage(msg) { r -> sentState = r; if (r == SyncResult.SYNCED) msg = "" } },
                        enabled = msg.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.action_send)) }
                    sentState?.let {
                        val queued = it == SyncResult.QUEUED
                        Text(
                            if (!queued) stringResource(R.string.contact_sent)
                            else "Guardado en el dispositivo, se sincronizará automáticamente.",
                            color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        if (messages.isNotEmpty()) {
            item { SectionTitle("Mis mensajes") }
            items(messages) { m ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(m.text, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                fmt.format(Date(m.ts)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { cloudVm.deleteMessage(m.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "eliminar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Valoración con estrellas: guardada en Firestore (un doc por usuario). */
@Composable
fun RateScreen(cloudVm: CloudViewModel = hiltViewModel()) {
    var stars by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf<SyncResult?>(null) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.rate_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.rate_body))
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                (1..5).forEach { i ->
                    FilledTonalButton(
                        onClick = { stars = i },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (i <= stars) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) { Text("$i") }
                }
            }
        }
        Button(
            onClick = { cloudVm.sendRating(stars) { done = it } },
            enabled = stars > 0 && done != SyncResult.SYNCED,
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.action_send)) }
        done?.let {
            val queued = it == SyncResult.QUEUED
            Text(
                if (!queued) stringResource(R.string.rate_thanks)
                else "Guardado en el dispositivo, se sincronizará automáticamente.",
                color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

/** Perfil del usuario + sincronización a la nube (opcional, no sensible). */
@Composable
fun ProfileScreen(
    vm: ProfileViewModel = hiltViewModel(),
    history: HistoryViewModel = hiltViewModel(),
    cloudVm: CloudViewModel = hiltViewModel()
) {
    val name by vm.username.collectAsState()
    val since by vm.memberSince.collectAsState()
    val sesiones by history.sesiones.collectAsState()
    var editing by remember { mutableStateOf(false) }
    var draft by remember(name) { mutableStateOf(name.orEmpty()) }
    var synced by remember { mutableStateOf<SyncResult?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    (name ?: "?").take(1).uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                if (editing) {
                    OutlinedTextField(
                        value = draft, onValueChange = { draft = it },
                        label = { Text(stringResource(R.string.profile_name)) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        shape = MaterialTheme.shapes.medium
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { vm.rename(draft); editing = false }) {
                        Text(stringResource(R.string.action_save))
                    }
                } else {
                    Text(name ?: "—", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = { editing = true }) { Text(stringResource(R.string.profile_name)) }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("${stringResource(R.string.profile_member_since)}: ${since ?: "—"}")
                Text("${stringResource(R.string.profile_sessions)}: ${sesiones.size}")
            }
        }
        OutlinedButton(
            onClick = {
                cloudVm.syncProfile(mapOf("mode" to "aligna", "sessions" to sesiones.size)) { synced = it }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Sincronizar perfil en la nube") }
        synced?.let {
            val queued = it == SyncResult.QUEUED
            Text(
                if (!queued) "Perfil sincronizado ✓"
                else "Guardado en el dispositivo, se sincronizará automáticamente.",
                color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Términos, privacidad y ayuda. */
@Composable
fun TermsScreen() {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.terms_title), style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Aligna da feedback de técnica, no diagnósticos.", style = MaterialTheme.typography.bodyMedium)
                Text("2. Tus datos de salud (sesiones, dolor) viven solo en tu dispositivo (Room).", style = MaterialTheme.typography.bodyMedium)
                Text("3. Solo perfil, mensajes y valoraciones pueden sincronizarse a la nube si lo aceptas.", style = MaterialTheme.typography.bodyMedium)
                Text("4. La cámara se procesa on-device con MediaPipe; ninguna imagen sale del móvil.", style = MaterialTheme.typography.bodyMedium)
                Text("5. Ante dolor o lesión, consulta a un profesional de la salud.", style = MaterialTheme.typography.bodyMedium)
                Text("6. Licencia de uso: Aligna se entrega como proyecto académico; los videos demo son placeholders con fines educativos.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Ayuda rápida")
                Text("• Coloca el móvil a 2–3 m con buena luz.", style = MaterialTheme.typography.bodyMedium)
                Text("• Mantén el cuerpo completo visible.", style = MaterialTheme.typography.bodyMedium)
                Text("• Si la IA no te ve, usa el modo manual.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
