package com.anivora.app.di

import com.anivora.app.data.remote.AnimeApiService
import com.anivora.app.data.repository.AnimeRepositoryImpl
import com.anivora.app.domain.repository.AnimeRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAnimeRepository(
        impl: AnimeRepositoryImpl
    ): AnimeRepository

    companion object {
        @Provides
        @Singleton
        fun provideAnimeApiService(
            retrofit: Retrofit
        ): AnimeApiService = retrofit.create(AnimeApiService::class.java)
    
    }
}
