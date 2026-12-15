package app.focusswitch.android

internal enum class YouTubeScreen { HOME, SEARCH, SEARCH_RESULTS, WATCH, SHORTS, EXPLORE, UNKNOWN }

internal object YouTubeRules {
    val searchButtons = setOf("menu_item_search", "search_button", "search_icon")
    val searchFields = setOf("search_edit_text", "search_query", "search_src_text", "search_box")
    val searchResults = setOf("search_results", "search_results_list", "search_results_recycler_view")
    val watch = setOf(
        "watch_fragment", "watch_player", "watch_panel", "watch_player_view",
        "player_control_play_pause_replay_button", "fullscreen_button", "time_bar"
    )
    val shorts = setOf("reel_watch_fragment", "reel_recycler", "reel_player_page",
        "reel_watch_player", "reel_dyn_player_overlay", "shorts_player_view")
    val navigation = setOf("pivot_bar", "pivot_bar_items", "pivot_tab", "bottom_bar", "bottom_navigation")
    val selectedTabs = mapOf(
        "home" to YouTubeScreen.HOME, "inicio" to YouTubeScreen.HOME,
        "shorts" to YouTubeScreen.SHORTS, "explore" to YouTubeScreen.EXPLORE,
        "explorar" to YouTubeScreen.EXPLORE, "trending" to YouTubeScreen.EXPLORE,
        "tendencias" to YouTubeScreen.EXPLORE
    )
    val suggestions = setOf("suggestions_list", "search_suggestions", "search_suggestions_list")
    val explore = setOf("explore_fragment", "trending_fragment", "explore_feed")
    val home = setOf("home_fragment", "home_feed")

    fun classify(ids: Set<String>, selectedTab: YouTubeScreen): YouTubeScreen = when {
        ids.any(suggestions::contains) -> YouTubeScreen.SEARCH
        ids.any(searchResults::contains) -> YouTubeScreen.SEARCH_RESULTS
        ids.any(searchFields::contains) -> YouTubeScreen.SEARCH
        ids.any(shorts::contains) -> YouTubeScreen.SHORTS
        ids.any(watch::contains) -> YouTubeScreen.WATCH
        ids.any(explore::contains) -> YouTubeScreen.EXPLORE
        ids.any(home::contains) -> YouTubeScreen.HOME
        else -> selectedTab
    }

    fun restrictionKey(screen: YouTubeScreen) = when (screen) {
        YouTubeScreen.HOME -> FocusState.HOME
        YouTubeScreen.SHORTS -> FocusState.SHORTS
        YouTubeScreen.EXPLORE -> FocusState.EXPLORE
        else -> null
    }
}
