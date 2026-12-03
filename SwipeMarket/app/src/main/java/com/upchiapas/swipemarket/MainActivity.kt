package com.upchiapas.swipemarket

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.upchiapas.swipemarket.navigation.SwipeMarketNavGraph
import com.upchiapas.swipemarket.ui.theme.SwipeMarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Garantiza íconos oscuros legibles sobre la barra superior blanca incluso si el teléfono usa tema oscuro
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            SwipeMarketTheme {
                SwipeMarketNavGraph()
            }
        }
    }
}
