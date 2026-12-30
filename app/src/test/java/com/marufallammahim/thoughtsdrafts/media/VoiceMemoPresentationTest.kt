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

}
