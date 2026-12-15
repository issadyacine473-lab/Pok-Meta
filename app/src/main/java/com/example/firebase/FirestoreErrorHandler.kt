package com.example.firebase

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
) {
    val code = (error as? FirebaseFirestoreException)?.code?.name ?: error.javaClass.simpleName
    // Log the collection only. Paths, exception messages and profile data can identify a user.
    val collection = path?.substringBefore('/') ?: "unknown"
    Log.e("FirestoreError", "$operationType $collection ($code)")
}
