package com.car.rental.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.car.rental.app.AddCarActivity
import com.car.rental.app.CarAdapter
import com.car.rental.app.databinding.FragmentAdminHomeBinding
import com.car.rental.app.model.Car
import com.google.firebase.firestore.FirebaseFirestore

class AdminHomeFragment : Fragment() {

    private var _binding: FragmentAdminHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var carAdapter: CarAdapter
    private val carList = mutableListOf<Car>()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup RecyclerView
        carAdapter = CarAdapter(carList, true) { car ->
            val intent = Intent(requireContext(), AddCarActivity::class.java)
            intent.putExtra("carId", car.id)
            startActivity(intent)
        }

        binding.recyclerViewCars.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewCars.adapter = carAdapter

        // Tombol tambah mobil
        binding.fabAddCar.setOnClickListener {
            startActivity(Intent(requireContext(), AddCarActivity::class.java))
        }

        // Muat data mobil
        loadCars()
    }

    private fun loadCars() {
        firestore.collection("cars")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    // Error listener
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    carList.clear()
                    for (doc in snapshot.documents) {
                        val car = doc.toObject(Car::class.java)
                        if (car != null) {
                            // Pastikan ID diset agar bisa diedit
                            carList.add(car.copy(id = doc.id))
                        }
                    }
                    carAdapter.notifyDataSetChanged()
                }
            }
    }

    override fun onResume() {
        super.onResume()
        // Refresh setiap kali fragment muncul kembali
        loadCars()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
