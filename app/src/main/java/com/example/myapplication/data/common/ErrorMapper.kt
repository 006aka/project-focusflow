package com.example.myapplication.data.common

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.example.myapplication.domain.model.AppException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** The weak-password check goes first: its class extends the invalid-credentials one. */
fun Throwable.toAppException(): AppException = when (this) {
    is AppException -> this
    is FirebaseAuthWeakPasswordException -> AppException.WeakPassword(this)
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException,
    -> AppException.WrongCredentials(this)
    is FirebaseAuthUserCollisionException -> AppException.EmailAlreadyUsed(this)
    is FirebaseNetworkException, is IOException -> AppException.NoConnection(this)
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        FirebaseFirestoreException.Code.UNAUTHENTICATED,
        -> AppException.AccessDenied(this)
        FirebaseFirestoreException.Code.UNAVAILABLE -> AppException.NoConnection(this)
        else -> AppException.Unknown(this)
    }
    else -> AppException.Unknown(this)
}

/** Runs a data-source call and rethrows any failure as an [AppException]. */
suspend fun <T> appCall(block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    throw e.toAppException()
}
