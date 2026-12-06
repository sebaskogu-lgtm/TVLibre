package com.sebatech.tvlibre

import android.app.Application
import com.sebatech.tvlibre.data.FailedChannelStore

class TvLibreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FailedChannelStore.init(this)
    }
}
