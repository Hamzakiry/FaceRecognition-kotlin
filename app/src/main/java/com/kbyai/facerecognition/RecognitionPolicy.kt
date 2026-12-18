package com.kbyai.facerecognition

/** Pure decision logic: a similarity score is not a measured accuracy percentage. */
object RecognitionPolicy {
    enum class State { NO_PROFILES, NO_FACE, MULTIPLE_FACES, INVALID_SCORE, NOT_LIVE, UNKNOWN, MATCH }

    fun parseThreshold(value: String?): Float? = value?.trim()?.toFloatOrNull()
        ?.takeIf { it.isFinite() && it in 0f..1f }

    fun thresholdOrDefault(value: String?, fallback: Float): Float =
        parseThreshold(value) ?: fallback

    fun decide(profiles: Int, faces: Int, liveness: Float, similarity: Float,
               liveThreshold: Float, identifyThreshold: Float): State {
        require(liveThreshold.isFinite() && liveThreshold in 0f..1f)
        require(identifyThreshold.isFinite() && identifyThreshold in 0f..1f)
        if (profiles == 0) return State.NO_PROFILES
        if (faces == 0) return State.NO_FACE
        if (faces != 1) return State.MULTIPLE_FACES
        if (!liveness.isFinite() || !similarity.isFinite() || liveness !in 0f..1f || similarity !in 0f..1f)
            return State.INVALID_SCORE
        // Preserve the SDK sample's strict threshold comparison, including equality rejection.
        if (liveness <= liveThreshold) return State.NOT_LIVE
        if (similarity <= identifyThreshold) return State.UNKNOWN
        return State.MATCH
    }
}

/** Require consecutive matching observations; reset on every rejection or session boundary. */
class MatchStabilizer(private val required: Int = 3) {
    init { require(required > 0) }
    private var candidate: String? = null
    private var count = 0
    @Synchronized fun reset() { candidate = null; count = 0 }
    @Synchronized fun observe(name: String?): Boolean {
        if (name == null) { reset(); return false }
        if (candidate == name) count++ else { candidate = name; count = 1 }
        return count >= required
    }
}
