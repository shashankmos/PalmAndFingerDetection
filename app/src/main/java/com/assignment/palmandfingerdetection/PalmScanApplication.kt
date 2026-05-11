package com.assignment.palmandfingerdetection

import android.app.Application
import com.assignment.palmandfingerdetection.di.AppContainer

class PalmScanApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
