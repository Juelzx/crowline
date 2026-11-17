package io.github.juelzx.crowline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.ui.CrowlineApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CrowlineTheme {
                CrowlineApp()
            }
        }
    }
}
