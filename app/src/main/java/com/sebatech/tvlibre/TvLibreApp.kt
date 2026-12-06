package com.sebatech.tvlibre

import android.app.Application
import com.sebatech.tvlibre.data.FailedChannelStore
import com.squareup.picasso.OkHttp3Downloader
import com.squareup.picasso.Picasso
import okhttp3.OkHttpClient

class TvLibreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FailedChannelStore.init(this)

        // Wikimedia (y otros) rechazan el User-Agent por defecto de OkHttp con 403,
        // por eso muchos logos no cargaban. Se manda un User-Agent propio.
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "FriTV/1.0 (Android; app de TV personal)")
                        .build()
                )
            }
            .build()
        runCatching {
            Picasso.setSingletonInstance(
                Picasso.Builder(this).downloader(OkHttp3Downloader(client)).build()
            )
        }
    }
}
