package com.turing.campsite.ui.screens.owner

import androidx.compose.runtime.Composable
import com.turing.campsite.data.model.Campsite
import com.turing.campsite.ui.components.LotteryForm
import com.turing.campsite.ui.components.LotteryFormData
import com.turing.campsite.ui.components.LotteryFormMode
import com.turing.campsite.ui.viewmodel.LotteryViewModel

@Composable
fun OwnerMultiLotteryScreen(
    lotteryViewModel: LotteryViewModel,
    campsites: List<Campsite> = emptyList(),
    currentOwnerId: String,
    onBackClick: () -> Unit,
    initialData: LotteryFormData = LotteryFormData(),
    onUpdateClick: (LotteryFormData) -> Unit = {}
) {
    LotteryForm(
        ownerId = initialData.ownerId,
        currentOwnerId = currentOwnerId,
        lotteryViewModel = lotteryViewModel,
        mode = LotteryFormMode.MULTI,
        campsites = campsites,
        title = "Multi-Owner Lottery",
        description = "Add your campsites to this lottery!",
        actionLabel = "Multi Lottery",
        onBackClick = onBackClick,
        onSubmitClick = onUpdateClick,
        initialData = initialData
    )
}