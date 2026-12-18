package com.kbyai.facerecognition

import org.junit.Assert.*
import org.junit.Test

class RecognitionPolicyTest {
    @Test fun invalidThresholdsCannotDisableDecisions() {
        listOf(null, "", "NaN", "Infinity", "-0.1", "1.01", "text").forEach {
            assertNull(RecognitionPolicy.parseThreshold(it))
            assertEquals(.8f, RecognitionPolicy.thresholdOrDefault(it, .8f))
        }
        assertEquals(.5f, RecognitionPolicy.parseThreshold(" 0.5 "))
        assertEquals(0f, RecognitionPolicy.parseThreshold("0"))
        assertEquals(1f, RecognitionPolicy.parseThreshold("1"))
    }
    @Test fun emptyAndAmbiguousInputsNeverMatch() {
        assertEquals(RecognitionPolicy.State.NO_PROFILES, decide(profiles=0))
        assertEquals(RecognitionPolicy.State.NO_FACE, decide(faces=0))
        assertEquals(RecognitionPolicy.State.MULTIPLE_FACES, decide(faces=2))
        assertEquals(RecognitionPolicy.State.INVALID_SCORE, decide(live=Float.NaN))
        assertEquals(RecognitionPolicy.State.INVALID_SCORE, decide(score=Float.POSITIVE_INFINITY))
    }
    @Test fun bothScoresMustStrictlyExceedTheirThresholds() {
        assertEquals(RecognitionPolicy.State.NOT_LIVE, decide(live=.7f))
        assertEquals(RecognitionPolicy.State.UNKNOWN, decide(score=.8f))
        assertEquals(RecognitionPolicy.State.MATCH, decide())
    }
    @Test fun observationsMustBeConsecutiveAndFromSameCandidate() {
        val stability = MatchStabilizer(3)
        assertFalse(stability.observe("A")); assertFalse(stability.observe("A"))
        assertFalse(stability.observe("B")); assertFalse(stability.observe("B"))
        assertTrue(stability.observe("B")); stability.reset()
        assertFalse(stability.observe("B")); assertFalse(stability.observe(null))
        assertFalse(stability.observe("B"))
    }
    private fun decide(profiles: Int=1, faces: Int=1, live: Float=.9f, score: Float=.9f) =
        RecognitionPolicy.decide(profiles,faces,live,score,.7f,.8f)
}
