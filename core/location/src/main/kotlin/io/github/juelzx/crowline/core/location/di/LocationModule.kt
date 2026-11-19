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
import io.github.juelzx.crowline.core.domain.location.HeadingSensor
import io.github.juelzx.crowline.core.domain.location.LocationSettings
import io.github.juelzx.crowline.core.domain.location.LocationTracker
import io.github.juelzx.crowline.core.domain.location.PlaceSearch
import io.github.juelzx.crowline.core.domain.location.ReverseGeocoder
import io.github.juelzx.crowline.core.location.AndroidLocationSettings
import io.github.juelzx.crowline.core.location.AndroidReverseGeocoder
import io.github.juelzx.crowline.core.location.FusedLocationTracker
import io.github.juelzx.crowline.core.location.PhotonPlaceSearch
import io.github.juelzx.crowline.core.location.RotationVectorHeadingSensor

@Module
@InstallIn(SingletonComponent::class)
internal abstract class LocationModule {

    @Binds
    abstract fun bindLocationTracker(impl: FusedLocationTracker): LocationTracker

    @Binds
    abstract fun bindReverseGeocoder(impl: AndroidReverseGeocoder): ReverseGeocoder

    @Binds
    abstract fun bindPlaceSearch(impl: PhotonPlaceSearch): PlaceSearch

    @Binds
    abstract fun bindHeadingSensor(impl: RotationVectorHeadingSensor): HeadingSensor

    @Binds
    abstract fun bindLocationSettings(impl: AndroidLocationSettings): LocationSettings

    companion object {
        @Provides
        fun provideFusedLocationClient(@ApplicationContext context: Context): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
    }
}
