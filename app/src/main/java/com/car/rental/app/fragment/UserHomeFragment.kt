package com.car.rental.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.car.rental.app.CarAdapter
import com.car.rental.app.CarDetailActivity
import com.car.rental.app.databinding.FragmentUserHomeBinding
import com.car.rental.app.model.Car
import com.car.rental.app.utils.FirebaseProvider

class UserHomeFragment : Fragment() {
    private var _binding: FragmentUserHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var carAdapter: CarAdapter
    private val carList = mutableListOf<Car>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUserHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        carAdapter = CarAdapter(carList, false) { car ->
            val intent = Intent(requireContext(), CarDetailActivity::class.java)
            intent.putExtra("car", car)
            startActivity(intent)
        }

        binding.recyclerViewCars.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewCars.adapter = carAdapter

        loadCars()
    }

    private fun loadCars() {
        val firestore = FirebaseProvider.firestore
        firestore.collection("cars")
            .get()
            .addOnSuccessListener { result ->
                carList.clear()
                for (document in result) {
                    val car = document.toObject(Car::class.java).copy(id = document.id)
                    carList.add(car)
                }
                carAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                e.printStackTrace()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
