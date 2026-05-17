package com.mr10.catchit.di

import android.content.Context
import com.mr10.catchit.data.remote.FileDownloader
import com.mr10.catchit.data.remote.FileServer
import com.mr10.catchit.data.remote.SmbRepository
import com.mr10.catchit.data.repository.TransferRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            // NITRO SPEED: High-bandwidth connection pool
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideFileDownloader(okHttpClient: OkHttpClient, repository: TransferRepositoryImpl): FileDownloader {
        return FileDownloader(okHttpClient, repository)
    }

    @Provides
    @Singleton
    fun provideFileServer(@ApplicationContext context: Context, repository: TransferRepositoryImpl): FileServer {
        return FileServer(context, repository)
    }

    @Provides
    @Singleton
    fun provideSmbRepository(): SmbRepository {
        return SmbRepository()
    }
}
