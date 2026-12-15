package app.focusswitch.android

import android.view.accessibility.AccessibilityNodeInfo
import java.util.Locale

internal class YouTubeInspector {
    data class Result(val screen: YouTubeScreen, val search: AccessibilityNodeInfo?)
    private data class Candidate(val node: AccessibilityNodeInfo, val nav: Boolean, val selected: Boolean)

    fun inspect(root: AccessibilityNodeInfo): Result {
        val pending = ArrayDeque<Candidate>()
        val ids = mutableSetOf<String>()
        var selectedTab = YouTubeScreen.UNKNOWN
        var search: AccessibilityNodeInfo? = null
        pending.add(Candidate(root, false, false))
        var visited = 0
        while (pending.isNotEmpty() && visited++ < 250) {
            val (node, inNavigation, inheritedSelection) = pending.removeFirst()
            if (!node.isVisibleToUser) continue
            val id = node.viewIdResourceName?.substringAfterLast('/').orEmpty()
            if (id.isNotEmpty()) ids.add(id)

            val navigation = inNavigation || id in YouTubeRules.navigation
            val selected = navigation && (node.isSelected || inheritedSelection)
            val isEditable = node.isEditable
            if (!isEditable && selected) {
                val description = node.contentDescription?.toString().orEmpty()
                    .substringBefore(',').trim().lowercase(Locale.ROOT)
                selectedTab = YouTubeRules.selectedTabs[description] ?: selectedTab
            }
            if (!isEditable && search == null) {
                val knownId = id in YouTubeRules.searchButtons
                val namedAction = node.className?.toString() in setOf(
                    "android.widget.ImageButton", "android.widget.Button"
                ) && node.contentDescription?.toString()?.lowercase(Locale.ROOT) in setOf("search", "buscar")
                if (knownId || namedAction) search = clickableAncestor(node)
            }
            for (index in 0 until minOf(node.childCount, 50)) {
                node.getChild(index)?.let { pending.add(Candidate(it, navigation, selected)) }
            }
        }
        return Result(YouTubeRules.classify(ids, selectedTab), search)
    }

    private fun clickableAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var candidate = node
        repeat(4) {
            if (candidate.isClickable && candidate.isEnabled) return candidate
            candidate = candidate.parent ?: return null
        }
        return null
    }
}
