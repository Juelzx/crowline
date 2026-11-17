package io.github.juelzx.crowline.core.location.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.domain.location.SimulationState
import io.github.juelzx.crowline.core.domain.location.WalkSimulator
import io.github.juelzx.crowline.core.model.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Release builds: no simulation, and no mock-location permission in the manifest. */
@Module
@InstallIn(SingletonComponent::class)
internal object WalkSimulatorModule {
    @Provides
    fun provideWalkSimulator(): WalkSimulator = UnavailableWalkSimulator
}

private object UnavailableWalkSimulator : WalkSimulator {
    override val isAvailable: Boolean = false
    override val state: StateFlow<SimulationState> = MutableStateFlow(SimulationState.Idle)

    override fun start(start: GeoPoint, end: GeoPoint) = Unit

    override fun stop() = Unit
}
