package com.car.rental.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.car.rental.app.databinding.ActivityLoginBinding
import com.car.rental.app.model.User
import com.car.rental.app.utils.AdminHelper
import com.car.rental.app.utils.FirestoreHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Hide action bar
        supportActionBar?.hide()

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        AdminHelper.ensureAdminExists()

        if (auth.currentUser != null) {
            binding.progressBar.visibility = android.view.View.VISIBLE
            checkUserRoleAndNavigate(auth.currentUser!!.uid)
        }

        binding.btnLogin.setOnClickListener {
            loginUser()
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, getString(R.string.please_fill_all_fields), Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnLogin.isEnabled = false

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val userId = task.result?.user?.uid
                    if (userId != null) {
                        checkUserRoleAndNavigate(userId)
                    } else {
                        binding.progressBar.visibility = android.view.View.GONE
                        binding.btnLogin.isEnabled = true
                        Toast.makeText(this, "Error: User ID tidak ditemukan", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnLogin.isEnabled = true
                    val errorMessage = task.exception?.message ?: "Login gagal"
                    Toast.makeText(this, "Error: $errorMessage", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun checkUserRoleAndNavigate(userId: String) {
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnLogin.isEnabled = true

                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    if (user != null) {
                        val intent = if (user.role == "admin") {
                            Intent(this, AdminDashboardActivity::class.java)
                        } else {
                            Intent(this, UserDashboardActivity::class.java)
                        }
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this, "Data pengguna tidak valid", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val defaultUser = User(
                        id = userId,
                        name = auth.currentUser?.email?.substringBefore("@") ?: "User",
                        email = auth.currentUser?.email ?: "",
                        role = "user"
                    )
                    firestore.collection("users").document(userId)
                        .set(defaultUser)
                        .addOnSuccessListener {
                            val intent = Intent(this, UserDashboardActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Gagal membuat data user: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnLogin.isEnabled = true
                Toast.makeText(this, "Error koneksi: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
