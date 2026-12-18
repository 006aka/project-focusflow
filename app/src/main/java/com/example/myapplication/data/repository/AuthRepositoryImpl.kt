package com.example.myapplication.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.example.myapplication.data.common.appCall
import com.example.myapplication.domain.model.User
import com.example.myapplication.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(private val auth: FirebaseAuth) : AuthRepository {

    override val currentUser: User? get() = auth.currentUser?.toDomain()

    /** Firebase keeps the session on disk, so after a restart the first value is the saved user. */
    override fun observeUser(): Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.toDomain()) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String) {
        appCall { auth.signInWithEmailAndPassword(email, password).await() }
    }

    override suspend fun signUp(email: String, password: String) {
        appCall { auth.createUserWithEmailAndPassword(email, password).await() }
    }

    override fun signOut() = auth.signOut()

    private fun FirebaseUser.toDomain() = User(id = uid, email = email.orEmpty())
}
