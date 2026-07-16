package com.yuanbao.life

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartsOnWeightView() {
        composeRule.onNodeWithText("元宝生活").assertIsDisplayed()
        composeRule.onNodeWithText("体重").assertIsDisplayed()
    }
}
