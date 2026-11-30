package com.turing.campsite.ui.screens.owner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.google.firebase.Timestamp
import com.turing.campsite.data.model.LotteryEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import org.junit.Rule
import org.junit.Test

class WaitlistEntrantCardTest {
    @get:Rule val compose = createComposeRule()
    private val joined = Calendar.getInstance().apply { clear(); set(2026, Calendar.NOVEMBER, 26, 12, 0) }.time
    private val entry = LotteryEntry(id = "entrant-a", entrantId = "entrant-a", joinedAt = Timestamp(joined))

    @Test
    fun showsSavedName() {
        compose.setContent { WaitlistEntrantCard(entry, "Test Entrant") }
        compose.onNodeWithText("Test Entrant").assertIsDisplayed()
        compose.onNodeWithText("entrant-a").assertDoesNotExist()
        val expected = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(joined)
        compose.onNodeWithText("Joined $expected").assertIsDisplayed()
        compose.onNodeWithText("Timestamp(", substring = true).assertDoesNotExist()
    }

    @Test
    fun showsIdWhenNameIsMissing() {
        compose.setContent { WaitlistEntrantCard(entry, null) }
        compose.onNodeWithText("entrant-a").assertIsDisplayed()
    }
}
