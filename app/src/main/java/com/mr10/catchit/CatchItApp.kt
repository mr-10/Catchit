package com.mr10.catchit

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.mr10.catchit.data.util.ApkIconFetcher
import com.mr10.catchit.data.util.VideoThumbnailFetcher

class CatchItApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(ApkIconFetcher.Factory(this@CatchItApp))
                add(VideoThumbnailFetcher.Factory(this@CatchItApp))
            }
            .build()
    }
}
