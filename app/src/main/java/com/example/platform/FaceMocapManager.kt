package com.example.platform

import android.annotation.SuppressLint
import androidx.camera.core.ImageProxy
import com.example.model.FacialConfigMode
import com.example.model.FacialContourGroup
import com.example.model.FacialMocapFrame
import com.example.model.FacialPoint2D
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark

class FaceMocapAnalyzer(
    private val isFrontCamera: () -> Boolean,
    private val getConfigMode: () -> FacialConfigMode,
    private val onFrame: (FacialMocapFrame) -> Unit
) {
    private val detector: FaceDetector by lazy {
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .enableTracking()
            .build()
        FaceDetection.getClient(options)
    }

    @SuppressLint("UnsafeOptInUsageError")
    fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val rotation = imageProxy.imageInfo.rotationDegrees
        val rotatedW = if (rotation == 90 || rotation == 270) imageProxy.height.toFloat() else imageProxy.width.toFloat()
        val rotatedH = if (rotation == 90 || rotation == 270) imageProxy.width.toFloat() else imageProxy.height.toFloat()
        val front = isFrontCamera()
        val mode = getConfigMode()

        val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                val face = faces.firstOrNull()
                if (face == null) {
                    onFrame(
                        FacialMocapFrame(
                            faceDetected = false,
                            timestampMs = System.currentTimeMillis()
                        )
                    )
                    return@addOnSuccessListener
                }

                fun normPoint(px: Float, py: Float): FacialPoint2D {
                    val nx = (px / rotatedW).coerceIn(0f, 1f)
                    val ny = (py / rotatedH).coerceIn(0f, 1f)
                    return FacialPoint2D(
                        x = if (front) 1f - nx else nx,
                        y = ny
                    )
                }

                val allowedContourTypes = when (mode) {
                    FacialConfigMode.FULL_CONTOUR_133 -> listOf(
                        FaceContour.FACE to "FACE_OVAL",
                        FaceContour.LEFT_EYEBROW_TOP to "L_BROW_TOP",
                        FaceContour.RIGHT_EYEBROW_TOP to "R_BROW_TOP",
                        FaceContour.LEFT_EYE to "L_EYE",
                        FaceContour.RIGHT_EYE to "R_EYE",
                        FaceContour.NOSE_BRIDGE to "NOSE_BRIDGE",
                        FaceContour.NOSE_BOTTOM to "NOSE_BOTTOM",
                        FaceContour.UPPER_LIP_TOP to "U_LIP_TOP",
                        FaceContour.LOWER_LIP_BOTTOM to "L_LIP_BOT"
                    )
                    FacialConfigMode.SIGN_NONMANUAL_MARKERS -> listOf(
                        FaceContour.LEFT_EYEBROW_TOP to "L_BROW_TOP",
                        FaceContour.RIGHT_EYEBROW_TOP to "R_BROW_TOP",
                        FaceContour.UPPER_LIP_TOP to "U_LIP_TOP",
                        FaceContour.LOWER_LIP_BOTTOM to "L_LIP_BOT",
                        FaceContour.FACE to "JAW_TILT"
                    )
                    FacialConfigMode.EYEBROW_EYE_EXPRESS -> listOf(
                        FaceContour.LEFT_EYEBROW_TOP to "L_BROW_TOP",
                        FaceContour.LEFT_EYEBROW_BOTTOM to "L_BROW_BOT",
                        FaceContour.RIGHT_EYEBROW_TOP to "R_BROW_TOP",
                        FaceContour.RIGHT_EYEBROW_BOTTOM to "R_BROW_BOT",
                        FaceContour.LEFT_EYE to "L_EYE",
                        FaceContour.RIGHT_EYE to "R_EYE"
                    )
                    FacialConfigMode.LIP_SPEECH_ARTICULATION -> listOf(
                        FaceContour.UPPER_LIP_TOP to "U_LIP_TOP",
                        FaceContour.UPPER_LIP_BOTTOM to "U_LIP_BOT",
                        FaceContour.LOWER_LIP_TOP to "L_LIP_TOP",
                        FaceContour.LOWER_LIP_BOTTOM to "L_LIP_BOT"
                    )
                    FacialConfigMode.HEAD_POSE_VECTOR -> listOf(
                        FaceContour.NOSE_BRIDGE to "NOSE_BRIDGE",
                        FaceContour.NOSE_BOTTOM to "NOSE_BOTTOM"
                    )
                }

                val contourGroups = allowedContourTypes.mapNotNull { (type, label) ->
                    val contour = face.getContour(type) ?: return@mapNotNull null
                    val pts = contour.points.map { normPoint(it.x, it.y) }
                    FacialContourGroup(label, pts)
                }

                val landmarkSpecs = listOf(
                    FaceLandmark.NOSE_BASE to "NOSE_BASE",
                    FaceLandmark.LEFT_EYE to "L_EYE",
                    FaceLandmark.RIGHT_EYE to "R_EYE",
                    FaceLandmark.MOUTH_LEFT to "MOUTH_L",
                    FaceLandmark.MOUTH_RIGHT to "MOUTH_R",
                    FaceLandmark.MOUTH_BOTTOM to "MOUTH_B",
                    FaceLandmark.LEFT_CHEEK to "L_CHEEK",
                    FaceLandmark.RIGHT_CHEEK to "R_CHEEK"
                )
                val landmarks = landmarkSpecs.mapNotNull { (type, label) ->
                    val lm = face.getLandmark(type) ?: return@mapNotNull null
                    label to normPoint(lm.position.x, lm.position.y)
                }

                val noseAnchor = landmarks.firstOrNull { it.first == "NOSE_BASE" }?.second
                    ?: normPoint(face.boundingBox.centerX().toFloat(), face.boundingBox.centerY().toFloat())

                val smile = face.smilingProbability ?: 0f
                val leftOpen = face.leftEyeOpenProbability ?: 1f
                val rightOpen = face.rightEyeOpenProbability ?: 1f
                val pitch = face.headEulerAngleX
                val yaw = if (front) -face.headEulerAngleY else face.headEulerAngleY
                val roll = face.headEulerAngleZ

                val marker = when {
                    pitch > 12f -> "HEAD_NOD_AFFIRM"
                    pitch < -12f -> "BROW_QUESTION_UP"
                    yaw > 16f || yaw < -16f -> "HEAD_TURN_NEGATE"
                    leftOpen < 0.25f && rightOpen < 0.25f -> "EYES_BLINK_LATCH"
                    smile > 0.65f -> "SMILE_MORPHEME"
                    else -> "NEUTRAL_TRACKING"
                }

                val totalPts = contourGroups.sumOf { it.points.size } + landmarks.size
                onFrame(
                    FacialMocapFrame(
                        faceDetected = true,
                        trackingId = face.trackingId,
                        pitchDeg = pitch,
                        yawDeg = yaw,
                        rollDeg = roll,
                        smileProb = smile,
                        leftEyeOpenProb = leftOpen,
                        rightEyeOpenProb = rightOpen,
                        noseAnchorNorm = noseAnchor,
                        contours = contourGroups,
                        landmarks = landmarks,
                        nonManualMarker = marker,
                        totalPointCount = totalPts,
                        timestampMs = System.currentTimeMillis()
                    )
                )
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    fun close() {
        runCatching { detector.close() }
    }
}
