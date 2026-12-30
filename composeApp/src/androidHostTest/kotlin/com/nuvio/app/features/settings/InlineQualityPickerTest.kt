package com.nuvio.app.features.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nuvio.app.core.ui.LocalInlineDialogSurface
import com.nuvio.app.core.ui.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h800dp")
class InlineQualityPickerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun embeddedChoiceInvokesSelectionAndDismiss() {
        var selected by mutableStateOf("Normal")
        var dismissals = 0
        compose.setContent {
            NuvioTheme {
                Column {
                    CompositionLocalProvider(LocalInlineDialogSurface provides true) {
                        DebridSingleChoiceDialog(
                            title = "Low quality groups",
                            selectedValue = selected,
                            options = listOf("Normal", "Hide"),
                            label = { it },
                            onSelected = { selected = it },
                            onDismiss = { dismissals++ },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Normal").assertIsSelected()
        compose.onNodeWithText("Hide").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals("Hide", selected); assertEquals(1, dismissals) }
    }
}
