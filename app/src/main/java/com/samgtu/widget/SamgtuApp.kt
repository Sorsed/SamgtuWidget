package com.samgtu.widget

import android.app.Application
import android.content.Context
import com.samgtu.widget.data.local.SchedulePreferencesStore
import com.samgtu.widget.data.remote.SamgtuRemoteDataSource
import com.samgtu.widget.data.repository.SamgtuRepository
import com.samgtu.widget.work.ScheduleSyncWorker

class AppContainer(context: Context) {
    val remoteDataSource = SamgtuRemoteDataSource()
    val preferencesStore = SchedulePreferencesStore(context.applicationContext)
    val repository = SamgtuRepository(remoteDataSource, preferencesStore)
}

class SamgtuApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ScheduleSyncWorker.schedulePeriodic(this)
    }

    companion object {
        fun container(context: Context): AppContainer =
            (context.applicationContext as SamgtuApp).container
    }
}
