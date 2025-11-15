package com.car.rental.app.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.InputStream

object ImageUtils {
    
    /**
     * Convert image InputStream to Base64 string
     */
    fun encodeImageToBase64(inputStream: InputStream, maxWidth: Int = 800, maxHeight: Int = 800): String {
        try {
            // Decode image
            val bitmap = BitmapFactory.decodeStream(inputStream)
            
            // Resize if needed to reduce size
            val resizedBitmap = resizeBitmap(bitmap, maxWidth, maxHeight)
            
            // Compress and convert to base64
            val outputStream = ByteArrayOutputStream()
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            val imageBytes = outputStream.toByteArray()
            
            return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            return ""
        }
    }
    
    /**
     * Convert Bitmap to Base64 string
     */
    fun bitmapToBase64(bitmap: Bitmap, quality: Int = 80): String {
        try {
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            val imageBytes = outputStream.toByteArray()
            return Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            return ""
        }
    }
    
    /**
     * Decode Base64 string to Bitmap
     */
    fun decodeBase64ToBitmap(base64String: String): Bitmap? {
        return try {
            // Remove data URI prefix if present
            val base64 = if (base64String.startsWith("data:image")) {
                base64String.substringAfter(",")
            } else {
                base64String
            }
            
            val imageBytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Resize bitmap to fit within max dimensions while maintaining aspect ratio
     */
    private fun resizeBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        
        if (width <= maxWidth && height <= maxHeight) {
            return bitmap
        }
        
        val ratio = minOf(maxWidth.toFloat() / width, maxHeight.toFloat() / height)
        val newWidth = (width * ratio).toInt()
        val newHeight = (height * ratio).toInt()
        
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
    
    /**
     * Get base64 image data URI for Glide
     */
    fun getBase64ImageUri(base64String: String): String {
        return "data:image/jpeg;base64,$base64String"
    }
}

