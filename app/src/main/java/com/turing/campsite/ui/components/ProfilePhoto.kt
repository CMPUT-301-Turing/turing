/* AI Assistance Disclosure: Anthropic, Claude (Opus 5.5), 2026-11-28.
 * Scope: Profile photo add, change and remove (US 01.08.02).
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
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
import com.turing.campsite.PrimaryColor
import java.io.ByteArrayOutputStream

private val PhotoBackground = Color(0xFFE8EFE3)

// Photos are saved as 256 x 256 JPEGs, about 20-40 KB, well under
// Firestore's 1 MB limit for one document
private const val PHOTO_SIZE = 256

/**
 * Round profile photo, or a person icon when the user has no photo.
 *
 * @param image the photo as a Base64 JPEG, or empty for no photo
 * @param size the width and height of the circle
 */
@Composable
fun ProfilePhoto(image: String, size: Dp, modifier: Modifier = Modifier) {
    val bitmap = remember(image) { decodeProfileImage(image) }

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
 * Turns a saved Base64 photo back into an image.
 *
 * @return the image, or null if there is no photo or it can't be read
 */
fun decodeProfileImage(image: String): ImageBitmap? {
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
fun encodeProfileImage(context: Context, uri: Uri): String? {
    val resolver = context.contentResolver
    return try {
        // Read only the size first, so a big camera photo isn't loaded at full size
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= PHOTO_SIZE &&
            bounds.outHeight / (sampleSize * 2) >= PHOTO_SIZE
        ) {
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

        // Cut the middle square out, turn it upright and shrink it
        val side = minOf(bitmap.width, bitmap.height)
        val square = Bitmap.createBitmap(
            bitmap,
            (bitmap.width - side) / 2,
            (bitmap.height - side) / 2,
            side,
            side,
            Matrix().apply { postRotate(rotation) },
            true
        )
        val small = Bitmap.createScaledBitmap(square, PHOTO_SIZE, PHOTO_SIZE, true)

        val output = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 80, output)
        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    } catch (e: Exception) {
        null
    }
}
