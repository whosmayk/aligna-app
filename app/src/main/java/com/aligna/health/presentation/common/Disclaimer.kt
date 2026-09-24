package com.aligna.health.presentation.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aligna.health.R
import com.aligna.health.presentation.theme.alignaTokens

/**
 * Disclaimer médico obligatorio desde el primer build.
 * Solo feedback de técnica, nunca diagnósticos.
 */
@Composable
fun MedicalDisclaimerDialog(onAccept: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {
            TextButton(onClick = onAccept) {
                Text(
                    stringResource(R.string.disclaimer_ok).uppercase(),
                    color = alignaTokens.neon,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        title = { Text(stringResource(R.string.disclaimer_title)) },
        text = { Text(stringResource(R.string.medical_disclaimer)) }
    )
}
