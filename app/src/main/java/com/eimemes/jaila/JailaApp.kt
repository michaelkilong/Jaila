package com.eimemes.jaila

import android.app.Application
import android.content.Context
import com.eimemes.jaila.data.LibraryStore
import com.eimemes.jaila.data.Settings

class JailaApp : Application() {
    lateinit var settings: Settings
        private set
    lateinit var library: LibraryStore
        private set

    override fun onCreate() {
        super.onCreate()
        settings = Settings(this)
        library = LibraryStore(this)
    }
}

val Context.jaila: JailaApp get() = applicationContext as JailaApp
