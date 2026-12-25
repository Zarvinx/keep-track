package com.zarvinx.keep_track.navigation

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import androidx.test.core.app.ApplicationProvider
import com.zarvinx.keep_track.KeepTrackApplication
import com.zarvinx.keep_track.MainActivity
import com.zarvinx.keep_track.db.room.AppDatabase
import com.zarvinx.keep_track.db.room.AppDatabaseFile
import com.zarvinx.keep_track.ui.AddShowPreviewArgs
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = KeepTrackApplication::class, qualifiers = "en")
class NavigationTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    private val library = object : ExternalResource() {
        private val context get() = ApplicationProvider.getApplicationContext<Context>()

        override fun before() {
            reset()
            val path = AppDatabaseFile.resolveDbPath(context)
            path.parentFile?.mkdirs()
            checkNotNull(javaClass.getResourceAsStream("/databases/room2-v15.db")).use { input ->
                path.outputStream().use { input.copyTo(it) }
            }
        }

        override fun after() = reset()

        private fun reset() {
            AppDatabase.closeInstance()
            context.deleteDatabase(AppDatabaseFile.resolveDbName())
        }
    }

    @get:Rule val rules: RuleChain = RuleChain.outerRule(library).around(ui)

    private fun back() {
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.waitForIdle()
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        ui.waitUntil(5000) { ui.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun librarySearchFiltersAndClearsWithoutLeavingHome() {
        val card = hasContentDescription("Night Ferry")
        waitFor(card)
        ui.onNodeWithContentDescription("Search").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("unrelated")
        ui.waitUntil(5000) { ui.onAllNodes(card).fetchSemanticsNodes().isEmpty() }
        ui.onNode(hasSetTextAction()).performTextClearance()
        waitFor(card)
        back()
        ui.onNodeWithContentDescription("Settings").assertExists()
    }

    @Test
    fun searchDismissesBeforeLeavingLibraryAndSettingsRestores() {
        ui.onNodeWithContentDescription("Search").performClick()
        ui.onNodeWithText("Search shows in library").assertExists()
        back()
        ui.onNodeWithText("Search shows in library").assertDoesNotExist()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Backup and restore").performScrollTo().performClick()
        ui.onNodeWithText("Back up now").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Back up now").assertExists()
        back()
        ui.onNodeWithText("About").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Back").performClick()
        back()
        ui.onNodeWithContentDescription("Add").performClick()
        ui.onNodeWithText("Search for shows...").assertExists()
        ui.onNode(hasSetTextAction()).performTextInput("Night Ferry")
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Night Ferry").assertExists()
        back()
        ui.onNodeWithContentDescription("Settings").assertExists()
    }

    @Test
    fun episodeBackStackKeepsSelectedTabAndDeleteReturnsToLibrary() {
        val card = hasContentDescription("Night Ferry")
        waitFor(card)
        ui.onNode(card).performClick()
        ui.onNodeWithText("Episodes").performClick()
        val season = hasText("Outbound", substring = true)
        waitFor(season)
        ui.onNode(season).performClick()
        val episode = hasText("1 - Episode 1")
        waitFor(episode)
        ui.onNode(episode).performClick()
        val details = hasText("Episode 1 - Episode 1")
        waitFor(details)
        ui.activityRule.scenario.recreate()
        waitFor(details)
        back()
        waitFor(episode)
        back()
        waitFor(season)
        ui.onNodeWithContentDescription("More options").performClick()
        ui.onNodeWithText("Delete show").performClick()
        ui.onNodeWithContentDescription("Settings").assertExists()
        ui.waitUntil(5000) { ui.onAllNodes(card).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun previewRoundTripsThroughSavedStateAndAddReturnsToOriginalRoot() {
        val args = AddShowPreviewArgs(17, "100% / 夜", "ja", "A & B? #1 %20", null)
        val stack = NavBackStack<AppDestination>(AppDestination.Main)
        val search = AppDestination.AddShowSearch("夜")
        stack.push(search)
        stack.push(AppDestination.AddShowPreview(args))
        stack.push(AppDestination.AddShowPreview(args))
        val restored = decodeFromSavedState<NavBackStack<AppDestination>>(encodeToSavedState(stack))
        assertEquals(listOf(AppDestination.Main, search, AppDestination.AddShowPreview(args)), restored.toList())
        restored.pop()
        assertEquals(search, restored.last())
        restored.push(AppDestination.AddShowPreview(args))
        restored.returnToLibrary()
        restored.pop()
        assertEquals(listOf(AppDestination.Main), restored.toList())
    }
}
