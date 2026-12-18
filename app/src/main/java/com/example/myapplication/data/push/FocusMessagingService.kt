package com.example.myapplication.data.push

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.example.myapplication.data.notification.FocusNotifier
import com.example.myapplication.di.APP_SCOPE
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.PushRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.core.qualifier.named

/** Started by Firebase when the push token changes or a message arrives in the foreground. */
class FocusMessagingService : FirebaseMessagingService() {
    private val authRepository: AuthRepository by inject()
    private val pushRepository: PushRepository by inject()
    private val notifier: FocusNotifier by inject()
    private val appScope: CoroutineScope by inject(named(APP_SCOPE))

    override fun onNewToken(token: String) {
        // The service may be destroyed right after this call, so the work runs in the app scope.
        appScope.launch {
            try {
                pushRepository.saveToken(token)
            } catch (e: AppException) {
                Log.w("FocusFlowFCM", "Token will be registered at the next app start", e)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (authRepository.currentUser == null) return
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        notifier.show(FocusNotifier.ID_PUSH, title, body)
    }
}
