package com.example.myapplication.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.myapplication.data.analytics.FirebaseAnalyticsTracker
import com.example.myapplication.data.common.SystemClockAdapter
import com.example.myapplication.data.local.FocusFlowDatabase
import com.example.myapplication.data.notification.AlarmSessionReminder
import com.example.myapplication.data.notification.FocusNotifier
import com.example.myapplication.data.remote.QuotesApi
import com.example.myapplication.data.remote.TaskRemoteDataSource
import com.example.myapplication.data.repository.AuthRepositoryImpl
import com.example.myapplication.data.repository.PushRepositoryImpl
import com.example.myapplication.data.repository.QuoteRepositoryImpl
import com.example.myapplication.data.repository.SettingsRepositoryImpl
import com.example.myapplication.data.repository.TaskRepositoryImpl
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.PushRepository
import com.example.myapplication.domain.repository.QuoteRepository
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.service.AnalyticsTracker
import com.example.myapplication.domain.service.Clock
import com.example.myapplication.domain.service.SessionReminder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

const val IO_DISPATCHER = "ioDispatcher"
const val APP_SCOPE = "appScope"
private const val TIMEOUT_SECONDS = 15L

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

val dataModule = module {
    single<CoroutineDispatcher>(named(IO_DISPATCHER)) { Dispatchers.IO }
    single<CoroutineScope>(named(APP_SCOPE)) {
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named(IO_DISPATCHER)))
    }

    // Local
    single {
        Room.databaseBuilder(androidContext(), FocusFlowDatabase::class.java, "focusflow.db").build()
    }
    single { get<FocusFlowDatabase>().taskDao() }
    single { get<FocusFlowDatabase>().quoteDao() }
    single<DataStore<Preferences>> { androidContext().settingsDataStore }

    // Remote
    single {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
    single {
        Retrofit.Builder()
            .baseUrl(QuotesApi.BASE_URL)
            .client(get())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    single<QuotesApi> { get<Retrofit>().create(QuotesApi::class.java) }
    single { TaskRemoteDataSource(get()) }

    // Repositories
    single<AuthRepository> { AuthRepositoryImpl(get()) }
    single<TaskRepository> { TaskRepositoryImpl(get(), get(), get(), get(named(IO_DISPATCHER))) }
    single<QuoteRepository> { QuoteRepositoryImpl(get(), get(), get(named(IO_DISPATCHER))) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
    single<PushRepository> { PushRepositoryImpl(get(), get(), get()) }

    // Device services
    single { FocusNotifier(androidContext()) }
    single<SessionReminder> { AlarmSessionReminder(androidContext(), get()) }
    single<AnalyticsTracker> { FirebaseAnalyticsTracker(get()) }
    single<Clock> { SystemClockAdapter() }
}
