package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.common.MedicalDisclaimerDialog
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.BrandMark
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.OnboardingViewModel

@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    requireReview: Boolean = false,
    vm: OnboardingViewModel = hiltViewModel()
) {
    val ok by vm.disclaimerOk.collectAsState()
    var showDisclaimer by remember { mutableStateOf(false) }

    LaunchedEffect(ok, requireReview) { if (ok && !requireReview) onDone() }

    if (showDisclaimer) MedicalDisclaimerDialog(onAccept = {
        vm.acceptDisclaimer {
            showDisclaimer = false
            if (requireReview) onDone()
        }
    })

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: marca + bullets izq. + CTA der.
            Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center
                ) {
                    BrandMark(boxSize = 72.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("Aligna", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = alignaTokens.neon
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
                        color = alignaTokens.dim
                    )
                    Spacer(Modifier.height(20.dp))
                    AlignaButton(
                        text = stringResource(R.string.action_continue),
                        onClick = { showDisclaimer = true }
                    )
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                BrandMark()
                Spacer(Modifier.height(20.dp))
                Text("Aligna", style = MaterialTheme.typography.headlineLarge)
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.titleMedium,
                    color = alignaTokens.neon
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
                    color = alignaTokens.dim
                )
                Spacer(Modifier.height(24.dp))
                AlignaButton(
                    text = stringResource(R.string.action_continue),
                    onClick = { showDisclaimer = true }
                )
            }
        }
    }
}

@Composable
private fun OnboardingBullet(icon: ImageVector, text: String) {
    val tokens = alignaTokens
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = tokens.neonContainer,
            contentColor = tokens.onNeonContainer,
            shape = MaterialTheme.shapes.small
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp).size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ModeSelectionScreen(
    onPick: (String?) -> Unit,
    requireChoice: Boolean = false,
    vm: OnboardingViewModel = hiltViewModel()
) {
    val modoSet by vm.modoSet.collectAsState()
    LaunchedEffect(modoSet, requireChoice) { if (!requireChoice && modoSet != null) onPick(modoSet) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
            // Landscape: tarjetas lado a lado.
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                ScreenHeader(
                    title = stringResource(R.string.mode_pick),
                    subtitle = stringResource(R.string.mode_change_hint)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1f)) {
                        ModeCard(
                            title = stringResource(R.string.mode_rehab),
                            desc = stringResource(R.string.mode_rehab_desc),
                            icon = Icons.Filled.SelfImprovement,
                            onClick = { vm.chooseMode("REHABILITACION", requireChoice) { onPick("REHABILITACION") } }
                        )
                    }
                    Box(Modifier.weight(1f)) {
                        ModeCard(
                            title = stringResource(R.string.mode_training),
                            desc = stringResource(R.string.mode_training_desc),
                            icon = Icons.Filled.Bolt,
                            onClick = { vm.chooseMode("ENTRENAMIENTO", requireChoice) { onPick("ENTRENAMIENTO") } }
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                ScreenHeader(
                    title = stringResource(R.string.mode_pick),
                    subtitle = stringResource(R.string.mode_change_hint)
                )
                ModeCard(
                    title = stringResource(R.string.mode_rehab),
                    desc = stringResource(R.string.mode_rehab_desc),
                    icon = Icons.Filled.SelfImprovement,
                    onClick = { vm.chooseMode("REHABILITACION", requireChoice) { onPick("REHABILITACION") } }
                )
                Spacer(Modifier.height(12.dp))
                ModeCard(
                    title = stringResource(R.string.mode_training),
                    desc = stringResource(R.string.mode_training_desc),
                    icon = Icons.Filled.Bolt,
                    onClick = { vm.chooseMode("ENTRENAMIENTO", requireChoice) { onPick("ENTRENAMIENTO") } }
                )
            }
        }
    }
}

@Composable
private fun ModeCard(title: String, desc: String, icon: ImageVector, onClick: () -> Unit) {
    GlassCard(onClick = onClick) {
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = alignaTokens.neon,
                contentColor = alignaTokens.onNeon,
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(14.dp).size(30.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = alignaTokens.dim)
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = alignaTokens.neon
            )
        }
    }
}
