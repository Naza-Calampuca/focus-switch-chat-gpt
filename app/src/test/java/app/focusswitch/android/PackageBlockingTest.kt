package app.focusswitch.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageBlockingTest {
    @Test fun youtubeIsBlockedWithAnExistingSelectionThatOmitsIt() {
        assertTrue(FocusState.blocksPackage("com.google.android.youtube", setOf("com.instagram.android")))
    }

    @Test fun otherAppsFollowTheSavedSelection() {
        val selected = setOf("com.instagram.android")
        assertTrue(FocusState.blocksPackage("com.instagram.android", selected))
        assertFalse(FocusState.blocksPackage("com.android.chrome", selected))
    }
}
