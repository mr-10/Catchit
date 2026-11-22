package com.mr10.catchit.data.util

import android.content.ContentUris
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreHelper(private val context: Context) {

    suspend fun getFilesByCategory(category: FileCategory): List<CatchItFile> = withContext(Dispatchers.IO) {
        when (category) {
            FileCategory.IMAGES -> getImages()
            FileCategory.VIDEOS -> getVideos()
            FileCategory.MUSIC -> getAudio()
            FileCategory.DOCUMENTS -> getDocuments()
            FileCategory.APPS -> getApps()
            FileCategory.OTHERS -> getOtherFiles()
            FileCategory.FILES -> emptyList()
        }
    }

    private fun getImages(): List<CatchItFile> {
        return queryMediaStore(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            FileCategory.IMAGES,
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.DATA
            )
        )
    }

    private fun getVideos(): List<CatchItFile> {
        return queryMediaStore(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            FileCategory.VIDEOS,
            arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.DURATION
            )
        )
    }

    private fun getAudio(): List<CatchItFile> {
        return queryMediaStore(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            FileCategory.MUSIC,
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.SIZE,
                MediaStore.Audio.Media.MIME_TYPE,
                MediaStore.Audio.Media.DATE_MODIFIED,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM
            )
        )
    }

    private fun getDocuments(): List<CatchItFile> {
        val selection = "(${MediaStore.Files.FileColumns.MIME_TYPE} LIKE 'application/%' " +
                "OR ${MediaStore.Files.FileColumns.MIME_TYPE} LIKE 'text/%') " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.pdf' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.doc' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.docx' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.xls' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.xlsx' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.ppt' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.pptx' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.txt' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.csv' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.zip' " +
                "OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.rar'"
        return queryMediaStore(
            MediaStore.Files.getContentUri("external"),
            FileCategory.DOCUMENTS,
            arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.DATA
            ),
            selection,
            null
        )
    }

    private fun getOtherFiles(): List<CatchItFile> {
        val selection = "${MediaStore.Files.FileColumns.MIME_TYPE} NOT LIKE 'image/%' " +
                "AND ${MediaStore.Files.FileColumns.MIME_TYPE} NOT LIKE 'video/%' " +
                "AND ${MediaStore.Files.FileColumns.MIME_TYPE} NOT LIKE 'audio/%' " +
                "AND ${MediaStore.Files.FileColumns.MIME_TYPE} NOT LIKE 'application/pdf%' " +
                "AND ${MediaStore.Files.FileColumns.MIME_TYPE} NOT LIKE 'application/msword%' " +
                "AND ${MediaStore.Files.FileColumns.DISPLAY_NAME} NOT LIKE '%.apk'"
        return queryMediaStore(
            MediaStore.Files.getContentUri("external"),
            FileCategory.OTHERS,
            arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.DATA
            ),
            selection,
            null
        )
    }

    private fun queryMediaStore(
        uri: Uri,
        category: FileCategory,
        projection: Array<String>,
        selection: String? = null,
        selectionArgs: Array<String>? = null
    ): List<CatchItFile> {
        val files = mutableListOf<CatchItFile>()
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val mimeColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            val dataColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)

            val durationColumn = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            val artistColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn) ?: "Unknown"
                val size = cursor.getLong(sizeColumn)
                val mimeType = cursor.getString(mimeColumn)
                val dateModified = cursor.getLong(dateColumn)
                val path = if (dataColumn != -1) cursor.getString(dataColumn) else null
                val contentUri = ContentUris.withAppendedId(uri, id)

                val duration = if (durationColumn != -1) cursor.getLong(durationColumn) else null
                val artist = if (artistColumn != -1) cursor.getString(artistColumn) else null
                val album = if (albumColumn != -1) cursor.getString(albumColumn) else null

                files.add(
                    CatchItFile(
                        id = id,
                        name = name,
                        path = path,
                        uri = contentUri,
                        size = size,
                        mimeType = mimeType,
                        category = category,
                        dateModified = dateModified,
                        duration = duration,
                        artist = artist,
                        album = album
                    )
                )
            }
        }
        return files
    }

    private fun getApps(): List<CatchItFile> {
        val appsList = mutableListOf<CatchItFile>()
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        // 1. Installed User Apps
        for (appInfo in packages) {
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) continue
            if (appInfo.packageName == context.packageName) continue

            val file = File(appInfo.publicSourceDir)
            if (file.exists()) {
                val label = pm.getApplicationLabel(appInfo).toString()
                val size = file.length()
                val uri = Uri.fromFile(file)
                val dateModified = file.lastModified() / 1000

                appsList.add(
                    CatchItFile(
                        id = appInfo.packageName.hashCode().toLong(),
                        name = "$label.apk",
                        path = appInfo.publicSourceDir,
                        uri = uri,
                        size = size,
                        mimeType = "application/vnd.android.package-archive",
                        category = FileCategory.APPS,
                        dateModified = dateModified,
                        packageName = appInfo.packageName
                    )
                )
            }
        }

        // 2. Standalone APK files on device
        val apkSelection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.apk' " +
                "OR ${MediaStore.Files.FileColumns.MIME_TYPE} = 'application/vnd.android.package-archive'"
        val apkFiles = queryMediaStore(
            MediaStore.Files.getContentUri("external"),
            FileCategory.APPS,
            arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.MIME_TYPE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.DATA
            ),
            apkSelection,
            null
        )

        val existingPaths = appsList.mapNotNull { it.path }.toSet()
        for (apk in apkFiles) {
            if (apk.path != null && !existingPaths.contains(apk.path)) {
                appsList.add(apk)
            }
        }

        return appsList
    }

    suspend fun getFileFromUri(uri: Uri): CatchItFile? = withContext(Dispatchers.IO) {
        val scheme = uri.scheme
        if (scheme == "file") {
            val file = File(uri.path ?: return@withContext null)
            return@withContext CatchItFile(
                id = file.hashCode().toLong(),
                name = file.name,
                path = file.absolutePath,
                uri = uri,
                size = file.length(),
                mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream",
                category = FileCategory.OTHERS,
                dateModified = file.lastModified() / 1000
            )
        } else if (scheme == "content") {
            var fileName = "Shared_File"
            var fileSize = 0L
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = it.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex != -1) fileName = it.getString(nameIndex) ?: "Shared_File"
                    if (sizeIndex != -1) fileSize = it.getLong(sizeIndex)
                }
            }
            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            return@withContext CatchItFile(
                id = uri.hashCode().toLong(),
                name = fileName,
                path = uri.toString(),
                uri = uri,
                size = fileSize,
                mimeType = mimeType,
                category = FileCategory.OTHERS,
                dateModified = System.currentTimeMillis() / 1000
            )
        }
        return@withContext null
    }

    suspend fun extractApkToDownloads(file: CatchItFile): File? = withContext(Dispatchers.IO) {
        try {
            val sourcePath = file.path ?: return@withContext null
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists()) return@withContext null

            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val catchItDir = File(downloadsDir, "CatchIt")
            if (!catchItDir.exists()) {
                catchItDir.mkdirs()
            }

            val targetFile = File(catchItDir, file.name)
            sourceFile.copyTo(targetFile, overwrite = true)
            return@withContext targetFile
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
}

