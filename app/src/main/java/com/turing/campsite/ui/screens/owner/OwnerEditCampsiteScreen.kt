package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.ui.components.CampsiteForm
import com.turing.campsite.ui.components.CampsiteFormData
import com.turing.campsite.ui.components.CampsiteFormMode
import com.turing.campsite.ui.viewmodel.CampsiteViewModel

@Composable
fun OwnerEditCampsiteScreen(
    campsiteId: String,
    campsiteViewModel: CampsiteViewModel,
    onBackClick: () -> Unit
) {
    LaunchedEffect(campsiteId) {
        campsiteViewModel.select(campsiteId)
    }

    OwnerEditCampsiteScreen(
        currentCampsite = campsiteViewModel.selectedCampsite,
        onBackClick = onBackClick,
        onUpdate = { campsite ->
            if (!campsiteViewModel.isLoading) {
                campsiteViewModel.update(campsite) { onBackClick() }
            }
        }
    )
}

/** Renders the edit form independently of loading and persistence. */
@Composable
internal fun OwnerEditCampsiteScreen(
    currentCampsite: Campsite?,
    onBackClick: () -> Unit,
    onUpdate: (Campsite) -> Unit
) {

    val initialFormData = remember(currentCampsite) {
        currentCampsite?.let { campsite ->
            CampsiteFormData(
                ownerId = campsite.ownerId,
                name = campsite.name,
                maximumOccupancy = campsite.maxOccupancy.toString(),
                description = campsite.description,
                location = campsite.location,
                mapLocation = campsite.mapLocation,
                tags = campsite.tags,
                campsiteRules = campsite.rulesText,
                cancellationPolicy = campsite.cancellationPolicy,
                confirmationRequired = campsite.confirmationRequired,
                isActive = campsite.active,
                image = campsite.imageUrl
            )
        }
    }

    if (initialFormData == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        key(currentCampsite?.id) {
            CampsiteForm(
                mode = CampsiteFormMode.EDIT,
                initialData = initialFormData,
                onBackClick = onBackClick,
                onSecondaryAction = {
                    onBackClick()
                },
                onPrimaryAction = { updatedFormData ->
                    val updatedCampsite = currentCampsite!!.copy(
                        name = updatedFormData.name,
                        maxOccupancy = updatedFormData.maximumOccupancy.toIntOrNull() ?: currentCampsite.maxOccupancy,
                        description = updatedFormData.description,
                        location = updatedFormData.location,
                        mapLocation = updatedFormData.mapLocation,
                        tags = updatedFormData.tags,
                        rulesText = updatedFormData.campsiteRules,
                        cancellationPolicy = updatedFormData.cancellationPolicy,
                        confirmationRequired = updatedFormData.confirmationRequired,
                        active = updatedFormData.isActive,
                        imageUrl = updatedFormData.image
                    )
                    onUpdate(updatedCampsite)
                }
            )
        }
    }
}
