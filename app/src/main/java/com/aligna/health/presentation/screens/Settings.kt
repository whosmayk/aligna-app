package com.aligna.health.presentation.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.BuildConfig
import com.aligna.health.R
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.AccountSyncCard
import com.aligna.health.presentation.components.SectionLabel
import com.aligna.health.presentation.components.SegmentedControl
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.CloudViewModel
import com.aligna.health.presentation.vm.HistoryViewModel
import com.aligna.health.presentation.vm.ProfileViewModel
import com.aligna.health.presentation.vm.SettingsViewModel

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
    val syncStatus by vm.syncStatus.collectAsState()

    // Sincronizado automático del perfil al cambiar el modo (silencioso).
    LaunchedEffect(name, modo, sesiones.size) {
        val u = name ?: return@LaunchedEffect
        cloudVm.syncProfile(mapOf("name" to u, "mode" to (modo ?: ""), "sessions" to sesiones.size))
    }

    val activity = LocalContext.current as? Activity

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: prefs izq. + info/salir der.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScreenHeader(title = stringResource(R.string.settings_title))
                    ModeCard(modo, onPick = { vm.setModo(it) })
                    LanguageCard(lang, onPick = {
                        vm.setLang(it)
                        activity?.recreate()
                    })
                    ThemeCard(theme, onPick = {
                        vm.setTheme(it)
                        activity?.recreate()
                    })
                    PoseQualityCard()
                    SessionCard(degraded, onDegraded = { vm.setDegraded(it) })
                    AccountSyncCard(syncStatus)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MedicalCard()
                    AboutCard()
                    AlignaButton(
                        text = stringResource(R.string.action_logout),
                        onClick = onLogout,
                        style = AlignaButtonStyle.Ghost
                    )
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScreenHeader(title = stringResource(R.string.settings_title))
                ModeCard(modo, onPick = { vm.setModo(it) })
                LanguageCard(lang, onPick = {
                    vm.setLang(it)
                    activity?.recreate()
                })
                ThemeCard(theme, onPick = {
                    vm.setTheme(it)
                    activity?.recreate()
                })
                PoseQualityCard()
                    SessionCard(degraded, onDegraded = { vm.setDegraded(it) })
                AccountSyncCard(syncStatus)
                MedicalCard()
                AboutCard()
                AlignaButton(
                    text = stringResource(R.string.action_logout),
                    onClick = onLogout,
                    style = AlignaButtonStyle.Ghost
                )
            }
        }
    }
}

@Composable
private fun ModeCard(modo: String?, onPick: (String) -> Unit) {
    val codes = listOf("REHABILITACION", "ENTRENAMIENTO")
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.mode_pick))
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.mode_rehab),
                    stringResource(R.string.mode_training)
                ),
                selected = codes.indexOf(modo).takeIf { it >= 0 }?.let { setOf(it) } ?: emptySet(),
                onToggle = { onPick(codes[it]) },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.mode_change_hint),
                style = MaterialTheme.typography.bodySmall,
                color = alignaTokens.dim,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun PoseQualityCard() {
    val ctx = LocalContext.current
    val prefs = remember { com.aligna.health.analysis.PoseQualityPrefs(ctx) }
    var selected by remember { mutableStateOf(prefs.selected) }
    val qualities = com.aligna.health.analysis.PoseQuality.entries
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.pose_quality_title))
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.pose_quality_fast),
                    stringResource(R.string.pose_quality_balanced),
                    stringResource(R.string.pose_quality_max)
                ),
                selected = setOf(qualities.indexOf(selected)),
                onToggle = { selected = qualities[it]; prefs.selected = selected },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.pose_quality_hint),
                style = MaterialTheme.typography.bodySmall,
                color = alignaTokens.dim,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun LanguageCard(lang: String, onPick: (String) -> Unit) {
    val codes = listOf("es", "en", "pt")
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.settings_language))
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.lang_es),
                    stringResource(R.string.lang_en),
                    stringResource(R.string.lang_pt)
                ),
                selected = codes.indexOf(lang).takeIf { it >= 0 }?.let { setOf(it) } ?: setOf(0),
                onToggle = { onPick(codes[it]) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ThemeCard(theme: String, onPick: (String) -> Unit) {
    val codes = listOf("light", "dark", "system")
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.settings_theme))
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark),
                    stringResource(R.string.theme_system)
                ),
                selected = codes.indexOf(theme).takeIf { it >= 0 }?.let { setOf(it) } ?: setOf(2),
                onToggle = { onPick(codes[it]) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SessionCard(degraded: Boolean, onDegraded: (Boolean) -> Unit) {
    val tokens = alignaTokens
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.settings_session))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.settings_degraded),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Switch(
                    checked = degraded,
                    onCheckedChange = onDegraded,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tokens.onNeon,
                        checkedTrackColor = tokens.neon
                    )
                )
            }
        }
    }
}

@Composable
private fun MedicalCard() {
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.settings_medical))
            Text(stringResource(R.string.medical_disclaimer), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AboutCard() {
    GlassCard {
        Column(Modifier.padding(20.dp)) {
            SectionLabel(stringResource(R.string.settings_about))
            Text(
                stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "Muévete bien. Move well.",
                style = MaterialTheme.typography.bodySmall,
                color = alignaTokens.neon
            )
        }
    }
}
