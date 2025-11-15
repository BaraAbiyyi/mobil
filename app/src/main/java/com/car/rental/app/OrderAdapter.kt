package com.car.rental.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.car.rental.app.databinding.ItemOrderBinding
import com.car.rental.app.model.Car
import com.car.rental.app.model.Order
import com.car.rental.app.model.OrderStatus
import com.google.firebase.firestore.FirebaseFirestore

class OrderAdapter(
    private val orderList: MutableList<Order>,
    private val isAdmin: Boolean,
    private val onStatusChange: (Order, String) -> Unit,
    private val onItemClick: (Order) -> Unit = {}
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    private val firestore = FirebaseFirestore.getInstance()

    class OrderViewHolder(val binding: ItemOrderBinding) : RecyclerView.ViewHolder(binding.root)

    companion object {
        private val userNameCache = mutableMapOf<String, String>()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orderList[position]
        val context = holder.itemView.context

        // Tampilkan data order
        val normalizedStatus = OrderStatus.normalize(order.status)

        holder.binding.apply {
            tvRentDate.text = "📅 Sewa: ${order.rentDate}"
            tvReturnDate.text = "📅 Kembali: ${order.returnDate}"
            tvTotalPrice.text = "Rp ${order.totalPrice}"

            if (isAdmin) {
                userInfoContainer.visibility = View.VISIBLE
                tvUserId.text = "ID: ${order.userId}"

                val cachedName = userNameCache[order.userId]
                when {
                    order.userName.isNotBlank() -> {
                        tvUserName.text = "Pemesan: ${order.userName}"
                        userNameCache[order.userId] = order.userName
                    }
                    cachedName != null -> {
                        tvUserName.text = "Pemesan: $cachedName"
                    }
                    else -> {
                        tvUserName.text = "Pemesan: memuat..."
                        firestore.collection("users").document(order.userId)
                            .get()
                            .addOnSuccessListener { doc ->
                                val name = doc.getString("name") ?: doc.getString("email")?.substringBefore("@") ?: "-"
                                userNameCache[order.userId] = name
                                tvUserName.text = "Pemesan: $name"
                            }
                            .addOnFailureListener {
                                tvUserName.text = "Pemesan: -"
                            }
                    }
                }
            } else {
                userInfoContainer.visibility = View.GONE
            }

            // Warna status
            val statusColor = when (normalizedStatus) {
                OrderStatus.WAITING_PAYMENT -> android.graphics.Color.parseColor("#F59E0B")
                OrderStatus.PAID -> android.graphics.Color.parseColor("#10B981")
                OrderStatus.APPROVED -> android.graphics.Color.parseColor("#3B82F6")
                OrderStatus.COMPLETED -> android.graphics.Color.parseColor("#6B7280")
                else -> android.graphics.Color.parseColor("#6B7280")
            }
            statusBadge.setCardBackgroundColor(statusColor)
            tvStatus.text = normalizedStatus.replaceFirstChar { it.uppercase() }
            tvStatus.setTextColor(android.graphics.Color.WHITE)
        }

        // 🔹 Ambil data mobil dari Firestore
        firestore.collection("cars").document(order.carId)
            .get()
            .addOnSuccessListener { document ->
                val car = document.toObject(Car::class.java)
                holder.binding.tvCarName.text = car?.name ?: "Mobil tidak ditemukan"
            }
            .addOnFailureListener {
                Toast.makeText(context, "Gagal memuat data mobil", Toast.LENGTH_SHORT).show()
            }

        // 🔹 Jika admin, tampilkan dropdown untuk ubah status
        if (isAdmin) {
            holder.binding.spinnerStatus.visibility = View.VISIBLE
            val statuses = arrayOf(
                OrderStatus.WAITING_PAYMENT,
                OrderStatus.PAID,
                OrderStatus.APPROVED
            )
            val adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, statuses)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            holder.binding.spinnerStatus.adapter = adapter

            // Set status awal
            val currentStatusIndex = statuses.indexOf(normalizedStatus)
            if (currentStatusIndex >= 0) {
                holder.binding.spinnerStatus.setSelection(currentStatusIndex)
            }

            holder.binding.spinnerStatus.onItemSelectedListener =
                object : android.widget.AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(
                        parent: android.widget.AdapterView<*>?,
                        view: View?,
                        position: Int,
                        id: Long
                    ) {
                        val newStatus = statuses[position]
                        if (newStatus != normalizedStatus) {
                            onStatusChange(order, newStatus)
                        }
                    }

                    override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                }
        } else {
            holder.binding.spinnerStatus.visibility = View.GONE
        }

        // 🔹 Setup click listener untuk card
        holder.itemView.setOnClickListener {
            onItemClick(order)
        }
    }

    override fun getItemCount() = orderList.size
}
