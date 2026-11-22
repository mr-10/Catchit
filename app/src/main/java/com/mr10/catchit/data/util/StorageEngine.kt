package com.mr10.catchit.data.util

import android.content.Context
import android.media.MediaScannerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object StorageEngine {

    /**
     * Safely saves or replaces a file.
     * @param sourceFile The file to copy from.
     * @param targetDir The directory where the file should be saved.
     * @param overwrite If true, deletes the existing file if it exists. 
     *                  If false, appends a timestamp to the name.
     */
    suspend fun saveFile(
        context: Context,
        sourceFile: File,
        targetDir: File,
        targetName: String? = null,
        overwrite: Boolean = false
    ): File = withContext(Dispatchers.IO) {
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }

        val fileName = targetName ?: sourceFile.name
        var targetFile = File(targetDir, fileName)

        if (targetFile.exists()) {
            if (overwrite) {
                targetFile.delete()
            } else {
                val nameWithoutExt = sourceFile.nameWithoutExtension
                val ext = sourceFile.extension
                val timestamp = System.currentTimeMillis()
                targetFile = File(targetDir, "${nameWithoutExt}_$timestamp.$ext")
            }
        }

        try {
            sourceFile.inputStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: IOException) {
            throw e
        }

        // Notify MediaStore about the new file
        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            null,
            null
        )

        return@withContext targetFile
    }
}
