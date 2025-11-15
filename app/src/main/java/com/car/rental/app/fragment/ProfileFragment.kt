package com.car.rental.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.car.rental.app.LoginActivity
import com.car.rental.app.databinding.FragmentProfileBinding
import com.car.rental.app.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        auth = FirebaseAuth.getInstance()

        loadUserProfile()

        binding.btnLogout.setOnClickListener {
            logout()
        }
    }

    private fun loadUserProfile() {
        val userId = auth.currentUser?.uid ?: return
        val userEmail = auth.currentUser?.email ?: ""

        // Set email from Firebase Auth
        binding.tvEmail.text = userEmail

        // Load user data from Firestore
        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val user = document.toObject(User::class.java)
                    if (user != null) {
                        binding.tvName.text = user.name
                        binding.tvEmail.text = user.email
                        binding.tvRole.text = user.role.replaceFirstChar { it.uppercase() }
                    } else {
                        // Fallback to email if user data not found
                        binding.tvName.text = userEmail.substringBefore("@")
                        binding.tvRole.text = "User"
                    }
                } else {
                    // User document doesn't exist, use email as name
                    binding.tvName.text = userEmail.substringBefore("@")
                    binding.tvRole.text = "User"
                }
            }
            .addOnFailureListener {
                // Fallback to email if Firestore fails
                binding.tvName.text = userEmail.substringBefore("@")
                binding.tvRole.text = "User"
            }
    }

    private fun logout() {
        auth.signOut()
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
