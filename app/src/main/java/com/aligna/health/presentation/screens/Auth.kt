package com.aligna.health.presentation.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import com.aligna.health.R
import com.aligna.health.data.repository.AuthResult
import com.aligna.health.presentation.components.AlignaButton
import com.aligna.health.presentation.components.AlignaButtonStyle
import com.aligna.health.presentation.components.BrandMark
import com.aligna.health.presentation.components.alignaFieldColors
import com.aligna.health.presentation.theme.alignaTokens
import com.aligna.health.presentation.vm.AuthViewModel
import kotlinx.coroutines.delay

fun errorText(code: String): Int = when (code) {
    "pin" -> R.string.auth_error_pin
    "mismatch" -> R.string.auth_error_mismatch
    "exists" -> R.string.auth_error_user_exists
    "invalid" -> R.string.auth_error_invalid
    "recovery" -> R.string.auth_error_recovery
    "bio" -> R.string.auth_bio_error
    else -> R.string.auth_error_empty
}

@Composable
fun SplashScreen(onLoggedIn: () -> Unit, onLogin: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val session by vm.session.collectAsState()
    var decided by remember { mutableStateOf(false) }
    LaunchedEffect(session) {
        delay(1200)
        if (!decided) {
            decided = true
            if (session != null) onLoggedIn() else onLogin()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val landscape = maxWidth > maxHeight
        if (landscape) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(boxSize = 112.dp)
                Spacer(Modifier.width(32.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Aligna", style = MaterialTheme.typography.displaySmall)
                    Text(
                        stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = alignaTokens.dim
                    )
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(color = alignaTokens.neon)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BrandMark(boxSize = 112.dp)
                Spacer(Modifier.height(20.dp))
                Text("Aligna", style = MaterialTheme.typography.displaySmall)
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = alignaTokens.dim
                )
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator(color = alignaTokens.neon)
            }
        }
    }
}

