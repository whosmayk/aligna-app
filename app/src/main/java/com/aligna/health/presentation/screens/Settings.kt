package com.aligna.health.presentation.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.BuildConfig
import com.aligna.health.R
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.CloudViewModel
import com.aligna.health.presentation.vm.HistoryViewModel
import com.aligna.health.presentation.vm.ProfileViewModel
import com.aligna.health.presentation.vm.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
    profileVm: ProfileViewModel = hiltViewModel(),
    history: HistoryViewModel = hiltViewModel(),
    cloudVm: CloudViewModel = hiltViewModel()
) {
    val degraded by vm.degraded.collectAsState()
    val lang by vm.lang.collectAsState()
    val theme by vm.theme.collectAsState()
    val modo by vm.modo.collectAsState()
    val name by profileVm.username.collectAsState()
    val sesiones by history.sesiones.collectAsState()

    // Sincronizado automático del perfil al cambiar el modo (silencioso).
    LaunchedEffect(name, modo, sesiones.size) {
        val u = name ?: return@LaunchedEffect
        cloudVm.syncProfile(mapOf("name" to u, "mode" to (modo ?: ""), "sessions" to sesiones.size))
    }

    val activity = LocalContext.current as? Activity
    var langMenu by remember { mutableStateOf(false) }
    var themeMenu by remember { mutableStateOf(false) }
    val langName = when (lang) {
        "en" -> stringResource(R.string.lang_en)
        "pt" -> stringResource(R.string.lang_pt)
        else -> stringResource(R.string.lang_es)
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: prefs izq. + info/salir der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
                    ModeCard(modo, onPick = { vm.setModo(it) })
                    LanguageCard(langName, langMenu, onLangMenu = { langMenu = it }, onPick = {
                        langMenu = false
                        vm.setLang(it)
                        activity?.recreate()
                    })
                    ThemeCard(theme, themeMenu, onThemeMenu = { themeMenu = it }, onPick = {
                        themeMenu = false
                        vm.setTheme(it)
                        activity?.recreate()
                    })
                    SessionCard(degraded, onDegraded = { vm.setDegraded(it) })
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MedicalCard()
                    AboutCard()
                    OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_logout))
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
                ModeCard(modo, onPick = { vm.setModo(it) })
                LanguageCard(langName, langMenu, onLangMenu = { langMenu = it }, onPick = {
                    langMenu = false
                    vm.setLang(it)
                    activity?.recreate()
                })
                ThemeCard(theme, themeMenu, onThemeMenu = { themeMenu = it }, onPick = {
                    themeMenu = false
                    vm.setTheme(it)
                    activity?.recreate()
                })
                SessionCard(degraded, onDegraded = { vm.setDegraded(it) })
                MedicalCard()
                AboutCard()
                OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_logout))
                }
            }
        }
    }
}

@Composable
private fun ModeCard(modo: String?, onPick: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.mode_pick))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "REHABILITACION" to stringResource(R.string.mode_rehab),
                    "ENTRENAMIENTO" to stringResource(R.string.mode_training)
                ).forEach { (code, name) ->
                    if (modo == code) {
                        Button(onClick = { onPick(code) }, modifier = Modifier.weight(1f)) {
                            Text(name)
                        }
                    } else {
                        OutlinedButton(onClick = { onPick(code) }, modifier = Modifier.weight(1f)) {
                            Text(name)
                        }
                    }
                }
            }
            Text(
                stringResource(R.string.mode_change_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageCard(langName: String, expanded: Boolean, onLangMenu: (Boolean) -> Unit, onPick: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.settings_language))
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onLangMenu) {
                OutlinedTextField(
                    value = langName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onLangMenu(false) }) {
                    listOf(
                        "es" to stringResource(R.string.lang_es),
                        "en" to stringResource(R.string.lang_en),
                        "pt" to stringResource(R.string.lang_pt)
                    ).forEach { (code, name) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { onPick(code) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeCard(theme: String, expanded: Boolean, onThemeMenu: (Boolean) -> Unit, onPick: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.settings_theme))
            val themeName = when (theme) {
                "light" -> stringResource(R.string.theme_light)
                "dark" -> stringResource(R.string.theme_dark)
                else -> stringResource(R.string.theme_system)
            }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = onThemeMenu) {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { onThemeMenu(false) }) {
                    listOf(
                        "light" to stringResource(R.string.theme_light),
                        "dark" to stringResource(R.string.theme_dark),
                        "system" to stringResource(R.string.theme_system)
                    ).forEach { (code, name) ->
                        DropdownMenuItem(text = { Text(name) }, onClick = { onPick(code) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(degraded: Boolean, onDegraded: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.settings_session))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    stringResource(R.string.settings_degraded),
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Switch(checked = degraded, onCheckedChange = onDegraded)
            }
        }
    }
}

@Composable
private fun MedicalCard() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.settings_medical))
            Text(stringResource(R.string.medical_disclaimer), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AboutCard() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            SectionTitle(stringResource(R.string.settings_about))
            Text(stringResource(R.string.app_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall)
            Text(
                "Muévete bien. Move well.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
