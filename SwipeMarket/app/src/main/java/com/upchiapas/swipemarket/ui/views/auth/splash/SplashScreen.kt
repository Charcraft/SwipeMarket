package com.upchiapas.swipemarket.ui.views.auth.splash

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.ui.components.AppLogo
import com.upchiapas.swipemarket.ui.components.SwipeMarketLogoMark
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.common.appViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: (String) -> Unit,
    viewModel: SplashViewModel = appViewModel { SplashViewModel(it.authRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val logoScale = remember { Animatable(0.6f) }
    val logoAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlide = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            )
        }
        launch { logoAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        delay(120)
        launch { textAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
        launch { textSlide.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) }
    }

    LaunchedEffect(state.destination) {
        state.destination?.let { onFinished(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            SwipeMarketLogoMark(
                size = 104.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                },
            )
            Spacer(Modifier.height(20.dp))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textSlide.value
                },
            ) {
                AppLogo(style = MaterialTheme.typography.headlineLarge, showMark = false)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Comercio local con trato directo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(28.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(120.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = AccentBlue,
                    trackColor = BorderLight,
                )
            }
        }
    }
}
