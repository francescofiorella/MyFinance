package com.frafio.myfinance.core.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

// The source of "now", so tests can fix the date.
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {

    @Provides
    fun providesClock(): Clock = Clock.systemDefaultZone()
}
