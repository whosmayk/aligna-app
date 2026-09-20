package com.aligna.health.presentation.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.data.repository.CloudMessage
import com.aligna.health.data.repository.SyncResult
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.CloudViewModel
import com.aligna.health.presentation.vm.HistoryViewModel
import com.aligna.health.presentation.vm.ProfileViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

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
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<CloudMessage?>(null) }
    val noAppMsg = stringResource(R.string.contact_no_app)

    LaunchedEffect(Unit) { cloudVm.refreshMessages() }

    fun open(uri: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    Box(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: canales izq. + mensajes der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                        else stringResource(R.string.sync_queued),
                                        color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
                if (messages.isNotEmpty()) {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { SectionTitle(stringResource(R.string.contact_mine)) }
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
                                    IconButton(onClick = { pendingDelete = m }) {
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.contact_delete))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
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
                                    else stringResource(R.string.sync_queued),
                                    color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                if (messages.isNotEmpty()) {
                    item { SectionTitle(stringResource(R.string.contact_mine)) }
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
                                IconButton(onClick = { pendingDelete = m }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.contact_delete))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    pendingDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_confirm_title)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    cloudVm.deleteMessage(m.id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: estrellas izq. + acción der. (ambos scrolleables)
            Row(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Button(
                        onClick = { cloudVm.sendRating(stars) { done = it } },
                        enabled = stars > 0 && done != SyncResult.SYNCED,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.action_send)) }
                    done?.let {
                        val queued = it == SyncResult.QUEUED
                        Text(
                            if (!queued) stringResource(R.string.rate_thanks)
                            else stringResource(R.string.sync_queued),
                            color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                        else stringResource(R.string.sync_queued),
                        color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                }
            }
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
    var justSaved by remember { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: usuario izq. + stats/sync der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
                    UserCard(name, since, sesiones, editing, draft, justSaved, onDraft = { draft = it; justSaved = false }, onEdit = { editing = it }, onSave = { vm.rename(draft); editing = false; justSaved = true })
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatsCard(since, sesiones)
                    SyncCard(synced, onSync = {
                        cloudVm.syncProfile(mapOf("mode" to "aligna", "sessions" to sesiones.size)) { synced = it }
                    })
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineMedium)
                UserCard(name, since, sesiones, editing, draft, justSaved, onDraft = { draft = it; justSaved = false }, onEdit = { editing = it }, onSave = { vm.rename(draft); editing = false; justSaved = true })
                StatsCard(since, sesiones)
                SyncCard(synced, onSync = {
                    cloudVm.syncProfile(mapOf("mode" to "aligna", "sessions" to sesiones.size)) { synced = it }
                })
            }
        }
    }
}

@Composable
private fun UserCard(name: String?, since: String?, sesiones: List<com.aligna.health.domain.model.Sesion>, editing: Boolean, draft: String, justSaved: Boolean, onDraft: (String) -> Unit, onEdit: (Boolean) -> Unit, onSave: () -> Unit) {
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
                    value = draft, onValueChange = onDraft,
                    label = { Text(stringResource(R.string.profile_name)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    shape = MaterialTheme.shapes.medium
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onSave) {
                    Text(stringResource(R.string.action_save))
                }
            } else {
                Text(name ?: "—", style = MaterialTheme.typography.titleLarge)
                if (justSaved) {
                    Text(
                        stringResource(R.string.profile_saved),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                TextButton(onClick = { onEdit(true) }) { Text(stringResource(R.string.profile_name)) }
            }
        }
    }
}

@Composable
private fun StatsCard(since: String?, sesiones: List<com.aligna.health.domain.model.Sesion>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("${stringResource(R.string.profile_member_since)}: ${since ?: "—"}")
            Text("${stringResource(R.string.profile_sessions)}: ${sesiones.size}")
        }
    }
}

@Composable
private fun SyncCard(synced: SyncResult?, onSync: () -> Unit) {
    OutlinedButton(onClick = onSync, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.profile_sync)) }
    synced?.let {
        val queued = it == SyncResult.QUEUED
        Text(
            if (!queued) stringResource(R.string.profile_synced)
            else stringResource(R.string.sync_queued),
            color = if (!queued) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Términos, privacidad y ayuda. */
@Composable
fun TermsScreen() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: términos izq. + ayuda der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.terms_1), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_2), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_3), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_4), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_5), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_6), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.help_title))
                        Text(stringResource(R.string.help_1), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.help_2), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.help_3), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.terms_title), style = MaterialTheme.typography.headlineMedium)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.terms_1), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_2), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_3), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_4), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_5), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.terms_6), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionTitle(stringResource(R.string.help_title))
                        Text(stringResource(R.string.help_1), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.help_2), style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.help_3), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
