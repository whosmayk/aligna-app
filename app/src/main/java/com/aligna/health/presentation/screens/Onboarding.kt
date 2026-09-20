package com.aligna.health.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.common.MedicalDisclaimerDialog
import com.aligna.health.presentation.theme.AlignaGreen
import com.aligna.health.presentation.theme.AlignaGreenDark
import com.aligna.health.presentation.vm.OnboardingViewModel

@Composable
fun OnboardingScreen(onDone: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val ok by vm.disclaimerOk.collectAsState()
    var showDisclaimer by remember { mutableStateOf(false) }

    LaunchedEffect(ok) { if (ok) onDone() }

    if (showDisclaimer) MedicalDisclaimerDialog(onAccept = {
        vm.acceptDisclaimer()
        showDisclaimer = false
    })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: marca + bullets izq. + CTA der.
            Row(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    Box(
                        modifier = Modifier.size(88.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(Brush.linearGradient(listOf(AlignaGreen, AlignaGreenDark))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("A", style = MaterialTheme.typography.displaySmall, color = Color.White)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Aligna", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.onboarding_body), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    OnboardingBullet(Icons.Filled.PlayArrow, stringResource(R.string.ob_bullet_1))
                    OnboardingBullet(Icons.Filled.Person, stringResource(R.string.ob_bullet_2))
                    OnboardingBullet(Icons.Filled.Lock, stringResource(R.string.ob_bullet_3))
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        stringResource(R.string.onboarding_camera_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { showDisclaimer = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_continue))
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(88.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(AlignaGreen, AlignaGreenDark))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("A", style = MaterialTheme.typography.displaySmall, color = Color.White)
                }
                Spacer(Modifier.height(20.dp))
                Text("Aligna", style = MaterialTheme.typography.headlineLarge)
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.onboarding_body), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(20.dp))
                OnboardingBullet(Icons.Filled.PlayArrow, stringResource(R.string.ob_bullet_1))
                OnboardingBullet(Icons.Filled.Person, stringResource(R.string.ob_bullet_2))
                OnboardingBullet(Icons.Filled.Lock, stringResource(R.string.ob_bullet_3))
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.onboarding_camera_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = { showDisclaimer = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_continue))
                }
            }
        }
    }
}

@Composable
private fun OnboardingBullet(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp).size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ModeSelectionScreen(onPick: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val modoSet by vm.modoSet.collectAsState()
    LaunchedEffect(modoSet) { if (modoSet != null) onPick() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: tarjetas lado a lado.
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.mode_pick), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.mode_change_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        ModeCard(
                            title = stringResource(R.string.mode_rehab),
                            desc = stringResource(R.string.mode_rehab_desc),
                            icon = Icons.Filled.Check,
                            onClick = { vm.setModo("REHABILITACION"); onPick() }
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        ModeCard(
                            title = stringResource(R.string.mode_training),
                            desc = stringResource(R.string.mode_training_desc),
                            icon = Icons.Filled.PlayArrow,
                            onClick = { vm.setModo("ENTRENAMIENTO"); onPick() }
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.mode_pick), style = MaterialTheme.typography.headlineMedium)
                Text(
                    stringResource(R.string.mode_change_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                ModeCard(
                    title = stringResource(R.string.mode_rehab),
                    desc = stringResource(R.string.mode_rehab_desc),
                    icon = Icons.Filled.Check,
                    onClick = { vm.setModo("REHABILITACION"); onPick() }
                )
                Spacer(Modifier.height(12.dp))
                ModeCard(
                    title = stringResource(R.string.mode_training),
                    desc = stringResource(R.string.mode_training_desc),
                    icon = Icons.Filled.PlayArrow,
                    onClick = { vm.setModo("ENTRENAMIENTO"); onPick() }
                )
            }
        }
    }
}

@Composable
private fun ModeCard(title: String, desc: String, icon: ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(12.dp).size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(desc, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
