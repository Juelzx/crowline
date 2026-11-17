package io.github.juelzx.crowline.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.data.repository.Clock
import io.github.juelzx.crowline.core.data.repository.DataStoreSettingsRepository
import io.github.juelzx.crowline.core.data.repository.OfflineMissionRepository
import io.github.juelzx.crowline.core.data.repository.OfflineRouteRepository
import io.github.juelzx.crowline.core.data.repository.OfflineTrackRepository
import io.github.juelzx.crowline.core.data.repository.SystemClock
import io.github.juelzx.crowline.core.domain.repository.MissionRepository
import io.github.juelzx.crowline.core.domain.repository.RouteRepository
import io.github.juelzx.crowline.core.domain.repository.SettingsRepository
import io.github.juelzx.crowline.core.domain.repository.TrackRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    @Binds
    abstract fun bindRouteRepository(impl: OfflineRouteRepository): RouteRepository

    @Binds
    abstract fun bindMissionRepository(impl: OfflineMissionRepository): MissionRepository

    @Binds
    abstract fun bindTrackRepository(impl: OfflineTrackRepository): TrackRepository

    @Binds
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindClock(impl: SystemClock): Clock

    companion object {
        /** One DataStore per file and process, hence a singleton. */
        @Provides
        @Singleton
        fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(produceFile = { context.preferencesDataStoreFile("settings") })
    }
}
