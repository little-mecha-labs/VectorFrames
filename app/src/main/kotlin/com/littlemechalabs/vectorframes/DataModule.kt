package com.littlemechalabs.vectorframes

import android.content.Context
import com.littlemechalabs.vectorframes.core.data.DocumentRepository
import com.littlemechalabs.vectorframes.core.data.FileDocumentRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun documentRepository(
        @ApplicationContext context: Context,
    ): DocumentRepository = FileDocumentRepository(File(context.filesDir, "documents"))
}
