package io.github.juelzx.crowline.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.database.CrowlineDatabase
import io.github.juelzx.crowline.core.database.dao.MissionDao
import io.github.juelzx.crowline.core.database.dao.RouteDao
import io.github.juelzx.crowline.core.database.dao.TrackPointDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CrowlineDatabase =
        Room.databaseBuilder(context, CrowlineDatabase::class.java, "crowline.db").build()

    @Provides
    fun provideRouteDao(database: CrowlineDatabase): RouteDao = database.routeDao()

    @Provides
    fun provideMissionDao(database: CrowlineDatabase): MissionDao = database.missionDao()

    @Provides
    fun provideTrackPointDao(database: CrowlineDatabase): TrackPointDao = database.trackPointDao()
}
