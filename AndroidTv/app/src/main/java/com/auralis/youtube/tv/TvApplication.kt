package com.auralis.youtube.tv

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.auralis.youtube.tv.data.SettingsStore
import com.auralis.youtube.tv.data.TvLibraryStore
import com.auralis.youtube.tv.data.YouTubeRepository
import com.auralis.youtube.tv.network.OkHttpDownloader
import org.schabi.newpipe.extractor.NewPipe

class TvApplication : Application(), ImageLoaderFactory {

    lateinit var settingsStore: SettingsStore
        private set
    lateinit var libraryStore: TvLibraryStore
        private set
    lateinit var repository: YouTubeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NewPipe.init(OkHttpDownloader.instance)
        settingsStore = SettingsStore(this)
        libraryStore = TvLibraryStore(this)
        repository = YouTubeRepository()
    }

    /**
     * Capped memory cache for low-RAM Thomson Android TVs (1.5GB - 2GB RAM)
     * plus OkHttp AdBlock client reuse.
     */
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(OkHttpDownloader.sharedClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(48L * 1024 * 1024)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}

