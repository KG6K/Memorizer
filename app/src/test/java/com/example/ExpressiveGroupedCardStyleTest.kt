package com.example

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.model.ScanFolderEntry
import com.example.player.PlayerUiState
import com.example.ui.components.ExpressiveGroupTokens
import com.example.ui.components.SettingsScreen
import com.example.ui.components.expressiveExpandableChildShellShape
import com.example.ui.components.expressiveExpandableHeaderShape
import com.example.ui.components.expressiveHorizontalGroupShape
import com.example.ui.components.expressiveVerticalGroupShape
import com.example.ui.theme.AppThemeSetting
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExpressiveGroupedCardStyleTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val density = Density(1f)
    private val sampleSize = Size(300f, 100f)

    private fun RoundedCornerShape.cornersPx(): List<Float> = listOf(
        topStart.toPx(sampleSize, density),
        topEnd.toPx(sampleSize, density),
        bottomEnd.toPx(sampleSize, density),
        bottomStart.toPx(sampleSize, density)
    )

    @Test
    fun `expressiveVerticalGroupShape assigns outer and inner corners by group position`() {
        val outer = ExpressiveGroupTokens.OuterCornerRadius.value
        val inner = ExpressiveGroupTokens.InnerCornerRadius.value

        assertEquals(listOf(outer, outer, outer, outer), expressiveVerticalGroupShape(0, 1).cornersPx())
        assertEquals(listOf(outer, outer, inner, inner), expressiveVerticalGroupShape(0, 3).cornersPx())
        assertEquals(listOf(inner, inner, inner, inner), expressiveVerticalGroupShape(1, 3).cornersPx())
        assertEquals(listOf(inner, inner, outer, outer), expressiveVerticalGroupShape(2, 3).cornersPx())
    }

    @Test
    fun `Settings 3-card vertical group uses 24dp outer corners and sharp 0dp middle corners`() {
        val outer = ExpressiveGroupTokens.SectionCornerRadius.value
        val topCard = expressiveVerticalGroupShape(0, 3, outerRadius = ExpressiveGroupTokens.SectionCornerRadius, innerRadius = 0.dp)
        val middleCard = expressiveVerticalGroupShape(1, 3, outerRadius = ExpressiveGroupTokens.SectionCornerRadius, innerRadius = 0.dp)
        val bottomCard = expressiveVerticalGroupShape(2, 3, outerRadius = ExpressiveGroupTokens.SectionCornerRadius, innerRadius = 0.dp)

        assertEquals(listOf(outer, outer, 0f, 0f), topCard.cornersPx())
        assertEquals(listOf(0f, 0f, 0f, 0f), middleCard.cornersPx())
        assertEquals(listOf(0f, 0f, outer, outer), bottomCard.cornersPx())
    }

    @Test
    fun `expressiveExpandable shapes flatten seam when expanded and round bottom on last child`() {
        val outer = ExpressiveGroupTokens.OuterCornerRadius.value
        val inner = ExpressiveGroupTokens.InnerCornerRadius.value

        // Expanded first item of 3: top=outer, bottom=0dp (seamless into child shell)
        val expandedFirstHeader = expressiveExpandableHeaderShape(0, 3, isExpandedWithChildren = true)
        assertEquals(listOf(outer, outer, 0f, 0f), expandedFirstHeader.cornersPx())

        // Intermediate child uses RectangleShape
        assertEquals(
            RectangleShape,
            expressiveExpandableChildShellShape(parentIndex = 0, parentCount = 3, isLastChild = false)
        )

        // Last child of first folder closes with inner bottom corners
        val firstFolderFooter = expressiveExpandableChildShellShape(
            parentIndex = 0,
            parentCount = 3,
            isLastChild = true
        ) as RoundedCornerShape
        assertEquals(listOf(0f, 0f, inner, inner), firstFolderFooter.cornersPx())

        // Last child of final folder closes with outer bottom corners
        val lastFolderFooter = expressiveExpandableChildShellShape(
            parentIndex = 2,
            parentCount = 3,
            isLastChild = true
        ) as RoundedCornerShape
        assertEquals(listOf(0f, 0f, outer, outer), lastFolderFooter.cornersPx())
    }

    @Test
    fun `expressiveHorizontalGroupShape assigns leading and trailing outer corners`() {
        val outer = ExpressiveGroupTokens.HorizontalOuterCornerRadius.value
        val inner = ExpressiveGroupTokens.InnerCornerRadius.value

        assertEquals(listOf(outer, outer, outer, outer), expressiveHorizontalGroupShape(0, 1).cornersPx())
        assertEquals(listOf(outer, inner, inner, outer), expressiveHorizontalGroupShape(0, 3).cornersPx())
        assertEquals(listOf(inner, inner, inner, inner), expressiveHorizontalGroupShape(1, 3).cornersPx())
        assertEquals(listOf(inner, outer, outer, inner), expressiveHorizontalGroupShape(2, 3).cornersPx())
    }

    @Test
    fun `SettingsScreen renders grouped Scan Folders and interactive vertical Theme rows`() {
        val folders = listOf(
            ScanFolderEntry(uriString = "content://tree/1", displayName = "Quran", trackCount = 12),
            ScanFolderEntry(uriString = "content://tree/2", displayName = "Lectures", trackCount = 8)
        )
        var latestSelectedTheme = AppThemeSetting.SYSTEM

        composeTestRule.setContent {
            MaterialTheme {
                var currentTheme by remember { mutableStateOf(AppThemeSetting.SYSTEM) }
                SettingsScreen(
                    uiState = PlayerUiState(scanFolders = folders),
                    themeSetting = currentTheme,
                    onSelectThemeSetting = {
                        currentTheme = it
                        latestSelectedTheme = it
                    },
                    onAddScanFolder = {},
                    onRemoveScanFolder = {},
                    onRescanFolders = {},
                    onResetAllDeviceScan = {},
                    onOpenAbout = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Grouped scan folder items render
        composeTestRule.onNodeWithTag("scan_folder_item_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("scan_folder_item_1").assertIsDisplayed()

        // Vertical theme rows render with System initially selected
        composeTestRule.onNodeWithTag("settings_theme_option_system")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsSelected()
        composeTestRule.onNodeWithTag("settings_theme_option_dark")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_theme_option_light")
            .performScrollTo()
            .assertIsDisplayed()

        // Tapping Dark selects Dark theme
        composeTestRule.onNodeWithTag("settings_theme_option_dark")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppThemeSetting.DARK, latestSelectedTheme)
        composeTestRule.onNodeWithTag("settings_theme_option_dark").assertIsSelected()

        // Tapping Light selects Light theme
        composeTestRule.onNodeWithTag("settings_theme_option_light")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppThemeSetting.LIGHT, latestSelectedTheme)
        composeTestRule.onNodeWithTag("settings_theme_option_light").assertIsSelected()
    }
}
