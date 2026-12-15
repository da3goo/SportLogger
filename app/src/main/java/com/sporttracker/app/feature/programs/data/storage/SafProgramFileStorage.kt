package com.sporttracker.app.feature.programs.data.storage

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

interface ProgramFileStorage {
    suspend fun readText(uri: Uri): String
    suspend fun writeText(uri: Uri, content: String)
}

@Singleton
class SafProgramFileStorage @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ProgramFileStorage {

    override suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: throw IOException("Не удалось открыть выбранный файл для чтения.")
    }

    override suspend fun writeText(uri: Uri, content: String): Unit = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
            it.write(content)
        } ?: throw IOException("Не удалось открыть файл для записи.")
    }
}
