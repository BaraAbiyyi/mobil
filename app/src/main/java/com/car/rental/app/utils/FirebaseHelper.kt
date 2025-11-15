package com.car.rental.app.utils

import com.google.firebase.firestore.FirebaseFirestore

import java.util.UUID

object FirebaseHelper {
    private val firestore: FirebaseFirestore = FirebaseProvider.firestore

    // Simpan data baru
    fun saveData(collection: String, data: Any, callback: (Boolean, String?) -> Unit) {
        val docRef = firestore.collection(collection).document()
        docRef.set(data)
            .addOnSuccessListener {
                callback(true, docRef.id)
            }
            .addOnFailureListener { e ->
                callback(false, e.message)
            }
    }

    // Update data
    fun updateData(collection: String, docId: String, data: Any, callback: (Boolean, String?) -> Unit) {
        firestore.collection(collection).document(docId)
            .set(data)
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    // Hapus data
    fun deleteData(collection: String, docId: String, callback: (Boolean, String?) -> Unit) {
        firestore.collection(collection).document(docId)
            .delete()
            .addOnSuccessListener { callback(true, null) }
            .addOnFailureListener { e -> callback(false, e.message) }
    }

    // Ambil data (contoh untuk menampilkan mobil)
    fun getAllData(collection: String, callback: (Boolean, List<Map<String, Any>>?) -> Unit) {
        firestore.collection(collection)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.map { it.data ?: emptyMap() }
                callback(true, list)
            }
            .addOnFailureListener { e ->
                callback(false, null)
            }
    }
}
