package io.github.juelzx.crowline.core.data.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.data.repository.Clock
import io.github.juelzx.crowline.core.data.repository.OfflineMissionRepository
import io.github.juelzx.crowline.core.data.repository.OfflineRouteRepository
import io.github.juelzx.crowline.core.data.repository.SystemClock
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun bindRouteRepository(impl: OfflineRouteRepository): RouteRepository

    @Binds
    abstract fun bindMissionRepository(impl: OfflineMissionRepository): MissionRepository

    @Binds
    abstract fun bindClock(impl: SystemClock): Clock
}