@Composable
fun LoginScreen(
    onOk: () -> Unit,
    onRegister: () -> Unit,
    onRecovery: () -> Unit,
    vm: AuthViewModel = hiltViewModel()
) {
    val ctx = LocalContext.current
    val activity = ctx as? FragmentActivity
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    val lastUser by vm.lastUser.collectAsState()

    val bioOk = remember {
        BiometricManager.from(ctx).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    LaunchedEffect(result) { if (result is AuthResult.Ok) { vm.clearResult(); onOk() } }

    fun launchBio() {
        val act = activity ?: return
        val prompt = BiometricPrompt(
            act,
            ContextCompat.getMainExecutor(ctx),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) {
                    vm.biometricLogin()
                }
                override fun onAuthenticationError(code: Int, err: CharSequence) {
                    vm.bioError()
                }
                override fun onAuthenticationFailed() {
                    vm.bioError()
                }
            }
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(ctx.getString(R.string.auth_biometric_title))
                .setSubtitle(ctx.getString(R.string.auth_biometric_sub))
                .setNegativeButtonText(ctx.getString(R.string.action_cancel))
                .build()
        )
    }

    var user by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    AuthScaffold(title = stringResource(R.string.auth_welcome)) {
        OutlinedTextField(
            value = user, onValueChange = { user = it },
            label = { Text(stringResource(R.string.auth_username)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors()
        )
        OutlinedTextField(
            value = pin, onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.auth_pin)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors()
        )
        (result as? AuthResult.Error)?.let {
            Text(stringResource(errorText(it.code)), color = MaterialTheme.colorScheme.error)
        }
        AlignaButton(
            text = stringResource(R.string.action_login),
            onClick = { vm.login(user, pin) },
            loading = busy
        )
        if (lastUser != null) {
            AlignaButton(
                text = if (bioOk) stringResource(R.string.auth_biometric)
                else stringResource(R.string.bio_unavailable),
                onClick = { launchBio() },
                enabled = bioOk,
                style = AlignaButtonStyle.Ghost
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            AlignaButton(
                text = stringResource(R.string.auth_forgot),
                onClick = onRecovery,
                modifier = Modifier.weight(1f),
                style = AlignaButtonStyle.Text
            )
            AlignaButton(
                text = stringResource(R.string.auth_no_account),
                onClick = onRegister,
                modifier = Modifier.weight(1f),
                style = AlignaButtonStyle.Text
            )
        }
    }
}

@Composable
fun RegisterScreen(onOk: () -> Unit, onLogin: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    var user by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }

    LaunchedEffect(result) { if (result is AuthResult.Ok) { vm.clearResult(); onOk() } }

    AuthScaffold(title = stringResource(R.string.action_register)) {
        OutlinedTextField(value = user, onValueChange = { user = it },
            label = { Text(stringResource(R.string.auth_username)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.auth_pin)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        OutlinedTextField(value = pin2, onValueChange = { if (it.length <= 4) pin2 = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.auth_pin_repeat)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        OutlinedTextField(value = recovery, onValueChange = { recovery = it },
            label = { Text(stringResource(R.string.auth_recovery_word)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        (result as? AuthResult.Error)?.let {
            Text(stringResource(errorText(it.code)), color = MaterialTheme.colorScheme.error)
        }
        AlignaButton(
            text = stringResource(R.string.action_register),
            onClick = { vm.register(user, pin, pin2, recovery) },
            loading = busy
        )
        AlignaButton(
            text = stringResource(R.string.auth_have_account),
            onClick = onLogin,
            style = AlignaButtonStyle.Text
        )
    }
}

@Composable
fun RecoveryScreen(onOk: () -> Unit, onLogin: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    var user by remember { mutableStateOf("") }
    var word by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var recovered by remember { mutableStateOf(false) }

    // Ojo: no limpiar el resultado dentro del mismo efecto que lo observa,
    // cambiar la key reinicia el efecto y mataría el delay antes de navegar.
    LaunchedEffect(result) {
        if (result is AuthResult.Ok && !recovered) {
            recovered = true
        }
    }
    LaunchedEffect(recovered) {
        if (recovered) {
            delay(1400)
            vm.clearResult()
            onOk()
        }
    }

    AuthScaffold(title = stringResource(R.string.auth_recovery_title)) {
        Text(
            stringResource(R.string.auth_recovery_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = alignaTokens.dim
        )
        OutlinedTextField(value = user, onValueChange = { user = it },
            label = { Text(stringResource(R.string.auth_username)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        OutlinedTextField(value = word, onValueChange = { word = it },
            label = { Text(stringResource(R.string.auth_recovery_word)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
            label = { Text(stringResource(R.string.auth_new_pin)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            shape = MaterialTheme.shapes.medium, colors = alignaFieldColors())
        (result as? AuthResult.Error)?.let {
            Text(stringResource(errorText(it.code)), color = MaterialTheme.colorScheme.error)
        }
        if (recovered) {
            Text(
                stringResource(R.string.auth_recovered_ok),
                color = alignaTokens.ok
            )
        }
        AlignaButton(
            text = stringResource(R.string.action_save),
            onClick = { vm.recover(user, word, pin) },
            enabled = !recovered,
            loading = busy
        )
        AlignaButton(
            text = stringResource(R.string.auth_have_account),
            onClick = onLogin,
            style = AlignaButtonStyle.Text
        )
    }
}

@Composable
private fun AuthScaffold(title: String, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: formulario con scroll izq. + marca der.
            Row(Modifier.fillMaxSize().padding(24.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BrandMark(boxSize = 64.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
                }
                BrandPanel(Modifier.weight(1f))
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandMark(boxSize = 72.dp)
                Spacer(Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(20.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = content
                )
            }
        }
    }
}

@Composable
private fun BrandPanel(modifier: Modifier = Modifier) {
    val tokens = alignaTokens
    Column(
        modifier = modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandMark(boxSize = 96.dp)
        Spacer(Modifier.height(16.dp))
        Text("Aligna", style = MaterialTheme.typography.headlineLarge)
        Text(
            stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.dim
        )
    }
}
