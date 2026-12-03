package com.upchiapas.swipemarket.ui.views.auth.welcome

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.common.appViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    onRegisterClick: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: WelcomeViewModel = appViewModel { WelcomeViewModel() },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val heroAlpha = remember { Animatable(0f) }
    val heroSlide = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        launch { heroAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch { heroSlide.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        ResponsiveCenteredColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            SwipeMarketLogoMark(size = 64.dp)
            Spacer(Modifier.height(12.dp))
            AppLogo(style = MaterialTheme.typography.headlineLarge, showMark = false)
            Spacer(Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                state.showcase.forEachIndexed { idx, item ->
                    val cardAlpha = remember { Animatable(0f) }
                    val cardOffset = remember { Animatable(28f) }
                    LaunchedEffect(idx) {
                        delay(idx * 75L)
                        launch { cardAlpha.animateTo(1f, tween(280)) }
                        launch { cardOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)) }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                alpha = cardAlpha.value
                                translationY = cardOffset.value
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        shadowElevation = 2.dp,
                    ) {
                        Column {
                            Image(
                                painter = painterResource(categoryFallbackDrawable(item.category)),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(92.dp),
                            )
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    item.price,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentBlue,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = heroAlpha.value
                    translationY = heroSlide.value
                },
            ) {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = state.tagline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = NavyPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = state.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(32.dp))
                AppButton(text = "Crear cuenta", onClick = onRegisterClick, variant = AppButtonVariant.Primary)
                Spacer(Modifier.height(12.dp))
                AppButton(text = "Iniciar sesión", onClick = onLoginClick, variant = AppButtonVariant.Secondary)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Trato directo persona a persona · Vendedores validados · Sin comisiones",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
