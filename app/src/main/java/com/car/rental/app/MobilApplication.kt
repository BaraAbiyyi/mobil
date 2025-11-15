package com.car.rental.app

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings

class MobilApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            // 🔹 Inisialisasi Firebase
            FirebaseApp.initializeApp(this)

            // 🔹 Inisialisasi Firestore
            val firestore = FirebaseFirestore.getInstance()

            // 🔹 Aktifkan mode offline (optional)
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true)
                .build()
            firestore.firestoreSettings = settings

            Log.d("MobilApplication", "Firebase Firestore initialized successfully")

        } catch (e: Exception) {
            Log.e("MobilApplication", "Error initializing Firebase Firestore: ${e.message}", e)
        }
    }

    companion object {
        const val FIRESTORE_COLLECTION_USERS = "users"
        const val FIRESTORE_COLLECTION_CARS = "cars"
        const val FIRESTORE_COLLECTION_ORDERS = "orders"
    }
}
