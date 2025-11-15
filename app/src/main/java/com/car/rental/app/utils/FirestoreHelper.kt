package com.car.rental.app.utils

import com.google.firebase.firestore.FirebaseFirestore

object FirestoreHelper {
    private val db = FirebaseFirestore.getInstance()

    // Simpan data
    fun saveData(collection: String, data: Any, onResult: (Boolean, String?) -> Unit) {
        db.collection(collection)
            .add(data)
            .addOnSuccessListener { doc ->
                onResult(true, doc.id)
            }
            .addOnFailureListener { e ->
                onResult(false, e.message)
            }
    }

    // Update data
    fun updateData(collection: String, docId: String, data: Any, onResult: (Boolean, String?) -> Unit) {
        db.collection(collection).document(docId)
            .set(data)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // Hapus data
    fun deleteData(collection: String, docId: String, onResult: (Boolean, String?) -> Unit) {
        db.collection(collection).document(docId)
            .delete()
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.message) }
    }

    // Ambil semua data
    fun getData(collection: String, onResult: (List<Map<String, Any>>) -> Unit) {
        db.collection(collection)
            .get()
            .addOnSuccessListener { result ->
                val list = result.documents.mapNotNull { it.data }
                onResult(list)
            }
            .addOnFailureListener { onResult(emptyList()) }
    }

    // Ambil data berdasarkan ID
    fun getDataById(collection: String, docId: String, onResult: (Map<String, Any>?) -> Unit) {
        db.collection(collection).document(docId)
            .get()
            .addOnSuccessListener { document ->
                onResult(document.data)
            }
            .addOnFailureListener { onResult(null) }
    }
}
