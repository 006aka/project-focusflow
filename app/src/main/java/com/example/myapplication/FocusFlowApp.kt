package com.example.myapplication

import android.app.Application
import com.example.myapplication.data.notification.FocusNotifier
import com.example.myapplication.di.dataModule
import com.example.myapplication.di.domainModule
import com.example.myapplication.di.firebaseModule
import com.example.myapplication.di.presentationModule
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class FocusFlowApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@FocusFlowApp)
            modules(firebaseModule, dataModule, domainModule, presentationModule)
        }
        get<FocusNotifier>().createChannel()
    }
}
