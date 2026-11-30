/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-28.
 * Scope: Profile and campsite photo add, change and remove (US 01.08.02, US 02.01.02,
 *        US 03.03.01, US 03.06.01).
 * References: https://developer.android.com/training/data-storage/shared/photopicker
 *             https://firebase.google.com/docs/firestore/quotas
 */
package com.turing.campsite.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.util.LruCache
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.repository.ImageStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL
import java.security.MessageDigest
import kotlin.math.roundToInt

private val PhotoBackground = Color(0xFFE8EFE3)
private val CampsitePhotoBackground = Color(0xFF82967A)

// Photos are uploaded to Firebase Storage as JPEGs. Profile photos are
// 512 x 512 (about 50-100 KB), campsite photos are at most 1600 on the long
// side (about 200-500 KB), well under the 5 MB limit in storage.rules
private const val PHOTO_SIZE = 512
private const val CAMPSITE_PHOTO_SIZE = 1600
private const val JPEG_QUALITY = 85

// Photos already shown this session, up to 1/8 of the app's memory
private val photoCache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/**
 * Round profile photo, or a person icon when the user has no photo.
 *
 * @param image the photo's Storage link (or an older Base64 photo), or empty for no photo
 * @param size the width and height of the circle
 */
@Composable
fun ProfilePhoto(image: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = rememberImage(image)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PhotoBackground),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.PersonOutline,
                contentDescription = "No profile photo",
                tint = PrimaryColor,
                modifier = Modifier.size(size / 2)
            )
        }
    }
}

/**
 * Campsite photo, or a tree icon when the campsite has no photo.
 *
 * @param image the photo's Storage link (or an older Base64 photo), or empty for no photo
 * @param iconSize the size of the icon shown when there is no photo
 */
@Composable
fun CampsitePhoto(image: String, modifier: Modifier = Modifier, iconSize: Dp = 36.dp) {
    val bitmap = rememberImage(image)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CampsitePhotoBackground),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Campsite photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Terrain,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = Color.White
            )
        }
    }
}

/**
 * Loads a photo for display.
 *
 * Storage links are downloaded in the background and kept on the phone, so
 * each photo is only downloaded once. Older Base64 photos are decoded as before.
 *
 * @param image the photo's Storage link, an older Base64 photo, or empty
 * @return the image, or null while loading, when there is no photo, or if it can't be read
 */
@Composable
fun rememberImage(image: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState(initialValue = photoCache.get(image)?.asImageBitmap(), image) {
        // The state outlives a change of photo, so start again from the new one
        value = photoCache.get(image)?.asImageBitmap()
        if (value != null || image.isBlank()) return@produceState
        value = withContext(Dispatchers.IO) {
            if (!image.startsWith("https://")) return@withContext decodeImage(image)
            runCatching {
                // The file name is a hash of the link, so a new photo gets a new file
                val name = MessageDigest.getInstance("SHA-1").digest(image.toByteArray())
                    .joinToString("") { "%02x".format(it) }
                val file = File(context.cacheDir, "photos/$name.jpg")
                if (!file.exists()) {
                    file.parentFile?.mkdirs()
                    file.writeBytes(URL(image).readBytes())
                }
                BitmapFactory.decodeFile(file.path)?.also { photoCache.put(image, it) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * Turns a saved Base64 photo back into an image.
 *
 * @return the image, or null if there is no photo or it can't be read
 */
fun decodeImage(image: String): ImageBitmap? {
    if (image.isBlank()) return null
    return try {
        val bytes = Base64.decode(image, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (e: IllegalArgumentException) {
        null
    }
}

/**
 * Shrinks a picked photo to a square JPEG and uploads it to Firebase Storage,
 * so its link can be saved in the user's Firestore document.
 *
 * This reads the file and uploads it, so call it off the main thread.
 *
 * @param uri the photo returned by the photo picker
 * @return the photo's Storage link, or null if it can't be read or uploaded
 */
fun encodeProfileImage(context: Context, uri: Uri): String? =
    shrinkImage(context, uri, PHOTO_SIZE, square = true)?.let {
        runCatching { ImageStorage.uploadProfilePhoto(it) }.getOrNull()
    }

/**
 * Shrinks a picked campsite photo, keeping its shape, and uploads it to
 * Firebase Storage, so its link can be saved in the campsite's document.
 *
 * This reads the file and uploads it, so call it off the main thread.
 *
 * @param uri the photo returned by the photo picker
 * @return the photo's Storage link, or null if it can't be read or uploaded
 */
fun encodeCampsiteImage(context: Context, uri: Uri): String? =
    shrinkImage(context, uri, CAMPSITE_PHOTO_SIZE, square = false)?.let {
        runCatching { ImageStorage.uploadCampsitePhoto(it) }.getOrNull()
    }

/**
 * Reads a photo, turns it upright, shrinks it and returns it as JPEG bytes.
 *
 * @param size the width and height of a square photo, or the long side otherwise
 * @param square true to cut the middle square out of the photo
 */
private fun shrinkImage(context: Context, uri: Uri, size: Int, square: Boolean): ByteArray? {
    val resolver = context.contentResolver
    return try {
        // Read only the size first, so a big camera photo isn't loaded at full size
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Square photos need the short side, others the long side, to stay at least size
        val side = if (square) {
            minOf(bounds.outWidth, bounds.outHeight)
        } else {
            maxOf(bounds.outWidth, bounds.outHeight)
        }
        var sampleSize = 1
        while (side / (sampleSize * 2) >= size) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        // Camera photos are often stored sideways with a rotation tag
        val rotation = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        // Cut the middle square out (or keep the whole photo), turn it upright and shrink it
        val cropSide = minOf(bitmap.width, bitmap.height)
        val upright = Bitmap.createBitmap(
            bitmap,
            if (square) (bitmap.width - cropSide) / 2 else 0,
            if (square) (bitmap.height - cropSide) / 2 else 0,
            if (square) cropSide else bitmap.width,
            if (square) cropSide else bitmap.height,
            Matrix().apply { postRotate(rotation) },
            true
        )
        val scale = minOf(1f, size.toFloat() / maxOf(upright.width, upright.height))
        val small = if (square) {
            Bitmap.createScaledBitmap(upright, size, size, true)
        } else {
            Bitmap.createScaledBitmap(
                upright,
                maxOf(1, (upright.width * scale).roundToInt()),
                maxOf(1, (upright.height * scale).roundToInt()),
                true
            )
        }

        val output = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        output.toByteArray()
    } catch (e: Exception) {
        null
    }
}
