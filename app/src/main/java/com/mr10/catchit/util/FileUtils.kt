package com.mr10.catchit.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.mr10.catchit.domain.model.DeviceFile
import com.mr10.catchit.domain.model.FileType
import java.io.File
import java.net.URLConnection

object FileUtils {

    fun getImages(context: Context): List<DeviceFile> {
        return queryFiles(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, FileType.IMAGE)
    }

    fun getVideos(context: Context): List<DeviceFile> {
        return queryFiles(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, FileType.VIDEO)
    }

    fun getAudio(context: Context): List<DeviceFile> {
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        return queryFiles(context, MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, FileType.AUDIO, selection)
    }

    fun getApps(context: Context): List<DeviceFile> {
        val apps = mutableListOf<DeviceFile>()
        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        
        for (app in installedApps) {
            val launchIntent = pm.getLaunchIntentForPackage(app.packageName) ?: continue
            val file = File(app.publicSourceDir)
            if (file.exists()) {
                val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                apps.add(DeviceFile(
                    id = app.packageName.hashCode().toLong(),
                    name = "${pm.getApplicationLabel(app)}.apk",
                    size = file.length(),
                    path = file.absolutePath,
                    uri = Uri.parse("package:${app.packageName}"),
                    type = FileType.APK,
                    mimeType = "application/vnd.android.package-archive",
                    dateModified = file.lastModified(),
                    bucketName = if (isSystem) "System" else "User"
                ))
            }
        }
        return apps.sortedByDescending { it.dateModified }
    }

    fun listFiles(dir: File): List<DeviceFile> {
        val results = mutableListOf<DeviceFile>()
        val files = dir.listFiles() ?: return emptyList()
        
        for (f in files) {
            if (f.name.startsWith(".")) continue
            val isDir = f.isDirectory
            val path = f.absolutePath
            val type = if (isDir) FileType.DOCUMENT else getFileType(f.name)
            
            results.add(DeviceFile(
                id = path.hashCode().toLong(),
                name = f.name,
                size = if (isDir) 0 else f.length(),
                path = path,
                uri = Uri.fromFile(f),
                type = type,
                mimeType = if (isDir) "inode/directory" else URLConnection.guessContentTypeFromName(f.name) ?: "application/octet-stream",
                dateModified = f.lastModified(),
                bucketName = dir.name
            ))
        }
        return results.sortedWith(compareBy({ !it.mimeType.contains("directory") }, { it.name.lowercase() }))
    }

    private fun getFileType(fileName: String): FileType {
        val ext = fileName.substringAfterLast(".", "").lowercase()
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif" -> FileType.IMAGE
            "mp4", "mkv", "avi", "3gp", "webm" -> FileType.VIDEO
            "mp3", "wav", "m4a", "ogg", "flac" -> FileType.AUDIO
            "apk" -> FileType.APK
            else -> FileType.DOCUMENT
        }
    }

    private fun queryFiles(context: Context, contentUri: Uri, type: FileType, selection: String? = null): List<DeviceFile> {
        val files = mutableListOf<DeviceFile>()
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATA,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )

        context.contentResolver.query(contentUri, projection, selection, null, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATA)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val data = cursor.getString(dataCol) ?: ""
                files.add(DeviceFile(
                    id = cursor.getLong(idCol),
                    name = cursor.getString(nameCol) ?: "Unknown",
                    size = cursor.getLong(sizeCol),
                    path = data,
                    uri = Uri.withAppendedPath(contentUri, cursor.getLong(idCol).toString()),
                    type = type,
                    mimeType = cursor.getString(mimeCol) ?: "application/octet-stream",
                    dateModified = cursor.getLong(dateCol),
                    bucketName = data.substringBeforeLast("/", "Internal").substringAfterLast("/")
                ))
            }
        }
        return files
    }
}
