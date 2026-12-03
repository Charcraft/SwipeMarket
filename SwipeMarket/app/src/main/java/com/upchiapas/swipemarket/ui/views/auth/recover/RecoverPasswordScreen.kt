package com.upchiapas.swipemarket.ui.views.auth.recover

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.common.appViewModel

@Composable
fun RecoverPasswordScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: RecoverPasswordViewModel = appViewModel { RecoverPasswordViewModel(it.authRepository) },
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
                Text("Recuperar contraseña", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }

            Spacer(Modifier.height(20.dp))

            if (state.error != null) {
                AccessibleBanner(message = state.error!!, isError = true)
                Spacer(Modifier.height(14.dp))
            }

        when (state.step) {
            1 -> {
                Text("Restablece tu acceso", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Ingresa tu correo electrónico y te enviaremos un código de 6 dígitos para crear una nueva contraseña.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(20.dp))
                AppTextField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Correo electrónico",
                    placeholder = "ejemplo@correo.com",
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, tint = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                Spacer(Modifier.height(24.dp))
                AppButton(text = "Enviar código", onClick = viewModel::sendCode, isLoading = state.isLoading)
            }

            2 -> {
                Text("Revisa tu correo", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                Spacer(Modifier.height(6.dp))
                Text(state.infoMessage ?: "Ingresa el código de 6 dígitos y tu nueva contraseña.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                if (!state.demoOtpHint.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(color = AmberSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Código generado (modo demostración): ${state.demoOtpHint}",
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyPrimary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                AppTextField(
                    value = state.otp,
                    onValueChange = viewModel::onOtpChange,
                    label = "Código de 6 dígitos",
                    placeholder = "123456",
                    leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null, tint = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = state.newPassword,
                    onValueChange = viewModel::onNewPasswordChange,
                    label = "Nueva contraseña",
                    placeholder = "Mínimo 8 caracteres",
                    isPassword = true,
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary) },
                )
                Spacer(Modifier.height(24.dp))
                AppButton(text = "Actualizar contraseña", onClick = viewModel::confirmReset, isLoading = state.isLoading)
            }

            else -> {
                EmptyStateView(
                    icon = Icons.Filled.CheckCircle,
                    title = "Contraseña actualizada",
                    subtitle = "Ya puedes iniciar sesión con tu nueva contraseña.",
                    actionLabel = "Volver a iniciar sesión",
                    onAction = onDone,
                )
            }
        }
        }
    }
}
