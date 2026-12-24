package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64

/**
 * Decodes real Base64 JPEG data URLs ("data:image/jpeg;base64,...") synced from Shivam Owner
 * into Android Bitmaps for display inside the Customer design catalog.
 */
object PhotoCompressor {
    fun decodeDataUrl(dataUrl: String): Bitmap? {
        if (dataUrl.isBlank()) return null
        return try {
            val clean = if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
