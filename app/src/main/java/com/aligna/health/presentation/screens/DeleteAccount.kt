package com.aligna.health.presentation.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.GlassCard
import com.aligna.health.presentation.components.ScreenHeader
import com.aligna.health.presentation.components.alignaFieldColors
import com.aligna.health.presentation.vm.DeleteAccountViewModel

@Composable
fun DeleteAccountScreen(
    onDeleted: () -> Unit,
    vm: DeleteAccountViewModel = hiltViewModel()
) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    // No se guarda en el Bundle: es la contraseña.
    var password by remember { mutableStateOf("") }
    var confirming by rememberSaveable { mutableStateOf(false) }
    val deletedMessage = stringResource(R.string.delete_account_done)

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            Toast.makeText(context, deletedMessage, Toast.LENGTH_LONG).show()
            onDeleted()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader(title = stringResource(R.string.delete_account_title))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.delete_account_warning),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Text(stringResource(R.string.delete_account_details), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Text(stringResource(R.string.delete_account_password_hint, vm.email))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; vm.clearMessage() },
            label = { Text(stringResource(R.string.delete_account_password_label)) },
            singleLine = true,
            enabled = !state.busy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = alignaFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        state.messageRes?.let {
            Text(
                stringResource(it),
                color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
        AlignaButton(
            text = stringResource(R.string.delete_account_title),
            onClick = { confirming = true },
            enabled = password.isNotEmpty() && !state.busy
        )
        AlignaButton(
            text = stringResource(R.string.auth_forgot),
            onClick = vm::sendPasswordReset,
            style = AlignaButtonStyle.Text,
            enabled = !state.busy
        )
        Spacer(Modifier.height(12.dp))
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.delete_account_confirm_title)) },
            text = { Text(stringResource(R.string.delete_account_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = { confirming = false; vm.delete(password) },
                    enabled = password.isNotEmpty(),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete_account_confirm_action)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    if (state.busy) {
        // Bloquea toda la navegación mientras se borra.
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = { Text(stringResource(R.string.delete_account_deleting)) },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            },
            confirmButton = {}
        )
    }
}
