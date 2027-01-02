package `in`.iambhvsh.haze.data.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Stores cropped local-only profile photos in `noBackupFilesDir`. */
@Singleton
class ProfilePhotos @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun add(source: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val decoded = decode(source) ?: return@withContext null
            val side = minOf(decoded.width, decoded.height)
            val square = Bitmap.createBitmap(decoded, (decoded.width - side) / 2, (decoded.height - side) / 2, side, side)
            val small = if (side > SIZE) Bitmap.createScaledBitmap(square, SIZE, SIZE, true) else square
            // A new name each time, so no image cache can show the one before.
            val name = "${UUID.randomUUID()}.jpg"
            val target = file(context, name).apply { parentFile?.mkdirs() }
            target.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            name
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("ProfilePhotos", "Could not use that photo", e)
            null
        }
    }

    suspend fun keepOnly(names: Set<String>) = withContext(Dispatchers.IO) {
        folder(context).listFiles()?.forEach { if (it.name !in names) it.delete() }
        Unit
    }

    /** Scales down and applies EXIF rotation on pre-API 28 where BitmapFactory ignores it. */
    private fun decode(source: Uri): Bitmap? {
        val resolver = context.contentResolver
        fun shrink(width: Int, height: Int) = SIZE.toFloat() / minOf(width, height)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, source)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val by = shrink(info.size.width, info.size.height)
                if (by < 1f) decoder.setTargetSize(
                    (info.size.width * by).roundToInt().coerceAtLeast(1),
                    (info.size.height * by).roundToInt().coerceAtLeast(1)
                )
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val by = shrink(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (by * sample * 2 <= 1f) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val degrees = runCatching {
            resolver.openInputStream(source)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f
        if (degrees == 0f) return decoded
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(degrees) }, true)
    }

    companion object {
        private const val SIZE = 512

        private fun folder(context: Context) = File(context.noBackupFilesDir, "profile_photos")

        fun file(context: Context, name: String) = File(folder(context), name)
    }
}
