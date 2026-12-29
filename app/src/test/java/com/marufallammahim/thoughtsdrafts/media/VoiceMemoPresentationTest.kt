package com.marufallammahim.thoughtsdrafts.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceMemoPresentationTest {
    @Test fun noiseGateUsesGentleIdleFloor() {
        assertEquals(0.06f, normalizeVoiceLevel(0), 0.0001f)
        assertEquals(0.06f, normalizeVoiceLevel(350), 0.0001f)
    }

    @Test fun normalSpeechProducesVisibleWaveMotion() {
        assertTrue(normalizeVoiceLevel(800) > 0.06f)
        assertTrue(normalizeVoiceLevel(6_000) > normalizeVoiceLevel(800))
    }

    @Test fun levelIsClampedToOne() {
        assertEquals(1f, normalizeVoiceLevel(Int.MAX_VALUE), 0f)
    }

    @Test fun labelsAreFriendlyAndNumberedOnlyWhenNeeded() {
        assertEquals("Voice memo", friendlyVoiceMemoLabel(0, 1))
        assertEquals("Voice memo 1", friendlyVoiceMemoLabel(0, 2))
        assertEquals("Voice memo 2", friendlyVoiceMemoLabel(1, 2))
    }
}
