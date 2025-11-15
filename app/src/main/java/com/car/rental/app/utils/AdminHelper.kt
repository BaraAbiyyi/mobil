package com.car.rental.app.utils

import android.util.Log
import com.car.rental.app.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object AdminHelper {
    private const val ADMIN_EMAIL = "admin@mobilrental.com"
    private const val ADMIN_PASSWORD = "admin123"
    private const val ADMIN_NAME = "Admin"

    fun ensureAdminExists() {
        try {
            val firestore = FirebaseFirestore.getInstance()
            val auth = FirebaseAuth.getInstance()

            firestore.collection("users")
                .whereEqualTo("email", ADMIN_EMAIL)
                .get()
                .addOnSuccessListener { result ->
                    if (result.isEmpty) {
                        createAdminAccount(auth, firestore)
                    } else {
                        Log.d("AdminHelper", "Admin already exists")
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("AdminHelper", "Error checking admin: ${e.message}")
                    // kalau gagal cek, tetap coba buat admin
                    createAdminAccount(auth, firestore)
                }
        } catch (e: Exception) {
            Log.e("AdminHelper", "Error ensuring admin exists: ${e.message}", e)
        }
    }

    private fun createAdminAccount(auth: FirebaseAuth, firestore: FirebaseFirestore) {
        auth.createUserWithEmailAndPassword(ADMIN_EMAIL, ADMIN_PASSWORD)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = task.result?.user?.uid
                    if (userId != null) {
                        val adminUser = User(
                            id = userId,
                            name = ADMIN_NAME,
                            email = ADMIN_EMAIL,
                            role = "admin"
                        )
                        firestore.collection("users").document(userId)
                            .set(adminUser)
                            .addOnSuccessListener {
                                Log.d("AdminHelper", "Admin account created successfully")
                            }
                    }
                } else {
                    // kalau gagal buat, mungkin admin sudah ada di auth
                    auth.signInWithEmailAndPassword(ADMIN_EMAIL, ADMIN_PASSWORD)
                        .addOnSuccessListener { signInResult ->
                            val userId = signInResult.user?.uid
                            if (userId != null) {
                                val adminUser = User(
                                    id = userId,
                                    name = ADMIN_NAME,
                                    email = ADMIN_EMAIL,
                                    role = "admin"
                                )
                                firestore.collection("users").document(userId)
                                    .set(adminUser)
                                    .addOnSuccessListener {
                                        auth.signOut()
                                        Log.d("AdminHelper", "Admin account updated successfully")
                                    }
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e("AdminHelper", "Failed to sign in admin: ${e.message}")
                        }
                }
            }
    }
}
