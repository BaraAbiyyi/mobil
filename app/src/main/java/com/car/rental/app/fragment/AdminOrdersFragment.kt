package com.car.rental.app.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.car.rental.app.OrderAdapter
import com.car.rental.app.OrderDetailActivity
import com.car.rental.app.R
import com.car.rental.app.databinding.FragmentAdminOrdersBinding
import com.car.rental.app.model.Order
import com.car.rental.app.model.OrderStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AdminOrdersFragment : Fragment() {
    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!
    private lateinit var orderAdapter: OrderAdapter
    private val orderList = mutableListOf<Order>()
    private val firestore = FirebaseFirestore.getInstance()
    private var orderListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        orderAdapter = OrderAdapter(orderList, true, { order, newStatus ->
            updateOrderStatus(order.id, newStatus)
        }) { order ->
            // Navigate to order detail
            val intent = Intent(requireContext(), OrderDetailActivity::class.java)
            intent.putExtra(OrderDetailActivity.EXTRA_ORDER, order)
            intent.putExtra(OrderDetailActivity.EXTRA_IS_ADMIN, true)
            startActivity(intent)
        }

        binding.recyclerViewOrders.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerViewOrders.adapter = orderAdapter

        loadOrders()
    }

    private fun loadOrders() {
        // 🔹 Gunakan snapshot listener untuk update realtime Firestore
        orderListener = firestore.collection("orders")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Toast.makeText(requireContext(), "Gagal memuat data: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    orderList.clear()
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
                    orderAdapter.notifyDataSetChanged()
                }
            }
    }

    private fun updateOrderStatus(orderId: String, newStatus: String) {
        firestore.collection("orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), getString(R.string.order_updated), Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        orderListener?.remove() // Hentikan listener Firestore
        _binding = null
    }
}
