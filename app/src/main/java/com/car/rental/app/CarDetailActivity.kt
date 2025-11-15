package com.car.rental.app

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.car.rental.app.databinding.ActivityCarDetailBinding
import com.car.rental.app.model.Car
import com.car.rental.app.model.Order
import com.car.rental.app.model.OrderStatus
import com.car.rental.app.utils.FirebaseHelper
import com.car.rental.app.utils.ImageUtils
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CarDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCarDetailBinding
    private lateinit var car: Car
    private lateinit var auth: FirebaseAuth
    private val calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCarDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Hide action bar
        supportActionBar?.hide()

        auth = FirebaseAuth.getInstance()

        car = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("car", Car::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Car>("car")
        } ?: return

        displayCarDetails()

        binding.btnRentDate.setOnClickListener {
            showDatePickerDialog(true)
        }

        binding.btnReturnDate.setOnClickListener {
            showDatePickerDialog(false)
        }

        binding.btnRentNow.setOnClickListener {
            rentCar()
        }
    }

    private fun displayCarDetails() {
        binding.tvCarName.text = car.name
        binding.tvCarType.text = car.type
        binding.tvPrice.text = "Rp ${car.price}/day"
        binding.tvDescription.text = car.description

        if (car.imageUrl.isNotEmpty()) {
            // Check if it's URL or base64
            if (car.imageUrl.startsWith("http://") || car.imageUrl.startsWith("https://")) {
                // Load from URL
                Glide.with(this)
                    .load(car.imageUrl)
                    .into(binding.ivCarImage)
            } else {
                // Load from base64
                val bitmap = ImageUtils.decodeBase64ToBitmap(car.imageUrl)
                if (bitmap != null) {
                    Glide.with(this)
                        .load(bitmap)
                        .into(binding.ivCarImage)
                }
            }
        }
    }

    private fun showDatePickerDialog(isRentDate: Boolean) {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val dateString = dateFormat.format(calendar.time)
                if (isRentDate) {
                    binding.btnRentDate.text = dateString
                } else {
                    binding.btnReturnDate.text = dateString
                }
                calculateTotalPrice()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    private fun calculateTotalPrice() {
        val rentDate = binding.btnRentDate.text.toString()
        val returnDate = binding.btnReturnDate.text.toString()

        if (rentDate != getString(R.string.rent_date) && returnDate != getString(R.string.return_date)) {
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val rent = sdf.parse(rentDate)
                val return_ = sdf.parse(returnDate)

                if (rent != null && return_ != null && return_.after(rent)) {
                    val days = ((return_.time - rent.time) / (1000 * 60 * 60 * 24)).toInt() + 1
                    val totalPrice = days * car.price
                    binding.tvTotalPrice.text = "Total: Rp $totalPrice"
                } else {
                    binding.tvTotalPrice.text = "Invalid date range"
                }
            } catch (e: Exception) {
                binding.tvTotalPrice.text = "Error calculating price"
            }
        }
    }

    private fun rentCar() {
        val rentDate = binding.btnRentDate.text.toString()
        val returnDate = binding.btnReturnDate.text.toString()

        if (rentDate == getString(R.string.rent_date) || returnDate == getString(R.string.return_date)) {
            Toast.makeText(this, "Please select both dates", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = auth.currentUser?.uid ?: return

        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val rent = sdf.parse(rentDate)
            val return_ = sdf.parse(returnDate)

            if (rent != null && return_ != null && return_.after(rent)) {
                val days = ((return_.time - rent.time) / (1000 * 60 * 60 * 24)).toInt() + 1
                val totalPrice = days * car.price

                val user = auth.currentUser
                val order = Order(
                    id = "",
                    userId = userId,
                    userName = user?.displayName ?: user?.email?.substringBefore("@") ?: "User",
                    carId = car.id,
                    rentDate = rentDate,
                    returnDate = returnDate,
                    totalPrice = totalPrice,
                    status = OrderStatus.WAITING_PAYMENT
                )

                binding.progressBar.visibility = android.view.View.VISIBLE
                binding.btnRentNow.isEnabled = false

                FirebaseHelper.saveData("orders", order) { success, orderId ->
                    binding.progressBar.visibility = android.view.View.GONE
                    binding.btnRentNow.isEnabled = true
                    if (success && orderId != null) {
                        Toast.makeText(this, getString(R.string.order_placed), Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this, "Error: Failed to place order", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Return date must be after rent date", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}

