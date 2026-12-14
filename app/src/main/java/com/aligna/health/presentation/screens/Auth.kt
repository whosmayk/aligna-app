package com.aligna.health.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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
    "email" -> R.string.auth_error_email
    "password" -> R.string.auth_error_password
    "mismatch" -> R.string.auth_error_mismatch
    "exists" -> R.string.auth_error_exists
    "invalid" -> R.string.auth_error_invalid
    "network" -> R.string.auth_error_network
    "provider" -> R.string.auth_error_provider
    else -> R.string.auth_error_unknown
}

@Composable
fun SplashScreen(
    onLoggedIn: (needsOnboarding: Boolean) -> Unit,
    onLogin: () -> Unit,
    vm: AuthViewModel = hiltViewModel()
) {
    val session by vm.session.collectAsState()
    var decided by remember { mutableStateOf(false) }
    LaunchedEffect(session) {
        delay(1000)
        if (!decided) {
            decided = true
            if (session != null) onLoggedIn(vm.needsAccountOnboarding(session!!)) else onLogin()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val landscape = this.maxWidth > this.maxHeight
        if (landscape) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(boxSize = 112.dp)
                Spacer(Modifier.width(32.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Aligna", style = MaterialTheme.typography.displaySmall)
                    Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = alignaTokens.dim)
                    Spacer(Modifier.height(16.dp))
                    CircularProgressIndicator(color = alignaTokens.neon)
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BrandMark(boxSize = 112.dp)
                Spacer(Modifier.height(20.dp))
                Text("Aligna", style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = alignaTokens.dim)
                Spacer(Modifier.height(20.dp))
                CircularProgressIndicator(color = alignaTokens.neon)
            }
        }
    }
}

@Composable
fun LoginScreen(
    onOk: (needsOnboarding: Boolean) -> Unit,
    onRegister: () -> Unit,
    onRecovery: () -> Unit,
    vm: AuthViewModel = hiltViewModel()
) {
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    val session by vm.session.collectAsState()
    LaunchedEffect(result, session) {
        if (result is AuthResult.Ok && session != null) {
            val needsOnboarding = vm.needsAccountOnboarding(session!!)
            vm.clearResult()
            onOk(needsOnboarding)
        }
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    AuthScaffold(title = stringResource(R.string.auth_welcome)) {
        if (result is AuthResult.VerificationRequired) {
            VerificationNotice(result as AuthResult.VerificationRequired, busy, vm)
        } else {
            AuthField(email, { email = it }, R.string.auth_email, email = true)
            AuthField(password, { password = it }, R.string.auth_password, password = true)
            AuthError(result)
            AlignaButton(text = stringResource(R.string.action_login), onClick = { vm.login(email, password) }, loading = busy)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            AlignaButton(text = stringResource(R.string.auth_forgot), onClick = onRecovery, modifier = Modifier.weight(1f), style = AlignaButtonStyle.Text)
            AlignaButton(text = stringResource(R.string.auth_no_account), onClick = onRegister, modifier = Modifier.weight(1f), style = AlignaButtonStyle.Text)
        }
    }
}

@Composable
fun RegisterScreen(onOk: (needsOnboarding: Boolean) -> Unit, onLogin: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    val session by vm.session.collectAsState()
    LaunchedEffect(result, session) {
        if (result is AuthResult.Ok && session != null) {
            val needsOnboarding = vm.needsAccountOnboarding(session!!)
            vm.clearResult()
            onOk(needsOnboarding)
        }
    }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    AuthScaffold(title = stringResource(R.string.action_register)) {
        if (result is AuthResult.VerificationRequired) {
            VerificationNotice(result as AuthResult.VerificationRequired, busy, vm)
        } else {
            AuthField(name, { name = it }, R.string.auth_display_name)
            AuthField(email, { email = it }, R.string.auth_email, email = true)
            AuthField(password, { password = it }, R.string.auth_password, password = true)
            AuthField(confirm, { confirm = it }, R.string.auth_password_repeat, password = true)
            AuthError(result)
            AlignaButton(text = stringResource(R.string.action_register), onClick = { vm.register(email, password, confirm, name) }, loading = busy)
        }
        AlignaButton(text = stringResource(R.string.auth_have_account), onClick = onLogin, style = AlignaButtonStyle.Text)
    }
}

@Composable
fun RecoveryScreen(onOk: () -> Unit, onLogin: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val result by vm.result.collectAsState()
    val busy by vm.isBusy.collectAsState()
    var email by remember { mutableStateOf("") }
    AuthScaffold(title = stringResource(R.string.auth_recovery_title)) {
        Text(stringResource(R.string.auth_recovery_hint), color = alignaTokens.dim)
        AuthField(email, { email = it }, R.string.auth_email, email = true)
        AuthError(result)
        if (result is AuthResult.ResetSent) Text(stringResource(R.string.auth_reset_sent), color = alignaTokens.ok)
        AlignaButton(text = stringResource(R.string.action_save), onClick = { vm.recover(email) }, loading = busy)
        AlignaButton(text = stringResource(R.string.auth_have_account), onClick = onLogin, style = AlignaButtonStyle.Text)
    }
}

@Composable
private fun VerificationNotice(value: AuthResult.VerificationRequired, busy: Boolean, vm: AuthViewModel) {
    Text(stringResource(R.string.auth_verification_title), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.auth_verification_message, value.email), color = alignaTokens.dim)
    AlignaButton(text = stringResource(R.string.auth_check_verified), onClick = vm::checkVerification, loading = busy)
    AlignaButton(text = stringResource(R.string.auth_resend_verification), onClick = vm::resendVerification, style = AlignaButtonStyle.Ghost, loading = busy)
    AuthError(vm.result.collectAsState().value)
}

@Composable
private fun AuthError(result: AuthResult?) {
    (result as? AuthResult.Error)?.let { Text(stringResource(errorText(it.code)), color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: Int,
    email: Boolean = false,
    password: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = when { password -> KeyboardType.Password; email -> KeyboardType.Email; else -> KeyboardType.Text }),
        shape = MaterialTheme.shapes.medium,
        colors = alignaFieldColors()
    )
}

@Composable
private fun AuthScaffold(title: String, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (this.maxWidth > this.maxHeight) {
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
