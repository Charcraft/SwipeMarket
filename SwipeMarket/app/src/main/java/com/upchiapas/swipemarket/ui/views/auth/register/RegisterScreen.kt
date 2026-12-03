package com.upchiapas.swipemarket.ui.views.auth.register

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun RegisterScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onRegistered: (UserRole) -> Unit,
    viewModel: RegisterViewModel = appViewModel { RegisterViewModel(it.authRepository, it.catalogRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progress by animateFloatAsState(
        targetValue = state.step / 3f,
        animationSpec = tween(260),
        label = "register_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .systemBarsPadding()
            .imePadding()
            .padding(20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 560.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { if (!viewModel.previousStep()) onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                }
                Text("Paso ${state.step} de 3", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }

            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
                color = AccentBlue,
                trackColor = BorderLight,
            )

            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                AccessibleBanner(message = state.error!!, isError = true)
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(tween(240)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200)) { -it / 3 } + fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(240)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(180)))
                    }
                },
                modifier = Modifier.weight(1f),
                label = "register_steps",
            ) { step ->
                when (step) {
                    1 -> Column(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text("Tus datos", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(6.dp))
                            Text("Crea tu cuenta para descubrir o publicar artículos locales.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(20.dp))

                            AppTextField(
                                value = state.fullName,
                                onValueChange = viewModel::onFullNameChange,
                                label = "Nombre completo",
                                placeholder = "Ej. Mariana Hernández",
                                errorMessage = state.nameError,
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = TextSecondary) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            )
                            Spacer(Modifier.height(14.dp))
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
                                placeholder = "Mínimo 8 caracteres",
                                isPassword = true,
                                errorMessage = state.passwordError,
                                supportingText = "Mínimo 8 caracteres",
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = TextSecondary) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("¿Ya tienes cuenta? ", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                TextButton(
                                    onClick = onLoginClick,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Inicia sesión", color = AccentBlue, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        AppButton(text = "Continuar", onClick = viewModel::nextStep)
                    }

                    2 -> Column(modifier = Modifier.fillMaxSize()) {
                        Text("¿Dónde te encuentras?", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary, modifier = Modifier.semantics { heading() })
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Usaremos tu zona para mostrarte productos cercanos. No usamos tu GPS.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(14.dp))
                        AppTextField(
                            value = state.zoneSearch,
                            onValueChange = viewModel::onZoneSearchChange,
                            placeholder = "Buscar municipio o zona...",
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.filteredZones, key = { it.id }) { zone ->
                                val selected = state.selectedZoneId == zone.id
                                Surface(
                                    onClick = { viewModel.onSelectZone(zone.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) AccentBlue.copy(alpha = 0.09f) else SurfaceWhite,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AccentBlue else BorderLight),
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(zone.name, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            Text("${zone.state} · ${zone.region}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        if (selected) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Seleccionada", tint = AccentBlue)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AppButton(text = "Continuar", onClick = viewModel::nextStep)
                    }

                    else -> Column(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text("¿Cómo quieres usar SwipeMarket?", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary, modifier = Modifier.semantics { heading() })
                            Spacer(Modifier.height(6.dp))
                            Text("Elige tu perfil principal para personalizar tu experiencia.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(20.dp))

                            RoleOptionCard(
                                title = "Quiero comprar (Cliente)",
                                subtitle = "Descubre productos con swipe y feed, guarda favoritos, chatea con vendedores validados y califica tus tratos.",
                                selected = state.selectedRole == UserRole.CLIENT,
                                onClick = { viewModel.onSelectRole(UserRole.CLIENT) },
                            )
                            Spacer(Modifier.height(12.dp))
                            RoleOptionCard(
                                title = "Quiero vender (Vendedor)",
                                subtitle = "Publica ropa, trastes o comida casera en tu zona. Tu cuenta pasará por una validación rápida de identidad antes de publicar.",
                                selected = state.selectedRole == UserRole.SELLER,
                                onClick = { viewModel.onSelectRole(UserRole.SELLER) },
                            )
                        }
                        AppButton(
                            text = "Crear cuenta",
                            onClick = { viewModel.submit(onRegistered) },
                            isLoading = state.isSubmitting,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) AccentBlue.copy(alpha = 0.08f) else SurfaceWhite,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AccentBlue else BorderLight),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            if (selected) {
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Filled.CheckCircle, contentDescription = "Seleccionado", tint = AccentBlue)
            }
        }
    }
}
