package com.car.rental.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.car.rental.app.databinding.ItemCarBinding
import com.car.rental.app.model.Car
import com.car.rental.app.utils.ImageUtils
import com.bumptech.glide.Glide

class CarAdapter(
    private val carList: List<Car>,
    private val isAdmin: Boolean,
    private val onItemClick: (Car) -> Unit
) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

    class CarViewHolder(val binding: ItemCarBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
        val binding = ItemCarBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CarViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
        val car = carList[position]
        holder.binding.tvCarName.text = car.name
        holder.binding.tvCarType.text = car.type
        holder.binding.tvPrice.text = "Rp ${car.price}/day"

        if (car.imageUrl.isNotEmpty()) {
            // Check if it's URL or base64
            if (car.imageUrl.startsWith("http://") || car.imageUrl.startsWith("https://")) {
                // Load from URL
                Glide.with(holder.itemView.context)
                    .load(car.imageUrl)
                    .into(holder.binding.ivCarImage)
            } else {
                // Load from base64
                val bitmap = ImageUtils.decodeBase64ToBitmap(car.imageUrl)
                if (bitmap != null) {
                    Glide.with(holder.itemView.context)
                        .load(bitmap)
                        .into(holder.binding.ivCarImage)
                }
            }
        }

        holder.itemView.setOnClickListener {
            onItemClick(car)
        }
    }

    override fun getItemCount() = carList.size
}

