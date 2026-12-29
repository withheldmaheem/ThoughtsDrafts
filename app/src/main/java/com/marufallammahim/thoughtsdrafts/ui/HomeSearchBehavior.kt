package com.marufallammahim.thoughtsdrafts.ui

/** Pure Home-only pull-to-reveal search state rules, measured in input pixels. */
object HomeSearchBehavior {
    fun isVisible(searchRevealed: Boolean, searchFocused: Boolean, query: String): Boolean =
        searchRevealed || searchFocused || query.isNotBlank()

    fun shouldRevealOnPull(
        isUserInput: Boolean,
        homeListAtTop: Boolean,
        accumulatedPullPx: Float,
        thresholdPx: Float
    ): Boolean = isUserInput && homeListAtTop && accumulatedPullPx >= thresholdPx

    fun shouldCollapseOnUpwardDrag(
        accumulatedUpwardPx: Float,
        searchFocused: Boolean,
        query: String,
        thresholdPx: Float = 12f
    ): Boolean = accumulatedUpwardPx >= thresholdPx && !searchFocused && query.isBlank()

    fun mustStayOpen(searchFocused: Boolean, query: String, tagTapped: Boolean): Boolean =
        searchFocused || query.isNotBlank() || tagTapped
}
