package com.nuvio.app.features.livetv.ui.sports

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h800dp")
class SportsChannelRegionPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun reminderLeadChoiceUpdatesImmediately() {
        var selected by mutableStateOf(5)
        compose.setContent {
            NuvioTheme {
                Column { GameAlertsLeadOptions(selected) { selected = it } }
            }
        }
        compose.onNodeWithTag("game-alert-lead-5").assertIsSelected()
        compose.onNodeWithTag("game-alert-lead-15").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(15, selected) }
    }

    @Test fun selectingEnglishInvokesTheChoiceAndUpdatesTheSelectedOption() {
        var selected by mutableStateOf("")
        val picks = mutableListOf<String>()
        compose.setContent {
            NuvioTheme {
                Column { SportsChannelRegionOptions(selected) { picks += it; selected = it } }
            }
        }
        compose.onNodeWithTag("sports-channel-region-all").assertIsSelected()
        compose.onNodeWithTag("sports-channel-region-EN").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(listOf("EN"), picks) }
        compose.onNodeWithTag("sports-channel-region-all").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(listOf("EN", ""), picks) }
    }
}
