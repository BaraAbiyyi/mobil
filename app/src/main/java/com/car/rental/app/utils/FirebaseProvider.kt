package com.car.rental.app.utils

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseProvider {

    // Instance Firestore global
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance()
    }

    // Fungsi init opsional kalau kamu mau panggil di Application
    fun init(app: Application) {
        FirebaseApp.initializeApp(app)
    }
}
