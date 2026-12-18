package com.example.myapplication.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.example.myapplication.BuildConfig
import com.example.myapplication.data.common.appCall
import com.example.myapplication.domain.repository.PushRepository
import kotlinx.coroutines.tasks.await

class PushRepositoryImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging,
) : PushRepository {

    override suspend fun registerToken() = appCall { saveToken(messaging.token.await()) }

    override suspend fun saveToken(token: String) {
        val document = userDocument() ?: return
        appCall { document.set(mapOf(TOKEN_FIELD to token), SetOptions.merge()).await() }
        if (BuildConfig.DEBUG) Log.d("FocusFlowFCM", "FCM token: $token")
    }

    override suspend fun clearToken() {
        val document = userDocument() ?: return
        appCall { document.update(TOKEN_FIELD, FieldValue.delete()).await() }
    }

    private fun userDocument(): DocumentReference? =
        auth.currentUser?.let { firestore.collection("users").document(it.uid) }

    private companion object {
        const val TOKEN_FIELD = "fcmToken"
    }
}
