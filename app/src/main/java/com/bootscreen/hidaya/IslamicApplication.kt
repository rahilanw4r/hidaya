package com.bootscreen.hidaya

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.bootscreen.hidaya.core.update.PlayStoreUpdateWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Application entry point configuring Hilt dependency injection and WorkManager. */
@HiltAndroidApp
class IslamicApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        PlayStoreUpdateWorker.schedule(this)
    }
}
