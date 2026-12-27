package com.marufallammahim.thoughtsdrafts.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marufallammahim.thoughtsdrafts.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThoughtsDraftsNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun allFiveTabsNavigateToTheirContent() {
        compose.onNodeWithText("Home").assertIsDisplayed()
        compose.onNodeWithText("To-Do").performClick()
        compose.onNodeWithText("Task title").assertIsDisplayed()
        compose.onNodeWithText("Create").performClick()
        compose.onNodeWithText("Write your thought…").assertIsDisplayed()
        compose.onNodeWithText("Project").performClick()
        compose.onNodeWithText("Project name").assertIsDisplayed()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Appearance").assertIsDisplayed()
        compose.onNodeWithText("Home").performClick()
        compose.onNodeWithText("Search notes...").assertIsDisplayed()
    }
}
