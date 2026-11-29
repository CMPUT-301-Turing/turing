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
    // 👇 1. Tell the ViewModel to fetch this specific campsite
    LaunchedEffect(campsiteId) {
        campsiteViewModel.select(campsiteId)
    }

    // 👇 2. Use selectedCampsite instead of searching the list
    val currentCampsite = campsiteViewModel.selectedCampsite

    // 3. Map to Form Data (Only if data is loaded)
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
                isActive = campsite.active
            )
        }
    }

    // 4. If data is still loading, show a spinner. Otherwise, show the form.
    if (initialFormData == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        // key() forces the form to rebuild exactly once when data arrives
        key(currentCampsite?.id) {
            CampsiteForm(
                mode = CampsiteFormMode.EDIT,
                initialData = initialFormData,
                onBackClick = onBackClick,
                onSecondaryAction = {
                    onBackClick()
                },
                onPrimaryAction = { updatedFormData ->
                    // Since initialFormData is not null, currentCampsite is definitely not null
                    if (!campsiteViewModel.isLoading) {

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
                            active = updatedFormData.isActive
                        )

                        // 👇 5. Save and go back
                        campsiteViewModel.update(updatedCampsite) {
                            onBackClick()
                        }
                    }
                }
            )
        }
    }
}