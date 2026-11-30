
package com.turing.campsite.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.turing.campsite.PrimaryColor
import com.turing.campsite.ui.components.FilterChip
import com.turing.campsite.ui.components.rememberImage
import com.turing.campsite.ui.theme.Fraunces

private val PageBackground = Color(0xFFF6F4ED)
private val CardBackground = Color(0xFFFCFBF7)
private val CardBorder = Color(0xFFDFE2D8)
private val SecondaryText = Color(0xFF7A8079)
private val DeleteColor = Color(0xFF994E43)
private val ThumbnailBackground = Color(0xFF82967A)

/**
 * Image categories available in the admin browser.
 */
enum class ImageType {
    CAMPSITE,
    PROFILE
}

/**
 * Available image filters.
 */
private enum class ImageFilter(val label: String) {
    ALL("All"),
    CAMPSITES("Campsites"),
    PROFILES("Profiles")
}

/**
 * One uploaded photo shown to the admin.
 *
 * @property id the campsite id or the user uid the photo belongs to
 * @property type whether it is a campsite photo or a profile photo
 * @property uploader the campsite name or the user's name
 * @property image the photo as a Base64 JPEG
 */
data class UploadedImage(
    val id: String,
    val type: ImageType,
    val uploader: String,
    val image: String
) {
    /** Unique in the grid, since a campsite and a user could share an id. */
    val key: String get() = "$type/$id"
}

/**
 * Admin image browser (US 03.06.01).
 *
 * Shows every uploaded campsite and profile photo. Tap photos to select them,
 * then remove them (US 03.03.01).
 *
 * @param images the uploaded photos
 * @param onRemoveClick called with the selected photos after the admin confirms
 */
@Composable
fun AdminBrowseImageScreen(
    onBackClick: () -> Unit,
    images: List<UploadedImage> = emptyList(),
    onRemoveClick: (List<UploadedImage>) -> Unit = {}
) {
    var selectedFilter by remember {
        mutableStateOf(ImageFilter.ALL)
    }

    var selectedImageIds by remember {
        mutableStateOf(setOf<String>())
    }

    var confirmingRemove by remember {
        mutableStateOf(false)
    }

    val visibleImages = images.filter { image ->
        when (selectedFilter) {
            ImageFilter.ALL -> true
            ImageFilter.CAMPSITES -> image.type == ImageType.CAMPSITE
            ImageFilter.PROFILES -> image.type == ImageType.PROFILE
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Header with back navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to admin home",
                        modifier = Modifier.size(22.dp),
                        tint = PrimaryColor
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Browse Images",
                    fontSize = 24.sp,
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Search bar (visual placeholder)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(9.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = PrimaryColor
                    )

                    Text(
                        text = "Search by uploader or type",
                        fontSize = 12.sp,
                        color = SecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Image category filters
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImageFilter.entries.forEach { filter ->
                    FilterChip(
                        label = filter.label,
                        selected = selectedFilter == filter,
                        onClick = {
                            selectedFilter = filter
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Image list heading
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All images",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryColor
                )

                Text(
                    text = "${visibleImages.size} images",
                    fontSize = 11.sp,
                    color = SecondaryText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (visibleImages.isEmpty()) {
                Text(
                    text = "No uploaded images",
                    fontSize = 12.sp,
                    color = SecondaryText
                )
            }

            // Scrollable image grid
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(
                    bottom = if (selectedImageIds.isNotEmpty()) {
                        130.dp
                    } else {
                        16.dp
                    }
                )
            ) {
                items(
                    items = visibleImages,
                    key = { it.key }
                ) { image ->
                    ImagePreviewCard(
                        image = image,
                        selected = image.key in selectedImageIds,
                        onClick = {
                            selectedImageIds =
                                if (image.key in selectedImageIds) {
                                    selectedImageIds - image.key
                                } else {
                                    selectedImageIds + image.key
                                }
                        }
                    )
                }
            }
        }

        // Selection actions
        if (selectedImageIds.isNotEmpty()) {
            ImageSelectionPanel(
                selectedCount = selectedImageIds.size,
                onDeleteClick = { confirmingRemove = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        horizontal = 20.dp,
                        vertical = 16.dp
                    )
            )
        }

        if (confirmingRemove) {
            AlertDialog(
                onDismissRequest = { confirmingRemove = false },
                title = { Text("Remove ${selectedImageIds.size} images?") },
                text = { Text("They will be taken off the campsites and profiles. This can't be undone.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onRemoveClick(images.filter { it.key in selectedImageIds })
                            selectedImageIds = emptySet()
                            confirmingRemove = false
                        }
                    ) {
                        Text("Remove", color = DeleteColor)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmingRemove = false }) {
                        Text("Cancel", color = PrimaryColor)
                    }
                }
            )
        }
    }
}

/**
 * Displays an image thumbnail and its uploader information.
 *
 * Clicking the thumbnail toggles its selection.
 */
@Composable
private fun ImagePreviewCard(
    image: UploadedImage,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val bitmap = rememberImage(image.image)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (image.type == ImageType.CAMPSITE) 140.dp else 170.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ThumbnailBackground)
                .clickable(onClickLabel = if (selected) "Unselect" else "Select", onClick = onClick)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = if (image.type == ImageType.CAMPSITE) {
                        "Campsite photo of ${image.uploader}"
                    } else {
                        "Profile photo of ${image.uploader}"
                    },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Image type indicator
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(25.dp)
                    .background(
                        Color.White.copy(alpha = 0.9f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (image.type == ImageType.CAMPSITE) {
                        Icons.Outlined.Terrain
                    } else {
                        Icons.Outlined.PersonOutline
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = PrimaryColor
                )
            }

            // Selection checkbox
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(25.dp)
                    .background(
                        if (selected) PrimaryColor else Color.White,
                        RoundedCornerShape(5.dp)
                    )
                    .border(
                        1.dp,
                        if (selected) PrimaryColor else CardBorder,
                        RoundedCornerShape(5.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = Color.White
                    )
                }
            }
        }

        Text(
            text = image.uploader,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = PrimaryColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = if (image.type == ImageType.CAMPSITE) {
                "Campsite photo"
            } else {
                "Profile photo"
            },
            fontSize = 11.sp,
            color = SecondaryText
        )
    }
}

/**
 * Displays selection information and the delete action.
 */
@Composable
private fun ImageSelectionPanel(
    selectedCount: Int,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PrimaryColor
            ) {
                Text(
                    text = "$selectedCount selected",
                    modifier = Modifier.padding(
                        horizontal = 10.dp,
                        vertical = 5.dp
                    ),
                    fontSize = 11.sp,
                    color = Color.White
                )
            }

            Surface(
                onClick = onDeleteClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(7.dp),
                color = DeleteColor
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(
                        8.dp,
                        Alignment.CenterHorizontally
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.White
                    )

                    Text(
                        text = "Delete Selected",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}
