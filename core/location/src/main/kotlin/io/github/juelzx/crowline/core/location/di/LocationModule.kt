package io.github.juelzx.crowline.core.location.di

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.location.ReverseGeocoder
import io.github.juelzx.crowline.core.location.AndroidReverseGeocoder
import io.github.juelzx.crowline.core.location.FusedLocationTracker

@Module
@InstallIn(SingletonComponent::class)
internal abstract class LocationModule {

    @Binds
    abstract fun bindLocationTracker(impl: FusedLocationTracker): LocationTracker

    @Binds
    abstract fun bindReverseGeocoder(impl: AndroidReverseGeocoder): ReverseGeocoder

    companion object {
        @Provides
        fun provideFusedLocationClient(@ApplicationContext context: Context): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
    }
}
