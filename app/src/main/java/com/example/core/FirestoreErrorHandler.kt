package com.example.core

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.javaClass.simpleName)
        put("operationType", operationType.value)
        put("path", path)
        put("signedIn", currentUser != null)
        if (BuildConfig.DEBUG) {
            val providers = currentUser?.providerData?.map { provider ->
                JSONObject().apply {
                    put("providerId", provider.providerId)
                }
            } ?: emptyList()
            put("authInfo", JSONObject().apply {
                put("userId", currentUser?.uid)
                put("emailVerified", currentUser?.isEmailVerified)
                put("providerInfo", JSONArray(providers))
            })
        }
    }

    val jsonString = errorInfoJson.toString()
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    } else {
        Log.e("FirestoreError", "Firestore ${operationType.value} failed at ${path ?: "unknown"}")
    }
    return jsonString
}

fun friendlyFirestoreMessage(exception: Throwable, fallback: String): String {
    val causes = generateSequence(exception) { it.cause }
    val fsEx = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    return when (fsEx?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied. Please verify you are signed in and data values are valid."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "You appear to be offline. Changes will sync when reconnected."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Daily Firestore quota exceeded. Please try again tomorrow."
        else -> fsEx?.localizedMessage ?: exception.localizedMessage ?: fallback
    }
}
