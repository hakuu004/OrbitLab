package com.orbit.orbitlab.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.RectF
import android.net.Uri
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.SeekBar
import androidx.appcompat.app.AlertDialog
import com.orbit.orbitlab.databinding.DialogImageEditorBinding
import java.io.File
import java.io.FileOutputStream

object ImageEditorDialog {

    fun show(context: Context, sourceUri: Uri, onCropped: (Uri) -> Unit) {
        val binding = DialogImageEditorBinding.inflate(LayoutInflater.from(context))
        val dialog = AlertDialog.Builder(context)
            .setView(binding.root)
            .setCancelable(false)
            .create()

        val sourceBitmap: Bitmap? = try {
            val input = context.contentResolver.openInputStream(sourceUri)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(input, null, options)
            input?.close()

            var sampleSize = 1
            while ((options.outWidth / sampleSize > 1920) || (options.outHeight / sampleSize > 1920)) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val input2 = context.contentResolver.openInputStream(sourceUri)
            val b = BitmapFactory.decodeStream(input2, null, decodeOptions)
            input2?.close()
            b
        } catch (_: Exception) {
            null
        }

        if (sourceBitmap == null) {
            context.toast("Gagal memuat gambar.")
            return
        }

        val matrix = Matrix()
        var currentRotation = 0f
        var userZoom = 1.0f

        var lastTouchX = 0f
        var lastTouchY = 0f

        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val factor = detector.scaleFactor
                    userZoom = (userZoom * factor).coerceIn(1.0f, 3.0f)
                    val progress = ((userZoom - 1.0f) * 100).toInt()
                    binding.seekBarZoom.progress = progress
                    updateMatrix(binding, sourceBitmap, matrix, currentRotation, userZoom)
                    return true
                }
            },
        )

        binding.ivCropImage.setOnTouchListener { v, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = event.x
                    lastTouchY = event.y
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!scaleDetector.isInProgress && event.pointerCount == 1) {
                        val dx = event.x - lastTouchX
                        val dy = event.y - lastTouchY

                        val containerW = binding.cropContainer.width.toFloat()
                        val containerH = binding.cropContainer.height.toFloat()

                        val testMatrix = Matrix(matrix)
                        testMatrix.postTranslate(dx, dy)
                        val rect = RectF(0f, 0f, sourceBitmap.width.toFloat(), sourceBitmap.height.toFloat())
                        testMatrix.mapRect(rect)

                        var allowedDx = dx
                        var allowedDy = dy
                        if (rect.left > 0) allowedDx -= rect.left
                        if (rect.right < containerW) allowedDx += (containerW - rect.right)
                        if (rect.top > 0) allowedDy -= rect.top
                        if (rect.bottom < containerH) allowedDy += (containerH - rect.bottom)

                        matrix.postTranslate(allowedDx, allowedDy)
                        binding.ivCropImage.imageMatrix = matrix
                        lastTouchX = event.x
                        lastTouchY = event.y
                    }
                }
                MotionEvent.ACTION_UP -> {
                    v.performClick()
                }
            }
            true
        }

        binding.cropContainer.post {
            binding.ivCropImage.setImageBitmap(sourceBitmap)
            resetMatrix(binding, sourceBitmap, matrix)
        }

        binding.seekBarZoom.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    userZoom = 1.0f + (progress / 100.0f)
                    updateMatrix(binding, sourceBitmap, matrix, currentRotation, userZoom)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnRotate.setOnClickListener {
            currentRotation = (currentRotation + 90f) % 360f
            updateMatrix(binding, sourceBitmap, matrix, currentRotation, userZoom)
        }

        binding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        binding.btnApply.setOnClickListener {
            val croppedUri = cropAndSave(context, binding, sourceBitmap, matrix)
            if (croppedUri != null) {
                onCropped(croppedUri)
            } else {
                context.toast("Gagal memproses gambar.")
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun resetMatrix(
        binding: DialogImageEditorBinding,
        bitmap: Bitmap,
        matrix: Matrix,
    ) {
        val containerW = binding.cropContainer.width.toFloat()
        val containerH = binding.cropContainer.height.toFloat()
        if (containerW <= 0 || containerH <= 0) return

        val scale = Math.max(containerW / bitmap.width, containerH / bitmap.height)
        val dx = (containerW - bitmap.width * scale) / 2f
        val dy = (containerH - bitmap.height * scale) / 2f

        matrix.reset()
        matrix.postScale(scale, scale)
        matrix.postTranslate(dx, dy)
        binding.ivCropImage.imageMatrix = matrix
    }

    private fun updateMatrix(
        binding: DialogImageEditorBinding,
        bitmap: Bitmap,
        matrix: Matrix,
        rotation: Float,
        zoom: Float,
    ) {
        val containerW = binding.cropContainer.width.toFloat()
        val containerH = binding.cropContainer.height.toFloat()
        if (containerW <= 0 || containerH <= 0) return

        val baseScale = Math.max(containerW / bitmap.width, containerH / bitmap.height)
        val totalScale = baseScale * zoom

        val centerX = containerW / 2f
        val centerY = containerH / 2f

        matrix.reset()
        matrix.postTranslate(-bitmap.width / 2f, -bitmap.height / 2f)
        matrix.postRotate(rotation)
        matrix.postScale(totalScale, totalScale)
        matrix.postTranslate(centerX, centerY)

        val rect = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
        matrix.mapRect(rect)
        var dx = 0f
        var dy = 0f
        if (rect.left > 0) dx -= rect.left
        if (rect.right < containerW) dx += (containerW - rect.right)
        if (rect.top > 0) dy -= rect.top
        if (rect.bottom < containerH) dy += (containerH - rect.bottom)
        matrix.postTranslate(dx, dy)

        binding.ivCropImage.imageMatrix = matrix
    }

    private fun cropAndSave(
        context: Context,
        binding: DialogImageEditorBinding,
        bitmap: Bitmap,
        matrix: Matrix,
    ): Uri? {
        return try {
            val containerW = binding.cropContainer.width.coerceAtLeast(1)
            val containerH = binding.cropContainer.height.coerceAtLeast(1)

            val croppedBmp = Bitmap.createBitmap(containerW, containerH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(croppedBmp)
            canvas.drawBitmap(bitmap, matrix, null)

            val outFile = File(context.cacheDir, "edited_doc_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                croppedBmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            Uri.fromFile(outFile)
        } catch (_: Exception) {
            null
        }
    }
}
