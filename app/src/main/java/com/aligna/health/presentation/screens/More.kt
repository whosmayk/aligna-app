package com.aligna.health.presentation.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.BuildConfig
import com.aligna.health.R
import com.aligna.health.data.repository.CloudMessage
import com.aligna.health.data.repository.SyncResult
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ListRow
import com.aligna.health.presentation.components.MetricTile
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.AccountSyncCard
import com.aligna.health.presentation.components.SectionLabel
import com.aligna.health.presentation.components.alignaFieldColors
import com.aligna.health.presentation.navigation.Routes
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.CloudViewModel
import com.aligna.health.presentation.vm.HistoryViewModel
import com.aligna.health.presentation.vm.ProfileViewModel
import com.aligna.health.presentation.vm.SettingsViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch

// Datos demostrativos deliberadamente no asignados. Reemplazar con los datos
// oficiales antes de distribuir una versión pública.
private const val SUPPORT_PHONE = "+525500000000"
private const val SUPPORT_EMAIL = "soporte@aligna.example"
private const val SUPPORT_WA = "525500000000"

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
    val whatsappRequiredMsg = stringResource(R.string.contact_whatsapp_required)
    val deleteErrorMsg = stringResource(R.string.contact_delete_error)
    val tokens = alignaTokens

    LaunchedEffect(Unit) { cloudVm.refreshMessages() }

    fun open(uri: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    fun openWhatsApp(uri: String) {
        val opened = listOf("com.whatsapp", "com.whatsapp.w4b").any { packageName ->
            runCatching {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(packageName))
            }.isSuccess
        }
        if (!opened) {
            Toast.makeText(ctx, whatsappRequiredMsg, Toast.LENGTH_LONG).show()
        }
    }

    fun openEmail() {
        val uri = "mailto:$SUPPORT_EMAIL?subject=${Uri.encode("Soporte Aligna")}" +
            "&body=${Uri.encode("Hola Aligna, necesito ayuda.\n\n")}"
        try {
            ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    fun openDialer() {
        try {
            ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$SUPPORT_PHONE")))
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    fun openSms() {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$SUPPORT_PHONE"))
                    .putExtra("sms_body", "Hola Aligna, necesito ayuda.")
            )
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(noAppMsg) }
        }
    }

    @Composable
    fun Channels() {
        ContactRow(Icons.Filled.Send, stringResource(R.string.contact_whatsapp)) {
            openWhatsApp("https://wa.me/$SUPPORT_WA?text=${Uri.encode("Hola Aligna, necesito ayuda")}")
        }
        ContactRow(Icons.Filled.Email, stringResource(R.string.contact_email)) {
            openEmail()
        }
        ContactRow(Icons.Filled.Call, stringResource(R.string.contact_call)) {
            openDialer()
        }
        ContactRow(Icons.Filled.Email, stringResource(R.string.contact_sms)) {
            openSms()
        }
    }

    @Composable
    fun MessageCard() {
        GlassCard {
            Column(Modifier.padding(20.dp)) {
                SectionLabel(stringResource(R.string.contact_message))
                OutlinedTextField(
                    value = msg, onValueChange = { msg = it; sentState = null },
                    modifier = Modifier.fillMaxWidth(), minLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    colors = alignaFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                AlignaButton(
                    text = stringResource(R.string.action_send),
                    onClick = { cloudVm.sendMessage(msg) { r -> sentState = r; if (r == SyncResult.SYNCED) msg = "" } },
                    enabled = msg.isNotBlank()
                )
                sentState?.let {
                    val queued = it == SyncResult.QUEUED
                    Text(
                        if (!queued) stringResource(R.string.contact_sent)
                        else stringResource(R.string.sync_queued),
                        color = if (!queued) tokens.ok else tokens.warn,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

    @Composable
    fun MessageRow(m: CloudMessage) {
        GlassCard {
            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(m.text, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        fmt.format(Date(m.ts)),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.dim
                    )
                }
                IconButton(onClick = { pendingDelete = m }) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.contact_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (this.maxWidth > this.maxHeight) {
                // Landscape: canales izq. + mensajes der.
                Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            ScreenHeader(
                                title = stringResource(R.string.contact_title),
                                subtitle = stringResource(R.string.contact_body)
                            )
                        }
                        item { Channels() }
                        item { MessageCard() }
                    }
                    if (messages.isNotEmpty()) {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item { SectionLabel(stringResource(R.string.contact_mine)) }
                            items(messages, key = { it.id }) { m -> MessageRow(m) }
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    item {
                        ScreenHeader(
                            title = stringResource(R.string.contact_title),
                            subtitle = stringResource(R.string.contact_body)
                        )
                    }
                    item { Channels() }
                    item { MessageCard() }
                    if (messages.isNotEmpty()) {
                        item { SectionLabel(stringResource(R.string.contact_mine)) }
                        items(messages, key = { it.id }) { m -> MessageRow(m) }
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
                        cloudVm.deleteMessage(m.id) { ok ->
                            pendingDelete = null
                            if (!ok) scope.launch { snackbar.showSnackbar(deleteErrorMsg) }
                        }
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ListRow(
            title = label,
            onClick = onClick,
            leading = { HubIcon(icon) },
            trailing = {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = alignaTokens.neon
                )
            }
        )
    }
}

/** Valoración con estrellas: guardada en Firestore (un doc por usuario). */
@Composable
fun RateScreen(cloudVm: CloudViewModel = hiltViewModel()) {
    var stars by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf<SyncResult?>(null) }
    val tokens = alignaTokens

    @Composable
    fun StarsCard() {
        GlassCard {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                (1..5).forEach { i ->
                    val on = i <= stars
                    Surface(
                        onClick = { stars = i },
                        shape = CircleShape,
                        color = if (on) tokens.neon else tokens.glass,
                        contentColor = if (on) tokens.onNeon else tokens.dim,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (on) tokens.neon else tokens.glassBorder
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$i", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun SendBlock() {
        AlignaButton(
            text = stringResource(R.string.action_send),
            onClick = { cloudVm.sendRating(stars) { done = it } },
            enabled = stars > 0 && done != SyncResult.SYNCED
        )
        done?.let {
            val queued = it == SyncResult.QUEUED
            Text(
                if (!queued) stringResource(R.string.rate_thanks)
                else stringResource(R.string.sync_queued),
                color = if (!queued) tokens.ok else tokens.warn
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: estrellas izq. + acción der. (ambos scrolleables)
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScreenHeader(
                        title = stringResource(R.string.rate_title),
                        subtitle = stringResource(R.string.rate_body)
                    )
                    StarsCard()
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    SendBlock()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ScreenHeader(
                    title = stringResource(R.string.rate_title),
                    subtitle = stringResource(R.string.rate_body)
                )
                StarsCard()
                SendBlock()
            }
        }
    }
}

/**
 * Perfil del usuario + hub de secundarias (reemplaza al drawer):
 * Contacto, Valorar, Ayuda, Términos, Ajustes, Salir + versión.
 */
@Composable
fun ProfileScreen(
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    vm: ProfileViewModel = hiltViewModel(),
    history: HistoryViewModel = hiltViewModel(),
    cloudVm: CloudViewModel = hiltViewModel(),
    settingsVm: SettingsViewModel = hiltViewModel()
) {
    val name by vm.username.collectAsState()
    val since by vm.memberSince.collectAsState()
    val sesiones by history.sesiones.collectAsState()
    val syncStatus by vm.syncStatus.collectAsState()
    val modo by settingsVm.modo.collectAsState()
    var editing by remember { mutableStateOf(false) }
    var draft by remember(name) { mutableStateOf(name.orEmpty()) }
    var justSaved by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }

    // El perfil se sincroniza aparte; sesiones/plan/preferencias también usan AccountSyncRepository.
    LaunchedEffect(name, modo, sesiones.size) {
        val u = name ?: return@LaunchedEffect
        cloudVm.syncProfile(mapOf("name" to u, "mode" to (modo ?: ""), "sessions" to sesiones.size))
    }

    fun saveName() {
        vm.rename(draft) { ok ->
            if (ok) { editing = false; justSaved = true } else { nameError = true }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: usuario izq. + hub der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScreenHeader(title = stringResource(R.string.profile_title))
                    UserCard(name, editing, draft, justSaved, nameError,
                        onDraft = { draft = it; justSaved = false; nameError = false },
                        onEdit = { editing = it }, onSave = ::saveName)
                    AccountSyncCard(syncStatus)
                    MetricTile(
                        value = "${sesiones.size}",
                        label = stringResource(R.string.profile_sessions),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${stringResource(R.string.profile_member_since)}: ${since ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = alignaTokens.dim
                    )
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubRows(onNavigate, onLogout)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                ScreenHeader(title = stringResource(R.string.profile_title))
                UserCard(name, editing, draft, justSaved, nameError,
                    onDraft = { draft = it; justSaved = false; nameError = false },
                    onEdit = { editing = it }, onSave = ::saveName)
                AccountSyncCard(syncStatus)
                MetricTile(
                    value = "${sesiones.size}",
                    label = stringResource(R.string.profile_sessions),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "${stringResource(R.string.profile_member_since)}: ${since ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = alignaTokens.dim
                )
                HubRows(onNavigate, onLogout)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun HubRows(onNavigate: (String) -> Unit, onLogout: () -> Unit) {
    val tokens = alignaTokens
    HubRow(Icons.Filled.Call, stringResource(R.string.contact_title)) { onNavigate(Routes.CONTACT) }
    HubRow(Icons.Filled.Star, stringResource(R.string.rate_title)) { onNavigate(Routes.RATE) }
    HubRow(Icons.Filled.List, stringResource(R.string.help_title)) { onNavigate(Routes.HELP) }
    HubRow(Icons.Filled.Info, stringResource(R.string.terms_title)) { onNavigate(Routes.TERMS) }
    HubRow(Icons.Filled.Settings, stringResource(R.string.tab_settings)) { onNavigate(Routes.SETTINGS) }
    ListRow(
        title = stringResource(R.string.action_logout),
        onClick = onLogout,
        leading = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Logout, contentDescription = null)
                }
            }
        }
    )
    ListRow(
        title = stringResource(R.string.delete_account_title),
        onClick = { onNavigate(Routes.DELETE_ACCOUNT) },
        leading = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                }
            }
        }
    )
    Text(
        stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
        style = MaterialTheme.typography.bodySmall,
        color = tokens.dim,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun HubRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    ListRow(
        title = label,
        onClick = onClick,
        leading = { HubIcon(icon) },
        trailing = {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = alignaTokens.neon
            )
        }
    )
}

@Composable
private fun HubIcon(icon: ImageVector) {
    val tokens = alignaTokens
    Surface(
        shape = CircleShape,
        color = tokens.neonContainer,
        contentColor = tokens.onNeonContainer,
        modifier = Modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null)
        }
    }
}

@Composable
private fun UserCard(
    name: String?,
    editing: Boolean,
    draft: String,
    justSaved: Boolean,
    nameError: Boolean,
    onDraft: (String) -> Unit,
    onEdit: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = tokens.neonContainer,
                    contentColor = tokens.onNeonContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            (name ?: "?").take(1).uppercase(),
                            style = MaterialTheme.typography.displaySmall
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    if (editing) {
                        OutlinedTextField(
                            value = draft, onValueChange = onDraft,
                            label = { Text(stringResource(R.string.profile_name)) },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = alignaFieldColors()
                        )
                    } else {
                        Text(name ?: "—", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (editing) {
                if (nameError) {
                    Text(
                        stringResource(R.string.profile_name_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                }
                AlignaButton(text = stringResource(R.string.action_save), onClick = onSave)
            } else {
                if (justSaved) {
                    Text(
                        stringResource(R.string.profile_saved),
                        color = tokens.ok,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                AlignaButton(
                    text = stringResource(R.string.profile_name),
                    onClick = { onEdit(true) },
                    style = AlignaButtonStyle.Text
                )
            }
        }
    }
}

/** Términos y privacidad. */
@Composable
fun TermsScreen() {
    TermsHelpScaffold(
        title = stringResource(R.string.terms_title),
        lines = listOf(
            stringResource(R.string.terms_1),
            stringResource(R.string.terms_2),
            stringResource(R.string.terms_3),
            stringResource(R.string.terms_4),
            stringResource(R.string.terms_5),
            stringResource(R.string.terms_6)
        )
    )
}

/** Ayuda rápida de uso. */
@Composable
fun HelpScreen() {
    TermsHelpScaffold(
        title = stringResource(R.string.help_title),
        lines = listOf(
            stringResource(R.string.help_1),
            stringResource(R.string.help_2),
            stringResource(R.string.help_3)
        )
    )
}

@Composable
private fun TermsHelpScaffold(title: String, lines: List<String>) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ScreenHeader(title = title)
        GlassCard {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
