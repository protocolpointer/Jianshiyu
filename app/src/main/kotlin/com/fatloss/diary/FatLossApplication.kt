package com.fatloss.diary

import android.app.Application
import com.fatloss.diary.di.AppContainer

class FatLossApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
