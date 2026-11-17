package io.github.juelzx.crowline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.juelzx.crowline.core.designsystem.format.LocalUnitSystem
import io.github.juelzx.crowline.core.designsystem.theme.CrowlineTheme
import io.github.juelzx.crowline.ui.CrowlineApp

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalUnitSystem provides unitSystem) {
                CrowlineTheme {
                    val needsOnboarding by viewModel.needsOnboarding.collectAsStateWithLifecycle()
                    when (val startWithOnboarding = needsOnboarding) {
                        // One DataStore read, typically a few milliseconds: keep the plain background.
                        null -> Box(
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background),
                        )
                        else -> CrowlineApp(
                            startWithOnboarding = startWithOnboarding,
                            runningMissionId = viewModel.runningMissionId,
                        )
                    }
                }
            }
        }
    }
}
