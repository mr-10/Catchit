package com.mr10.catchit.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.mr10.catchit.data.model.CatchItFile
import com.mr10.catchit.data.model.FileCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ThumbnailProvider {

    private val memoryCache = object : LruCache<String, Bitmap>(40 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun getFromCache(key: String): Bitmap? = memoryCache.get(key)
    fun putToCache(key: String, bitmap: Bitmap) {
        memoryCache.put(key, bitmap)
    }

    suspend fun getThumbnail(context: Context, file: File): Bitmap? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        val dummyCatchItFile = CatchItFile(
            id = file.absolutePath.hashCode().toLong(),
            name = file.name,
            path = file.absolutePath,
            uri = Uri.fromFile(file),
            size = file.length(),
            mimeType = null,
            category = if (isVideoName(file.name)) FileCategory.VIDEOS else if (file.name.endsWith(".apk", true)) FileCategory.APPS else FileCategory.IMAGES,
            dateModified = file.lastModified() / 1000
        )
        return@withContext loadThumbnail(context, dummyCatchItFile)
    }

    fun getApkIcon(context: Context, path: String): Bitmap? {
        val pm = context.packageManager
        try {
            val info = pm.getPackageArchiveInfo(path, 0)
            val appInfo = info?.applicationInfo
            if (appInfo != null) {
                appInfo.sourceDir = path
                appInfo.publicSourceDir = path
                val drawable = appInfo.loadIcon(pm)
                return drawableToBitmap(drawable)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    suspend fun loadThumbnail(context: Context, file: CatchItFile): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "${file.category}_${file.id}_${file.dateModified}_${file.packageName ?: ""}"
        getFromCache(cacheKey)?.let { return@withContext it }

        val bitmap: Bitmap? = when (file.category) {
            FileCategory.VIDEOS -> loadVideoThumbnail(context, file)
            FileCategory.APPS -> loadAppIcon(context, file)
            FileCategory.IMAGES -> loadImageThumbnail(context, file)
            else -> null
        }

        if (bitmap != null) {
            putToCache(cacheKey, bitmap)
        }
        return@withContext bitmap
    }

    private fun loadVideoThumbnail(context: Context, file: CatchItFile): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val bitmap = context.contentResolver.loadThumbnail(file.uri, Size(320, 240), null)
                if (bitmap != null) return bitmap
            } catch (e: Exception) {
                // Fallthrough
            }
        }

        if (!file.path.isNullOrEmpty()) {
            val f = File(file.path)
            if (f.exists()) {
                try {
                    val bitmap = ThumbnailUtils.createVideoThumbnail(file.path, MediaStore.Video.Thumbnails.MINI_KIND)
                    if (bitmap != null) return bitmap
                } catch (e: Exception) {
                    // Fallthrough
                }
            }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, file.uri)
            val bitmap = retriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (bitmap != null) return bitmap
        } catch (e: Exception) {
            if (!file.path.isNullOrEmpty()) {
                try {
                    retriever.setDataSource(file.path)
                    val bitmap = retriever.getFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.frameAtTime
                    if (bitmap != null) return bitmap
                } catch (e2: Exception) {
                    // Ignore
                }
            }
        } finally {
            try { retriever.release() } catch (e: Exception) {}
        }

        return null
    }

    private fun loadAppIcon(context: Context, file: CatchItFile): Bitmap? {
        val pm = context.packageManager
        if (!file.packageName.isNullOrEmpty()) {
            try {
                val drawable = pm.getApplicationIcon(file.packageName)
                return drawableToBitmap(drawable)
            } catch (e: Exception) {
                // Fallback to path
            }
        }

        if (!file.path.isNullOrEmpty()) {
            val f = File(file.path)
            if (f.exists()) {
                return getApkIcon(context, file.path)
            }
        }
        return null
    }

    private fun loadImageThumbnail(context: Context, file: CatchItFile): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                return context.contentResolver.loadThumbnail(file.uri, Size(300, 300), null)
            } catch (e: Exception) {
                // Fallback
            }
        }
        return null
    }

    fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val w = drawable.intrinsicWidth.coerceAtLeast(1)
        val h = drawable.intrinsicHeight.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun isVideoName(name: String): Boolean {
        val extensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".3gp", ".webm")
        return extensions.any { name.endsWith(it, true) }
    }
}
