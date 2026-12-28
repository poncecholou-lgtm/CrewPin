package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.repository.CrewPinRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestore
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class CrewPinApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            runCatching {
                FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
            }
        }
    }

    val firestore: FirebaseFirestore? by lazy {
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            runCatching {
                FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
            }.getOrNull()
        } else {
            null
        }
    }

    val repository: CrewPinRepository? by lazy {
        firestore?.let { CrewPinRepository(it) }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("Accept", "image/webp,image/apng,image/gif,image/*,*/*;q=0.8")
                    .header("User-Agent", "CrewPinAndroid/1.0")
                    .build()
                chain.proceed(req)
            }
            .build()

        // Phones with about 3 GB of RAM or less
        val lowEnd = detectLowEndDevice(this)

        return ImageLoader.Builder(this)
            .allowRgb565(lowEnd)
            .okHttpClient(okHttpClient)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (lowEnd) 0.15 else 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .crossfade(!lowEnd)
            .build()
    }

    companion object {
        fun detectLowEndDevice(context: Context): Boolean {
            return runCatching {
                val am = context.getSystemService(ActivityManager::class.java) ?: return@runCatching false
                val memory = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memory)
                am.isLowRamDevice ||
                    am.memoryClass <= 192 ||
                    memory.totalMem in 1L..3_500_000_000L
            }.getOrDefault(false)
        }
    }
}
