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

class ApkIconFetcher(
    private val context: Context,
    private val data: Uri
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val path = data.path ?: return null
        val iconBitmap = ThumbnailProvider.getApkIcon(context, path)
        if (iconBitmap != null) {
            return DrawableResult(
                drawable = BitmapDrawable(context.resources, iconBitmap),
                isSampled = false,
                dataSource = DataSource.DISK
            )
        }
        return null
    }

    class Factory(private val context: Context) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (isApk(data, options)) {
                return ApkIconFetcher(context, data)
            }
            return null
        }

        private fun isApk(data: Uri, options: Options): Boolean {
            return data.toString().endsWith(".apk", ignoreCase = true) || 
                   options.parameters.value<String>("mime_type") == "application/vnd.android.package-archive"
        }
    }
}
