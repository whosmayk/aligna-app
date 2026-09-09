package com.aligna.health.presentation.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.SectionTitle
import com.aligna.health.presentation.vm.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
    vm: SettingsViewModel = hiltViewModel()
) {
    val degraded by vm.degraded.collectAsState()
    val lang by vm.lang.collectAsState()
    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    var langMenu by remember { mutableStateOf(false) }
    val langName = when (lang) {
        "en" -> stringResource(R.string.lang_en)
        "pt" -> stringResource(R.string.lang_pt)
        else -> stringResource(R.string.lang_es)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle(stringResource(R.string.settings_language))
                ExposedDropdownMenuBox(expanded = langMenu, onExpandedChange = { langMenu = !langMenu }) {
                    OutlinedTextField(
                        value = langName,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = langMenu) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = MaterialTheme.shapes.medium
                    )
                    ExposedDropdownMenu(expanded = langMenu, onDismissRequest = { langMenu = false }) {
                        listOf(
                            "es" to stringResource(R.string.lang_es),
                            "en" to stringResource(R.string.lang_en),
                            "pt" to stringResource(R.string.lang_pt)
                        ).forEach { (code, name) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    langMenu = false
                                    scope.launch {
                                        vm.setLang(code)
                                        activity?.recreate()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("Sesión")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        stringResource(R.string.settings_degraded),
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(checked = degraded, onCheckedChange = { vm.setDegraded(it) })
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("Aviso médico")
                Text(stringResource(R.string.medical_disclaimer), style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("Acerca de")
                Text("Aligna v0.5.0 · on-device · offline-first", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Muévete bien. Move well.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_logout))
        }
    }
}
