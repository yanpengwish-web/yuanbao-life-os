package com.yuanbao.schedule

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appStartsOnDayView() {
        composeRule.onNodeWithText("元宝日程").assertIsDisplayed()
        composeRule.onNodeWithText("日视图").assertIsDisplayed()
    }
}
