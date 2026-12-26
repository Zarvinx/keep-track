package com.zarvinx.keep_track.navigation

import androidx.preference.PreferenceManager
import com.zarvinx.keep_track.settings.colorToHex
import com.zarvinx.keep_track.settings.readInitialAccentColorsMode
import com.zarvinx.keep_track.Preferences
import com.zarvinx.keep_track.ui.theme.readAppearance
import org.robolectric.annotation.GraphicsMode
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import androidx.test.core.app.ApplicationProvider
import com.zarvinx.keep_track.AppMessages
import com.zarvinx.keep_track.R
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
    fun inAppMessageSurvivesNavigationAndIsReplacedByResult() {
        ui.runOnIdle { AppMessages.show(R.string.adding_show, "Night Ferry") }
        val progress = "Adding Night Ferry to library"
        ui.onNodeWithText(progress).assertIsDisplayed()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText(progress).assertIsDisplayed()
        ui.runOnIdle { AppMessages.show(R.string.show_added, "Night Ferry") }
        ui.onNodeWithText("Night Ferry added to library").assertIsDisplayed()
        ui.onNodeWithText(progress).assertDoesNotExist()
        ui.mainClock.advanceTimeBy(5000)
        ui.onNodeWithText("Night Ferry added to library").assertDoesNotExist()
    }

    @Test
    fun newAndRetiredDefaultsFollowWallpaperAndPreserveChosenBackgrounds() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(ui.activity)
        assertEquals(Preferences.BACKGROUND_GRADIENT_NIGHT_MINT, readAppearance(prefs).background.id)
        for (mode in listOf(null, "app", "dynamic", "unknown")) {
            prefs.edit().putString(Preferences.KEY_PREF_ACCENT_COLORS_MODE, mode).apply()
            assertEquals("dynamic", readInitialAccentColorsMode(prefs, true))
            assertEquals("match", readInitialAccentColorsMode(prefs, false))
        }
        prefs.edit().putString(Preferences.KEY_PREF_BACKGROUND_GRADIENT, "mist_blue")
            .putString(Preferences.KEY_PREF_ACCENT_COLORS_MODE, "preset:azure").apply()
        assertEquals("mist_blue", readAppearance(prefs).background.id)
        assertEquals("preset:azure", readAppearance(prefs).accent)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun appIconSelectionSurvivesRecreationAndCanReturnToDefault() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Appearance").performClick()
        val icons = listOf("Solar Flare", "Arctic Blue", "Acid Green", "Vintage Cream",
            "Synthwave", "Retro White", "Rainbow Pride", "Bi Pride", "Trans Pride")
        val context = ui.activity.applicationContext
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        fun assertLauncher(label: String) {
            val activity = context.packageManager.queryIntentActivities(launcher, 0).single().activityInfo
            assertEquals(context.packageName + ".launcher." + label.replace(" ", ""), activity.name)
            assertEquals(MainActivity::class.java.name, activity.targetActivity)
            ui.onNodeWithText(label).assertDoesNotExist()
            ui.onNodeWithContentDescription(label).assertIsSelected()
        }

        assertLauncher(icons.first())
        for (label in icons.drop(1) + icons.first()) {
            ui.onNodeWithContentDescription(label).performScrollTo().performClick()
            if (label == "Bi Pride") ui.activityRule.scenario.recreate()
            assertLauncher(label)
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun appearanceKeepsSelectionsAndCustomEditorDraft() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Appearance").performClick()
        val prefs = PreferenceManager.getDefaultSharedPreferences(ui.activity)
        prefs.edit().putString(com.zarvinx.keep_track.Preferences.KEY_PREF_ACCENT_COLORS_MODE, "custom:#2b1aad").apply()
        ui.onNodeWithContentDescription("Indigo").assertIsSelected()
        ui.onNodeWithText("Dark").performClick()
        ui.onNodeWithContentDescription("Indigo").assertIsSelected()
        ui.onNodeWithContentDescription("Gold").performScrollTo().performClick()
        assertEquals("preset:gold", readAppearance(prefs).accent)
        ui.onNodeWithContentDescription("Night Mint").performScrollTo().performClick()
        ui.onNodeWithText("Complement background").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Dark").assertIsSelected()
        ui.onNodeWithContentDescription("Night Mint").assertIsSelected()
        ui.onNode(hasText("Complement background") and isSelected()).assertExists()
        ui.onNodeWithContentDescription("Custom").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Swap colors").performClick()
        ui.onNodeWithText("Start").performClick()
        ui.onNodeWithText("Solid").performClick()
        ui.onNode(hasSetTextAction()).performTextReplacement("124567")
        ui.onNodeWithText("Save").performClick()
        ui.onNodeWithContentDescription("Custom").assertIsSelected()
        val saved = readAppearance(prefs)
        assertEquals(saved.background.startColor, saved.background.endColor)
        assertEquals("#124567", colorToHex(saved.background.startColor))
        ui.onNodeWithContentDescription("Custom accent").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performTextReplacement("BBDDCC")
        ui.onNodeWithText("Cancel").performClick()
        ui.onNode(hasText("Complement background") and isSelected()).assertExists()
        ui.onNodeWithContentDescription("Custom accent").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).performTextReplacement("122")
        ui.onNodeWithText("Save").assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextReplacement("2B1AAD")
        ui.onNodeWithText("Save").performClick()
        assertEquals("custom:#2b1aad", readAppearance(prefs).accent)
        assertEquals(true, readAppearance(prefs).adjustCustomAccent)
        ui.onNodeWithText("Adjusted for readability").assertDoesNotExist()
        ui.onNodeWithContentDescription("Gold").performScrollTo().performClick()
        ui.onNodeWithContentDescription("Custom accent").performScrollTo().performClick()
        ui.onNode(hasSetTextAction()).assertTextContains("2B1AAD", ignoreCase = true)
        val adjust = ui.onNodeWithText("Adjust for readability")
        adjust.assertIsOn().performClick()
        ui.onNodeWithText("Applied color · #2B1AAD").assertExists()
        ui.onNodeWithText("Save").performClick()
        assertEquals(false, readAppearance(prefs).adjustCustomAccent)
        ui.activityRule.scenario.recreate()
        ui.onNodeWithContentDescription("Custom accent").performScrollTo().performClick()
        adjust.assertIsOff().performClick()
        ui.onNodeWithText("Applied color · #2B1AAD").assertDoesNotExist()
        ui.onNodeWithText("Cancel").performClick()
        assertEquals(false, readAppearance(prefs).adjustCustomAccent)
        back()
        ui.onNodeWithText("Appearance").assertExists()
    }

    @Test
    fun settingsSwitchControlsIntervalAndUnmeteredRows() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Interval").assertIsNotEnabled()
        val refresh = ui.onNodeWithText("Auto-refresh on")
        refresh.performScrollTo().performClick()
        refresh.assertIsOn()
        ui.onNodeWithText("Interval").assertIsEnabled()
        ui.onNodeWithText("Only on unmetered connections").assertIsEnabled()
        refresh.performClick()
        refresh.assertIsOff()
        ui.onNodeWithText("Interval").assertIsNotEnabled()
    }

    @Test
    fun selectedFilterFollowsLibraryAndReopensChecked() {
        ui.onNodeWithContentDescription("Filter shows: Watching").performClick()
        ui.onNodeWithText("All").performClick()
        ui.onNodeWithContentDescription("Filter shows: All").performClick()
        ui.onNode(hasText("All") and isSelected()).assertIsDisplayed()
        ui.onNodeWithText("Watching").performClick()
        ui.onNodeWithContentDescription("Filter shows: Watching").assertExists()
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
        val watched = ui.onAllNodesWithContentDescription("Watched")
        watched.assertCountEquals(2)
        watched[1].assertIsOff().performClick()
        watched[1].assertIsOn()
        ui.onNode(episode).performClick()
        val details = hasText("Season 1  ·  Episode 1")
        waitFor(details)
        ui.onNodeWithText("Episode 1").assertExists()
        val toggle = ui.onNodeWithText("Watched")
        toggle.assertIsOn().performClick()
        ui.waitUntil(5000) { ui.onAllNodes(isOff()).fetchSemanticsNodes().isNotEmpty() }
        toggle.assertIsOff()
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
