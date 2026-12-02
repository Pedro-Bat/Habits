package com.pedro.habito

import android.app.Application
import com.pedro.habito.notify.Notifier

class HabitoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
    }
}
