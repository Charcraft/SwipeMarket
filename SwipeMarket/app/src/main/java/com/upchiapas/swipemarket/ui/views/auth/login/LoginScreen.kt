package com.upchiapas.swipemarket.ui.views.auth.login

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.common.appViewModel

@Composable
fun LoginScreen(
    sessionExpired: Boolean,
    onBack: () -> Unit,
    onLoginSuccess: (UserRole) -> Unit,
    onRegisterClick: () -> Unit,
    onForgotPasswordClick: () -> Unit,
    viewModel: LoginViewModel = appViewModel(key = "login_$sessionExpired") {
        LoginViewModel(it.authRepository, sessionExpired)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        ResponsiveCenteredColumn {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                }
                AppLogo(style = MaterialTheme.typography.titleLarge)
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Inicia sesión",
                style = MaterialTheme.typography.headlineMedium,
                color = NavyPrimary,
                modifier = Modifier.semantics { heading() },
            )
        Spacer(Modifier.height(4.dp))
        Text(
            "Ingresa tus datos para continuar descubriendo productos locales.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        if (state.sessionExpiredBanner) {
            Spacer(Modifier.height(16.dp))
            AccessibleBanner(
                message = "Tu sesión expiró. Inicia sesión de nuevo.",
                isWarning = true,
                onDismiss = viewModel::dismissBanner,
            )
        }

        if (state.bannerError != null) {
            Spacer(Modifier.height(16.dp))
            AccessibleBanner(
                message = state.bannerError!!,
                isError = true,
                onDismiss = viewModel::dismissBanner,
            )
        }

        Spacer(Modifier.height(20.dp))
        AppTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = "Correo electrónico",
            placeholder = "ejemplo@correo.com",
            errorMessage = state.emailError,
            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )

        Spacer(Modifier.height(14.dp))
        AppTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = "Contraseña",
            placeholder = "••••••••",
            isPassword = true,
            errorMessage = state.passwordError,
            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.login(onLoginSuccess) }),
        )

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = onForgotPasswordClick) {
                Text("Olvidé mi contraseña", color = AccentBlue)
            }
        }

        Spacer(Modifier.height(12.dp))
        AppButton(
            text = "Iniciar sesión",
            onClick = { viewModel.login(onLoginSuccess) },
            isLoading = state.isLoading,
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("¿No tienes cuenta? ", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            TextButton(
                onClick = onRegisterClick,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Crear cuenta", style = MaterialTheme.typography.labelLarge, color = AccentBlue)
            }
        }

        Spacer(Modifier.height(20.dp))
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Acceso rápido de demostración (3 roles)", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    AssistChip(
                        onClick = { viewModel.fillDemoAccount("cliente@swipemarket.mx", "Cliente123!") },
                        label = { Text("Cliente", maxLines = 1) },
                    )
                    AssistChip(
                        onClick = { viewModel.fillDemoAccount("vendedor@swipemarket.mx", "Vendedor123!") },
                        label = { Text("Vendedor", maxLines = 1) },
                    )
                    AssistChip(
                        onClick = { viewModel.fillDemoAccount("admin@swipemarket.mx", "Admin1234!") },
                        label = { Text("Admin", maxLines = 1) },
                    )
                }
            }
        }
        }
    }
}
