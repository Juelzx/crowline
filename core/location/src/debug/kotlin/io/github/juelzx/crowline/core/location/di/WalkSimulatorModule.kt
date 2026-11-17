package io.github.juelzx.crowline.core.location.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.domain.location.WalkSimulator
import io.github.juelzx.crowline.core.location.MockLocationWalkSimulator

/** Debug builds: simulated walks through mock locations. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class WalkSimulatorModule {
    @Binds
    abstract fun bindWalkSimulator(impl: MockLocationWalkSimulator): WalkSimulator
}
