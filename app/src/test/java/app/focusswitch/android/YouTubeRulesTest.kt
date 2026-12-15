package app.focusswitch.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeRulesTest {
    @Test fun searchTakesPriorityOverTheUnderlyingHomeTab() {
        assertEquals(YouTubeScreen.SEARCH, YouTubeRules.classify(setOf("search_edit_text", "home_feed"), YouTubeScreen.HOME))
    }

    @Test fun searchResultsTakePriorityOverPersistentSearchField() {
        assertEquals(YouTubeScreen.SEARCH_RESULTS,
            YouTubeRules.classify(setOf("search_edit_text", "search_results"), YouTubeScreen.HOME))
    }

    @Test fun normalWatchTakesPriorityOverPersistentHomeTab() {
        assertEquals(YouTubeScreen.WATCH, YouTubeRules.classify(setOf("time_bar"), YouTubeScreen.HOME))
        assertNull(YouTubeRules.restrictionKey(YouTubeScreen.WATCH))
    }

    @Test fun shortsPlayerTakesPriorityOverGenericPlayerControls() {
        assertEquals(YouTubeScreen.SHORTS,
            YouTubeRules.classify(setOf("reel_watch_fragment", "time_bar"), YouTubeScreen.UNKNOWN))
        assertEquals(FocusState.SHORTS, YouTubeRules.restrictionKey(YouTubeScreen.SHORTS))
    }

    @Test fun englishAndSpanishHomeAndExploreAreRecognized() {
        assertEquals(YouTubeScreen.HOME, YouTubeRules.selectedTabs["home"])
        assertEquals(YouTubeScreen.HOME, YouTubeRules.selectedTabs["inicio"])
        assertEquals(YouTubeScreen.EXPLORE, YouTubeRules.selectedTabs["explorar"])
        assertEquals(FocusState.EXPLORE, YouTubeRules.restrictionKey(YouTubeScreen.EXPLORE))
    }

    @Test fun unknownScreensAndUnrecognizedIdsStayAvailable() {
        val screen = YouTubeRules.classify(setOf("new_unknown_id"), YouTubeScreen.UNKNOWN)
        assertEquals(YouTubeScreen.UNKNOWN, screen)
        assertNull(YouTubeRules.restrictionKey(screen))
    }
}
