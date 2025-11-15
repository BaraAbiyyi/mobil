package com.car.rental.app.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Car(
    val id: String = "",
    val name: String = "",
    val type: String = "",
    val price: Int = 0,
    val description: String = "",
    val imageUrl: String = ""
) : Parcelable

