package com.car.rental.app.model

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object OrderStatus {
    const val WAITING_PAYMENT = "menunggu pembayaran"
    const val PAID = "berhasil dibayar"
    const val APPROVED = "disetujui"
    const val COMPLETED = "pesanan selesai"

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun normalize(status: String?): String {
        return when (status?.lowercase()) {
            WAITING_PAYMENT -> WAITING_PAYMENT
            PAID -> PAID
            APPROVED -> APPROVED
            COMPLETED -> COMPLETED
            "pending" -> WAITING_PAYMENT
            "approved" -> APPROVED
            "completed" -> COMPLETED
            else -> status ?: WAITING_PAYMENT
        }
    }

    fun shouldMarkAsCompleted(status: String, returnDate: String): Boolean {
        if (status != APPROVED) return false
        return try {
            val endDate = dateFormat.parse(returnDate) ?: return false
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time
            endDate.before(today)
        } catch (e: ParseException) {
            false
        }
    }
}

