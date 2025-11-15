package com.car.rental.app

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.car.rental.app.databinding.ActivityOrderDetailBinding
import com.car.rental.app.model.Car
import com.car.rental.app.model.Order
import com.car.rental.app.model.OrderStatus
import com.car.rental.app.utils.FirebaseHelper
import com.car.rental.app.utils.ImageUtils
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class OrderDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderDetailBinding
    private lateinit var order: Order
    private lateinit var car: Car
    private val firestore = FirebaseFirestore.getInstance()
    private var isAdmin: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Hide action bar
        supportActionBar?.hide()

        // Get extras
        isAdmin = intent.getBooleanExtra(EXTRA_IS_ADMIN, false)

        order = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_ORDER, Order::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Order>(EXTRA_ORDER)
        } ?: run {
            Toast.makeText(this, "Order tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadCarData()
        displayOrderDetails()

        binding.btnPay.setOnClickListener {
            if (isAdmin) {
                approveOrder()
            } else {
                processPayment()
            }
        }

        binding.btnDelete.setOnClickListener {
            deleteOrder()
        }
    }

    companion object {
        const val EXTRA_ORDER = "extra_order"
        const val EXTRA_IS_ADMIN = "extra_is_admin"
    }

    private fun loadCarData() {
        firestore.collection("cars").document(order.carId)
            .get()
            .addOnSuccessListener { document ->
                val carData = document.toObject(Car::class.java)
                if (carData != null) {
                    car = carData
                    displayCarInfo()
                } else {
                    Toast.makeText(this, "Data mobil tidak ditemukan", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memuat data mobil", Toast.LENGTH_SHORT).show()
            }
    }

    private fun displayCarInfo() {
        binding.tvCarName.text = car.name
        binding.tvCarType.text = car.type

        // Load car image
        if (car.imageUrl.isNotEmpty()) {
            if (car.imageUrl.startsWith("http://") || car.imageUrl.startsWith("https://")) {
                Glide.with(this)
                    .load(car.imageUrl)
                    .into(binding.ivCarImage)
            } else {
                val bitmap = ImageUtils.decodeBase64ToBitmap(car.imageUrl)
                if (bitmap != null) {
                    Glide.with(this)
                        .load(bitmap)
                        .into(binding.ivCarImage)
                }
            }
        }
    }

    private fun displayOrderDetails() {
        val normalizedStatus = OrderStatus.normalize(order.status)
        order = order.copy(status = normalizedStatus)

        binding.tvRentDate.text = "📅 Tanggal Sewa: ${order.rentDate}"
        binding.tvReturnDate.text = "📅 Tanggal Kembali: ${order.returnDate}"
        binding.tvTotalPrice.text = "Rp ${order.totalPrice}"

        if (isAdmin) {
            binding.adminUserInfo.visibility = View.VISIBLE
            val currentName = order.userName.ifBlank { null }
            binding.tvUserName.text = "Pemesan: ${currentName ?: "memuat..."}"
            binding.tvUserId.text = "ID Pemesan: ${order.userId}"

            if (currentName == null) {
                firestore.collection("users").document(order.userId)
                    .get()
                    .addOnSuccessListener { doc ->
                        val fetchedName = doc.getString("name")
                            ?: doc.getString("email")?.substringBefore("@")
                            ?: "-"
                        order = order.copy(userName = fetchedName)
                        binding.tvUserName.text = "Pemesan: $fetchedName"
                    }
                    .addOnFailureListener {
                        binding.tvUserName.text = "Pemesan: -"
                    }
            }
        } else {
            binding.adminUserInfo.visibility = View.GONE
        }

        // Status badge
        val statusColor = when (normalizedStatus) {
            OrderStatus.WAITING_PAYMENT -> android.graphics.Color.parseColor("#F59E0B")
            OrderStatus.PAID -> android.graphics.Color.parseColor("#10B981")
            OrderStatus.APPROVED -> android.graphics.Color.parseColor("#3B82F6")
            else -> android.graphics.Color.parseColor("#6B7280")
        }
        binding.statusBadge.setCardBackgroundColor(statusColor)
        binding.tvStatus.text = normalizedStatus.replaceFirstChar { it.uppercase() }
        binding.tvStatus.setTextColor(android.graphics.Color.WHITE)

        updateActionButtons(normalizedStatus)
    }

    private fun updateActionButtons(status: String) {
        binding.tvProcessingMessage.visibility = View.GONE
        binding.actionButtons.visibility = View.VISIBLE
        binding.btnPay.visibility = View.VISIBLE
        binding.btnPay.isEnabled = true
        binding.btnPay.alpha = 1f
        binding.btnDelete.visibility = View.VISIBLE

        if (isAdmin) {
            binding.btnDelete.visibility = View.VISIBLE
            binding.btnDelete.text = getString(R.string.delete_order_admin)

            when (status) {
                OrderStatus.WAITING_PAYMENT -> {
                    binding.btnPay.visibility = View.VISIBLE
                    binding.btnPay.text = getString(R.string.waiting_payment_action)
                    binding.btnPay.isEnabled = false
                    binding.btnPay.alpha = 0.6f
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_waiting_payment_admin)
                }
                OrderStatus.PAID -> {
                    binding.btnPay.visibility = View.VISIBLE
                    binding.btnPay.text = getString(R.string.approve_order)
                    binding.btnPay.isEnabled = true
                    binding.btnPay.alpha = 1f
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_processing_message)
                }
                OrderStatus.APPROVED -> {
                    binding.btnPay.visibility = View.GONE
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_approved_message)
                }
                OrderStatus.COMPLETED -> {
                    binding.btnPay.visibility = View.GONE
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_completed_message)
                }
            }
        } else {
            binding.btnPay.text = getString(R.string.pay_now)
            binding.btnDelete.text = getString(R.string.cancel_order)

            when (status) {
                OrderStatus.WAITING_PAYMENT -> {
                    binding.btnPay.visibility = View.VISIBLE
                    binding.btnDelete.visibility = View.VISIBLE
                    binding.actionButtons.visibility = View.VISIBLE
                    binding.tvProcessingMessage.visibility = View.GONE
                }
                OrderStatus.PAID -> {
                    binding.btnPay.visibility = View.GONE
                    binding.btnDelete.visibility = View.GONE
                    binding.actionButtons.visibility = View.GONE
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_processing_message)
                }
                OrderStatus.APPROVED -> {
                    binding.btnPay.visibility = View.GONE
                    binding.btnDelete.visibility = View.GONE
                    binding.actionButtons.visibility = View.GONE
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_approved_message)
                }
                OrderStatus.COMPLETED -> {
                    binding.btnPay.visibility = View.GONE
                    binding.btnDelete.visibility = View.GONE
                    binding.actionButtons.visibility = View.GONE
                    binding.tvProcessingMessage.visibility = View.VISIBLE
                    binding.tvProcessingMessage.text = getString(R.string.order_completed_message)
                }
            }
        }
    }

    private fun processPayment() {
        AlertDialog.Builder(this)
            .setTitle("Konfirmasi Pembayaran")
            .setMessage("Apakah Anda yakin ingin melakukan pembayaran sebesar Rp ${order.totalPrice}?")
            .setPositiveButton("Bayar") { _, _ ->
                // Demo payment - update status menjadi berhasil dibayar
                binding.progressBar.visibility = android.view.View.VISIBLE
                binding.btnPay.isEnabled = false

                firestore.collection("orders").document(order.id)
                    .update("status", OrderStatus.PAID)
                    .addOnSuccessListener {
                        binding.progressBar.visibility = android.view.View.GONE
                        binding.btnPay.isEnabled = true
                        Toast.makeText(this, getString(R.string.order_payment_success), Toast.LENGTH_SHORT).show()
                        
                        // Update UI
                        order = order.copy(status = OrderStatus.PAID)
                        displayOrderDetails()
                    }
                    .addOnFailureListener { e ->
                        binding.progressBar.visibility = android.view.View.GONE
                        binding.btnPay.isEnabled = true
                        Toast.makeText(this, "Gagal melakukan pembayaran: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun approveOrder() {
        val currentStatus = OrderStatus.normalize(order.status)
        if (currentStatus != OrderStatus.PAID) {
            Toast.makeText(this, getString(R.string.order_waiting_payment_admin), Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.approve_order))
            .setMessage("Setujui pesanan ini?")
            .setPositiveButton(getString(R.string.approve_order)) { _, _ ->
                binding.progressBar.visibility = View.VISIBLE
                binding.btnPay.isEnabled = false

                firestore.collection("orders").document(order.id)
                    .update("status", OrderStatus.APPROVED)
                    .addOnSuccessListener {
                        binding.progressBar.visibility = View.GONE
                        binding.btnPay.isEnabled = true
                        Toast.makeText(this, "Pesanan telah disetujui.", Toast.LENGTH_SHORT).show()
                        order = order.copy(status = OrderStatus.APPROVED)
                        displayOrderDetails()
                    }
                    .addOnFailureListener { e ->
                        binding.progressBar.visibility = View.GONE
                        binding.btnPay.isEnabled = true
                        Toast.makeText(this, "Gagal menyetujui: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteOrder() {
        val title = if (isAdmin) getString(R.string.delete_order_admin) else getString(R.string.cancel_order)
        val message = if (isAdmin) {
            "Apakah Anda yakin ingin menghapus order ini?"
        } else {
            "Apakah Anda yakin ingin membatalkan order ini?"
        }

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(title) { _, _ ->
                binding.progressBar.visibility = android.view.View.VISIBLE
                binding.btnDelete.isEnabled = false

                FirebaseHelper.deleteData("orders", order.id) { success, error ->
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnDelete.isEnabled = true
                    
                    if (success) {
                        Toast.makeText(this, "Order berhasil dihapus", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this, "Gagal menghapus: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}

