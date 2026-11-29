package com.example.model

enum class FacialConfigMode(val label: String, val description: String) {
    FULL_CONTOUR_133("Full Contour (133pt)", "All face oval, eye, brow, nose & lip points"),
    SIGN_NONMANUAL_MARKERS("Sign Non-Manuals", "Eyebrow raise, head tilt & mouth morpheme markers"),
    EYEBROW_EYE_EXPRESS("Brows & Gaze", "Upper facial expression & blink telemetry"),
    LIP_SPEECH_ARTICULATION("Lip Articulation", "Upper/lower lip contour kinematics"),
    HEAD_POSE_VECTOR("Head Pose Vector", "Pitch/Yaw/Roll nose-tip cursor mocap")
}

enum class PatternCategory(val label: String) {
    SIGN_LANGUAGE("Sign Language"),
    HANDWRITING("Handwriting"),
    MACRO_GESTURE("Auto-Macro")
}

data class FacialPoint2D(
    val x: Float,
    val y: Float
)

data class FacialContourGroup(
    val name: String,
    val points: List<FacialPoint2D>
)

data class FacialMocapFrame(
    val faceDetected: Boolean = false,
    val trackingId: Int? = null,
    val pitchDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val smileProb: Float = 0f,
    val leftEyeOpenProb: Float = 1f,
    val rightEyeOpenProb: Float = 1f,
    val noseAnchorNorm: FacialPoint2D = FacialPoint2D(0.5f, 0.5f),
    val contours: List<FacialContourGroup> = emptyList(),
    val landmarks: List<Pair<String, FacialPoint2D>> = emptyList(),
    val nonManualMarker: String = "NEUTRAL",
    val totalPointCount: Int = 0,
    val timestampMs: Long = 0L
)

data class TracePoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

data class LearnedPatternPrototype(
    val id: String,
    val label: String,
    val category: PatternCategory,
    val boundMacroCommand: String,
    val normalizedPoints: List<Pair<Float, Float>>,
    val sampleCount: Int = 1,
    val adaptiveWeight: Float = 0.28f
)

data class PatternRecognitionEvent(
    val id: String,
    val matchedLabel: String,
    val category: PatternCategory,
    val similarityScore: Float,
    val autoMacroExecuted: Boolean,
    val exceptedBecauseDisplayed: Boolean,
    val boundCommand: String,
    val timestamp: String
)

data class KoopmanMetricsSnapshot(
    val sampleWindowSize: Int = 0,
    val forwardPredictionError: Double = 0.0,
    val backwardInverseResidual: Double = 0.0,
    val recoveredThetaRad: String = "0.0000",
    val recoveredPhiRad: String = "0.0000",
    val lorentzBeta: String = "0.0000",
    val manifoldTopology: String = "TORUS",
    val provenanceVerified: Boolean = true
)
