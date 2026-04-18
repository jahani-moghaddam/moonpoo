package com.moonlight.moonai.di

import android.content.Context
import androidx.room.Room
import com.moonlight.moonai.LlamaCppEngine
import com.moonlight.moonai.data.database.AppDatabase
import com.moonlight.moonai.data.database.ChatDao
import com.moonlight.moonai.data.database.MessageDao
import com.moonlight.moonai.data.database.ModelDao
import com.moonlight.moonai.data.repository.ChatRepository
import com.moonlight.moonai.data.repository.ChatRepositoryImpl
import com.moonlight.moonai.data.repository.ModelRepository
import com.moonlight.moonai.data.repository.ModelRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.Binds
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideLlamaCppEngine(): LlamaCppEngine {
        return LlamaCppEngine()
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideMessageDao(database: AppDatabase): MessageDao {
        return database.messageDao()
    }

    @Provides
    fun provideChatDao(database: AppDatabase): ChatDao {
        return database.chatDao()
    }

    @Provides
    fun provideModelDao(database: AppDatabase): ModelDao {
        return database.modelDao()
    }

    @Provides
    @Singleton
    fun provideChatRepository(
        chatDao: ChatDao,
        messageDao: MessageDao
    ): ChatRepository {
        return ChatRepositoryImpl(chatDao, messageDao)
    }

    @Provides
    @Singleton
    fun provideModelRepository(
        modelDao: ModelDao
    ): ModelRepository {
        return ModelRepositoryImpl(modelDao)
    }
}

