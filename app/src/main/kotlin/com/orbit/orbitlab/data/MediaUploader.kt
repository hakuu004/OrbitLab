package com.orbit.orbitlab.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Abstraksi penyimpanan berkas (foto profil, dokumentasi & lampiran langkah praktikum).
 * Mengonversi gambar ke Base64 Data URI agar tersimpan langsung di Firestore
 * dan dapat diakses antar perangkat tanpa perlu konfigurasi Firebase Storage.
 */
interface MediaUploader {
    /** @return Data URI string berformat "data:image/jpeg;base64,..." yang disimpan ke Firestore. */
    suspend fun upload(uri: Uri, folder: String): String
}

class Base64MediaUploader(private val context: Context) : MediaUploader {
    override suspend fun upload(uri: Uri, folder: String): String {
        return withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(input)
            input?.close()
                ?: throw IllegalStateException("Tidak dapat membaca file gambar.")

            val maxSize = if (folder == "profile_photos") 300 else 800
            val scaled = scaleBitmap(bitmap, maxSize)

            val outputStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            val bytes = outputStream.toByteArray()
            val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
            "data:image/jpeg;base64,$base64"
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        var width = bitmap.width
        var height = bitmap.height
        if (width <= maxSize && height <= maxSize) return bitmap

        val bitmapRatio = width.toFloat() / height.toFloat()
        if (bitmapRatio > 1) {
            width = maxSize
            height = (width / bitmapRatio).toInt()
        } else {
            height = maxSize
            width = (height * bitmapRatio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }
}
