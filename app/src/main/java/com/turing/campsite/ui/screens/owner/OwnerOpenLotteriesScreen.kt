package com.turing.campsite.ui.screens.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.turing.campsite.data.model.Lottery
import com.turing.campsite.ui.components.LotteryCard
import com.turing.campsite.ui.viewmodel.LotteryViewModel

/**
 * This screen is for viewing open lotteries/lotteries that have multi enabled. here owners can edit their own multi-owner lottery,
 * or join another owner's
 */
@Composable
fun OwnerOpenLotteriesScreen(
    lotteryViewModel: LotteryViewModel,
    ownerId: String,
    onBackClick: () -> Unit,
    onLotteryClick: (String) -> Unit
) = OwnerOpenLotteriesScreen(
    lotteries = lotteryViewModel.multiLotteries,
    onBackClick = onBackClick,
    onLotteryClick = onLotteryClick,
    isLoading = lotteryViewModel.isLoading,
    errorMessage = lotteryViewModel.errorMessage
)

/** Only lotteries currently within registration and free of deletion gates are shown. */
@Composable
fun OwnerOpenLotteriesScreen(
    lotteries: List<Lottery>,
    onBackClick: () -> Unit,
    onLotteryClick: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null
) {
    val open = lotteries.filter { it.isOwnerParticipationOpen() }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row {
            IconButton(onClick = onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Open Lotteries", style = MaterialTheme.typography.headlineSmall)
        }
        Text("Multi-owner lotteries accepting campsite participation during registration.")
        when {
            isLoading -> CircularProgressIndicator()
            errorMessage != null -> Text(errorMessage, color = MaterialTheme.colorScheme.error)
            open.isEmpty() -> Text("No open multi-owner lotteries.")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(open, key = { it.id }) { lottery ->
                    LotteryCard(lottery = lottery, onClick = { onLotteryClick(lottery.id) })
                }
            }
        }
    }
}
