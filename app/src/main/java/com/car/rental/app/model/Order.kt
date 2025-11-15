package com.car.rental.app.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Order(
    val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val carId: String = "",
    val rentDate: String = "",
    val returnDate: String = "",
    val totalPrice: Int = 0,
    val status: String = "pending" // "pending", "approved", "completed"
) : Parcelable

