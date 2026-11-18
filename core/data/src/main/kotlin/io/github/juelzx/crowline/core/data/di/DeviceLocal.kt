package io.github.juelzx.crowline.core.data.di

import javax.inject.Qualifier

/**
 * DataStore for state that belongs to this installation only and is excluded from Android
 * backup, so a reinstall or a new phone starts fresh (e.g. the accepted safety notice).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class DeviceLocal
