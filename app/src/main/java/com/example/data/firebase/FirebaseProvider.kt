package com.example.data.firebase

import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage

/**
 * Central access point for the configured Firebase project (`kisaan-book`)
 * using `app/google-services.json` and the default Cloud Firestore database.
 */
object FirebaseProvider {
    val isAvailable: Boolean
        get() = runCatching { FirebaseApp.getInstance() }.isSuccess

    val auth: FirebaseAuth
        get() = Firebase.auth

    val firestore: FirebaseFirestore
        get() = Firebase.firestore

    val storage: FirebaseStorage
        get() = Firebase.storage
}
