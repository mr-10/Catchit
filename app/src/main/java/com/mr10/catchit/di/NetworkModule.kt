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
import okhttp3.OkHttpClient
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder().build()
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
