package com.promyth74.armax

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.promyth74.armax.core.theme.ArmaxTheme
import com.promyth74.armax.ui.ArmaxHomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ArmaxTheme {
                ArmaxHomeScreen()
            }
        }
    }
}
