package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.turing.campsite.PrimaryColor
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.ui.components.CampsiteCard
import com.turing.campsite.ui.components.LotteryCard
import com.turing.campsite.ui.viewmodel.LotteryViewModel
import com.turing.campsite.ui.theme.Fraunces

/**
 * This screen is for showing an Owner's current active lotteries and allowing them to view details and edit each one
 */
@Composable
fun OwnerActiveLotteriesScreen(
    lotteryViewModel: LotteryViewModel,
    ownerId: String,
    onBackClick: () -> Unit,
    onLotteryClick: (String) -> Unit
){

    OwnerActiveLotteriesScreen(
        lotteries = lotteryViewModel.ownerLot,
        onBackClick = onBackClick,
        onLotteryClick = onLotteryClick
    )
}

@Composable
fun OwnerActiveLotteriesScreen(
    lotteries: List<Lottery>,
    onBackClick: () -> Unit,
    onLotteryClick: (String) -> Unit
){
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PrimaryColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Active Lotteries",
                fontSize = 22.sp,
                fontFamily = Fraunces,
                fontWeight = FontWeight.Bold,
                color = PrimaryColor
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(
                items = lotteries,
                key = { it.id }
            ) { lottery ->
                LotteryCard(
                    lottery = lottery,
                    onClick = {
                        onLotteryClick(lottery.id)
                    }
                )

            }
        }
    }
}