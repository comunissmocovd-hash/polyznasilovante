package com.polyznasilovante.app

import android.app.Application
import com.polyznasilovante.ime.android.EmojiSupport
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PolyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        EmojiSupport.init(this)
    }
}
