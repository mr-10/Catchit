package com.mr10.catchit.data.util

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import java.io.File

class VideoThumbnailFetcher(
    private val context: Context,
    private val data: Uri
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val path = data.path ?: return null
        val file = File(path)
        val bitmap = ThumbnailProvider.getThumbnail(context, file)
        if (bitmap != null) {
            return DrawableResult(
                drawable = BitmapDrawable(context.resources, bitmap),
                isSampled = false,
                dataSource = DataSource.DISK
            )
        }
        return null
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (isVideo(data)) {
                return VideoThumbnailFetcher(context, data)
            }
            return null
        }

        private fun isVideo(data: Uri): Boolean {
            val path = data.path ?: return false
            val extensions = listOf(".mp4", ".mkv", ".avi", ".mov", ".3gp", ".webm")
            return extensions.any { path.endsWith(it, true) }
        }
    }
}
