package com.car.rental.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.car.rental.app.databinding.ActivityAddCarBinding
import com.car.rental.app.model.Car
import com.car.rental.app.utils.FirebaseHelper
import com.car.rental.app.utils.ImageUtils
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import java.io.InputStream

class AddCarActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddCarBinding
    private var carId: String? = null
    private var isEditMode = false
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private var selectedImageBase64: String = ""
    private val PICK_IMAGE_REQUEST = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddCarBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup toolbar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        // Cek mode edit atau tambah
        carId = intent.getStringExtra("carId")
        isEditMode = carId != null

        if (isEditMode) {
            binding.toolbar.title = getString(R.string.edit_car)
            loadCarData()
        } else {
            binding.toolbar.title = getString(R.string.add_car)
            binding.btnDelete.visibility = android.view.View.GONE
        }

        // Tombol upload gambar
        binding.btnUploadImage.setOnClickListener {
            pickImage()
        }

        // Tombol simpan
        binding.btnSave.setOnClickListener {
            saveCar()
        }

        // Tombol hapus
        binding.btnDelete.setOnClickListener {
            deleteCar()
        }
    }

    // 🔹 Ambil data mobil dari Firestore untuk mode edit
    private fun loadCarData() {
        firestore.collection("cars").document(carId!!)
            .get()
            .addOnSuccessListener { doc ->
                val car = doc.toObject(Car::class.java)
                if (car != null) {
                    binding.etCarName.setText(car.name)
                    binding.etCarType.setText(car.type)
                    binding.etPrice.setText(car.price.toString())
                    binding.etDescription.setText(car.description)
                    if (!car.imageUrl.isNullOrEmpty()) {
                        selectedImageBase64 = car.imageUrl
                        loadBase64Image(car.imageUrl)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Gagal memuat data mobil", Toast.LENGTH_SHORT).show()
            }
    }

    // 🔹 Simpan data mobil baru atau edit data lama
    private fun saveCar() {
        val name = binding.etCarName.text.toString().trim()
        val type = binding.etCarType.text.toString().trim()
        val priceText = binding.etPrice.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()

        if (name.isEmpty() || type.isEmpty() || priceText.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, getString(R.string.please_fill_all_fields), Toast.LENGTH_SHORT).show()
            return
        }

        val price = try {
            priceText.toInt()
        } catch (e: NumberFormatException) {
            Toast.makeText(this, "Harga tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        val carData = hashMapOf(
            "name" to name,
            "type" to type,
            "price" to price,
            "description" to description,
            "imageUrl" to selectedImageBase64 // Simpan base64 string
        )

        binding.progressBar.visibility = android.view.View.VISIBLE

        if (isEditMode && carId != null) {
            // 🔸 Update data
            firestore.collection("cars").document(carId!!)
                .update(carData as Map<String, Any>)
                .addOnSuccessListener {
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "Mobil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            // 🔸 Tambah data baru
            firestore.collection("cars")
                .add(carData)
                .addOnSuccessListener { docRef ->
                    // Simpan ID ke field `id`
                    firestore.collection("cars").document(docRef.id)
                        .update("id", docRef.id)
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "Mobil berhasil ditambahkan", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    binding.progressBar.visibility = android.view.View.GONE
                    Toast.makeText(this, "Gagal menambahkan mobil: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // 🔹 Hapus mobil
    private fun deleteCar() {
        if (carId == null) return
        firestore.collection("cars").document(carId!!)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Mobil berhasil dihapus", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal menghapus: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // 🔹 Pilih gambar dari gallery
    private fun pickImage() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    // 🔹 Handle hasil dari image picker
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            val imageUri: Uri? = data.data
            if (imageUri != null) {
                try {
                    val inputStream: InputStream? = contentResolver.openInputStream(imageUri)
                    if (inputStream != null) {
                        selectedImageBase64 = ImageUtils.encodeImageToBase64(inputStream)
                        if (selectedImageBase64.isNotEmpty()) {
                            loadBase64Image(selectedImageBase64)
                            Toast.makeText(this, "Gambar berhasil dipilih", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Gagal memproses gambar", Toast.LENGTH_SHORT).show()
                        }
                        inputStream.close()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    e.printStackTrace()
                }
            }
        }
    }

    // 🔹 Load base64 image ke ImageView
    private fun loadBase64Image(base64String: String) {
        if (base64String.isNotEmpty()) {
            try {
                val bitmap = ImageUtils.decodeBase64ToBitmap(base64String)
                if (bitmap != null) {
                    Glide.with(this)
                        .load(bitmap)
                        .into(binding.ivCarImage)
                } else {
                    Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
                e.printStackTrace()
            }
        }
    }
}
