package com.marufallammahim.thoughtsdrafts.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSearchBehaviorTest {
    @Test fun searchStartsHidden() {
        assertFalse(HomeSearchBehavior.isVisible(false, false, ""))
    }

    @Test fun downwardUserPullAtHomeTopRevealsAtThirtyTwoDpThreshold() {
        assertFalse(HomeSearchBehavior.shouldRevealOnPull(false, true, 40f, 32f))
        assertFalse(HomeSearchBehavior.shouldRevealOnPull(true, false, 40f, 32f))
        assertFalse(HomeSearchBehavior.shouldRevealOnPull(true, true, 31.9f, 32f))
        assertTrue(HomeSearchBehavior.shouldRevealOnPull(true, true, 32f, 32f))
    }

    @Test fun upwardDragCollapsesOnlyWhenUnfocusedAndQueryBlank() {
        assertFalse(HomeSearchBehavior.shouldCollapseOnUpwardDrag(13f, true, ""))
        assertFalse(HomeSearchBehavior.shouldCollapseOnUpwardDrag(13f, false, "tag"))
        assertFalse(HomeSearchBehavior.shouldCollapseOnUpwardDrag(11f, false, ""))
        assertTrue(HomeSearchBehavior.shouldCollapseOnUpwardDrag(12f, false, ""))
    }

    @Test fun focusQueryAndTagTapKeepSearchOpen() {
        assertTrue(HomeSearchBehavior.mustStayOpen(true, "", false))
        assertTrue(HomeSearchBehavior.mustStayOpen(false, "draft", false))
        assertTrue(HomeSearchBehavior.mustStayOpen(false, "", true))
        assertTrue(HomeSearchBehavior.isVisible(false, false, "tag"))
    }
}
