package com.car.rental.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.car.rental.app.OrderAdapter
import com.car.rental.app.OrderDetailActivity
import com.car.rental.app.databinding.FragmentHistoryBinding
import com.car.rental.app.model.Order
import com.car.rental.app.model.OrderStatus
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class UserHistoryFragment : Fragment() {
    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var orderAdapter: OrderAdapter
    private val orderList = mutableListOf<Order>()
    private val firestore = FirebaseFirestore.getInstance()
    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        auth = FirebaseAuth.getInstance()

        orderAdapter = OrderAdapter(orderList, false, { _, _ -> }) { order ->
            // Navigate to order detail
            val intent = Intent(requireContext(), OrderDetailActivity::class.java)
            intent.putExtra(OrderDetailActivity.EXTRA_ORDER, order)
            intent.putExtra(OrderDetailActivity.EXTRA_IS_ADMIN, false)
            startActivity(intent)
        }
        binding.recyclerViewHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewHistory.adapter = orderAdapter

        loadUserOrders()
    }

    private fun loadUserOrders() {
        val userId = auth.currentUser?.uid ?: return
        firestore.collection("orders")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                orderList.clear()
                if (snapshot != null) {
                    for (document in snapshot.documents) {
                        val order = document.toObject(Order::class.java)
                        if (order != null) {
                            val normalizedStatus = OrderStatus.normalize(order.status)
                            val finalStatus = if (OrderStatus.shouldMarkAsCompleted(normalizedStatus, order.returnDate)) {
                                firestore.collection("orders").document(document.id)
                                    .update("status", OrderStatus.COMPLETED)
                                OrderStatus.COMPLETED
                            } else {
                                normalizedStatus
                            }
                            val normalized = order.copy(
                                id = document.id,
                                status = finalStatus
                            )
                            orderList.add(normalized)
                        }
                    }
                }
                orderAdapter.notifyDataSetChanged()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
