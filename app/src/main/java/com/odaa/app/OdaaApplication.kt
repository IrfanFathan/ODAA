package com.odaa.app

import android.app.Application

class OdaaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: OdaaApplication
            private set
    }
}
