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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.turing.campsite.PrimaryColor
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

private val PhotoBackground = Color(0xFFE8EFE3)
private val CampsitePhotoBackground = Color(0xFF82967A)

// Photos are saved as small JPEGs, well under Firestore's 1 MB limit for
// one document. Profile photos are 256 x 256 (about 20-40 KB), campsite
// photos are at most 720 on the long side (about 60-120 KB)
private const val PHOTO_SIZE = 256
private const val CAMPSITE_PHOTO_SIZE = 720

/**
 * Round profile photo, or a person icon when the user has no photo.
 *
 * @param image the photo as a Base64 JPEG, or empty for no photo
 * @param size the width and height of the circle
 */
@Composable
fun ProfilePhoto(image: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = remember(image) { decodeImage(image) }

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
 * @param image the photo as a Base64 JPEG, or empty for no photo
 * @param iconSize the size of the icon shown when there is no photo
 */
@Composable
fun CampsitePhoto(image: String, modifier: Modifier = Modifier, iconSize: Dp = 36.dp) {
    val bitmap = remember(image) { decodeImage(image) }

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
 * Shrinks a picked photo to a small square JPEG and turns it into Base64
 * text, so it can be saved in the user's Firestore document.
 *
 * This reads the file, so call it off the main thread.
 *
 * @param uri the photo returned by the photo picker
 * @return the photo as Base64 text, or null if it can't be read
 */
fun encodeProfileImage(context: Context, uri: Uri): String? =
    encodeImage(context, uri, PHOTO_SIZE, square = true)

/**
 * Shrinks a picked campsite photo, keeping its shape, and turns it into
 * Base64 text, so it can be saved in the campsite's Firestore document.
 *
 * This reads the file, so call it off the main thread.
 *
 * @param uri the photo returned by the photo picker
 * @return the photo as Base64 text, or null if it can't be read
 */
fun encodeCampsiteImage(context: Context, uri: Uri): String? =
    encodeImage(context, uri, CAMPSITE_PHOTO_SIZE, square = false)

/**
 * Reads a photo, turns it upright, shrinks it and returns it as Base64 JPEG.
 *
 * @param size the width and height of a square photo, or the long side otherwise
 * @param square true to cut the middle square out of the photo
 */
private fun encodeImage(context: Context, uri: Uri, size: Int, square: Boolean): String? {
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
        small.compress(Bitmap.CompressFormat.JPEG, 80, output)
        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}
