package com.evenledger.app.data.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

class ReceiptImageStore(private val context: Context) {

    private val receiptsDir: File
        get() = File(context.filesDir, "receipts").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importReceiptFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(uri, maxDimension = 1600)
                ?: error("Unable to decode selected image")
            val targetFile = File(receiptsDir, "rcpt_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 84, out)
            }
            bitmap.recycle()
            targetFile.absolutePath
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val width = info.size.width
                val height = info.size.height
                val longest = max(width, height)
                if (longest > maxDimension) {
                    val scale = maxDimension.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }

    suspend fun deleteReceiptFile(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.canonicalPath == receiptsDir.canonicalPath) {
                file.delete()
            }
        }
    }

    suspend fun pruneOrphans(activePaths: Set<String>) = withContext(Dispatchers.IO) {
        runCatching {
            receiptsDir.listFiles()?.forEach { file ->
                if (file.absolutePath !in activePaths) {
                    file.delete()
                }
            }
        }
    }
}
