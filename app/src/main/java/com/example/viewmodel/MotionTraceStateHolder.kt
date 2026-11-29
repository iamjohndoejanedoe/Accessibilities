package com.example.viewmodel

import android.content.Context
import com.example.engine.DynamicLearningEngine
import com.example.engine.HarlequinesInverseEngine
import com.example.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MotionTraceUiState(
    val activeStroke: List<TracePoint> = emptyList(),
    val completedStrokes: List<List<TracePoint>> = emptyList(),
    val autoTraceEnabled: Boolean = true,
    val isReferenceDisplayed: Boolean = false,
    val cameraEnabled: Boolean = false,
    val isFrontCamera: Boolean = true,
    val facialConfigMode: FacialConfigMode = FacialConfigMode.FULL_CONTOUR_133,
    val linkFaceCursorToTrace: Boolean = false,
    val facialFrame: FacialMocapFrame = FacialMocapFrame(),
    val prototypes: List<LearnedPatternPrototype> = DynamicLearningEngine.defaultPrototypes(),
    val lastMatch: PatternRecognitionEvent? = null,
    val recognitionHistory: List<PatternRecognitionEvent> = emptyList(),
    val manifoldTopology: HarlequinesInverseEngine.ManifoldTopology = HarlequinesInverseEngine.ManifoldTopology.TORUS,
    val phiExternal: Float = 0.25f,
    val hScale: Float = 1.15f,
    val lorentzGamma: Float = 1.25f,
    val rsParityBytes: Int = 8,
    val koopmanMetrics: KoopmanMetricsSnapshot = KoopmanMetricsSnapshot(),
    val inverseDisplay: HarlequinesInverseEngine.InverseDeconstructionDisplay =
        HarlequinesInverseEngine.InverseTelemetryPipeline.runFullDeconstruction(
            pos = Triple(0.82, 0.28, 0.56),
            vel = Triple(0.14, -0.05, 0.09),
            acc = Triple(0.02, 0.01, -0.01),
            gamma = 1.25,
            dt = 0.016,
            topology = HarlequinesInverseEngine.ManifoldTopology.TORUS,
            phiExternal = 0.25,
            hScale = 1.15,
            rsParityBytes = 8,
            kInvMatrix = null
        )
)

class MotionTraceController(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val onAutoMacroTriggered: (macroCommand: String, label: String) -> Unit,
    private val onAnnounce: (String) -> Unit
) {
    private val _state = MutableStateFlow(MotionTraceUiState())
    val state: StateFlow<MotionTraceUiState> = _state.asStateFlow()

    private val trajectory3DWindow = ArrayDeque<Triple<Double, Double, Double>>(24)
    private var lastAutoTraceMs = 0L

    init {
        scope.launch {
            val saved = DynamicLearningEngine.loadPrototypes(appContext)
            _state.update { it.copy(prototypes = saved) }
        }
    }

    fun startStroke(x: Float, y: Float) {
        val pt = TracePoint(x, y, System.currentTimeMillis())
        _state.update { it.copy(activeStroke = listOf(pt)) }
        push3DSample(x.toDouble() * 2.0 - 1.0, y.toDouble() * 2.0 - 1.0, 0.15)
    }

    fun appendStrokePoint(x: Float, y: Float) {
        val now = System.currentTimeMillis()
        val pt = TracePoint(x, y, now)
        _state.update { cur -> cur.copy(activeStroke = cur.activeStroke + pt) }
        push3DSample(x.toDouble() * 2.0 - 1.0, y.toDouble() * 2.0 - 1.0, (_state.value.facialFrame.yawDeg / 45.0))
    }

    fun endStroke(externalDisplayActive: Boolean) {
        val stroke = _state.value.activeStroke
        if (stroke.size < 4) {
            _state.update { it.copy(activeStroke = emptyList()) }
            return
        }
        _state.update {
            it.copy(
                activeStroke = emptyList(),
                completedStrokes = (it.completedStrokes + listOf(stroke)).takeLast(12)
            )
        }
        evaluateAndAutoTrace(stroke, externalDisplayActive)
    }

    fun clearTrace() {
        _state.update { it.copy(activeStroke = emptyList(), completedStrokes = emptyList(), lastMatch = null) }
        onAnnounce("Cleared handwriting and sign motion canvas.")
    }

    fun toggleAutoTrace() { _state.update { it.copy(autoTraceEnabled = !it.autoTraceEnabled) } }

    fun toggleReferenceDisplayed() {
        _state.update { it.copy(isReferenceDisplayed = !it.isReferenceDisplayed) }
        val active = _state.value.isReferenceDisplayed
        onAnnounce(if (active) "Sign reference displayed. Auto-macro execution excepted." else "Sign reference hidden. Auto-macro execution armed.")
    }

    fun setCameraEnabled(enabled: Boolean) { _state.update { it.copy(cameraEnabled = enabled) } }
    fun flipCameraLens() { _state.update { it.copy(isFrontCamera = !it.isFrontCamera) } }
    fun setFacialConfigMode(mode: FacialConfigMode) { _state.update { it.copy(facialConfigMode = mode) } }
    fun toggleLinkFaceCursorToTrace() { _state.update { it.copy(linkFaceCursorToTrace = !it.linkFaceCursorToTrace) } }

    fun setManifoldTopology(topology: HarlequinesInverseEngine.ManifoldTopology) {
        _state.update { it.copy(manifoldTopology = topology) }
        recomputeAllInverseStages()
    }

    fun updateInverseParams(phiExternal: Float, hScale: Float, gamma: Float, rsParityBytes: Int) {
        _state.update {
            it.copy(
                phiExternal = phiExternal,
                hScale = hScale.coerceAtLeast(0.1f),
                lorentzGamma = gamma.coerceAtLeast(1.0f),
                rsParityBytes = rsParityBytes.coerceIn(2, 32)
            )
        }
        recomputeAllInverseStages()
    }

    fun runManualInverseDeconstruction() {
        if (trajectory3DWindow.isEmpty()) {
            push3DSample(0.82, 0.28, 0.56)
        } else {
            recomputeAllInverseStages()
        }
    }

    fun onFacialFrame(frame: FacialMocapFrame, externalDisplayActive: Boolean) {
        _state.update { it.copy(facialFrame = frame) }
        if (!frame.faceDetected) return

        val nx = frame.noseAnchorNorm.x.toDouble() * 2.0 - 1.0
        val ny = frame.noseAnchorNorm.y.toDouble() * 2.0 - 1.0
        val nz = (frame.yawDeg / 45.0).toDouble()
        push3DSample(nx, ny, nz)

        if (_state.value.linkFaceCursorToTrace) {
            val now = System.currentTimeMillis()
            val pt = TracePoint(frame.noseAnchorNorm.x, frame.noseAnchorNorm.y, now)
            _state.update { cur -> cur.copy(activeStroke = (cur.activeStroke + pt).takeLast(48)) }
            if (_state.value.activeStroke.size >= 36 && now - lastAutoTraceMs > 2800L) {
                lastAutoTraceMs = now
                val snapshot = _state.value.activeStroke
                evaluateAndAutoTrace(snapshot, externalDisplayActive)
                _state.update {
                    it.copy(
                        activeStroke = emptyList(),
                        completedStrokes = (it.completedStrokes + listOf(snapshot)).takeLast(8)
                    )
                }
            }
        }
    }

    fun teachLastStroke(label: String, category: PatternCategory, boundMacroCommand: String) {
        val targetStroke = _state.value.activeStroke.takeIf { it.size >= 4 }
            ?: _state.value.completedStrokes.lastOrNull()
            ?: return
        val updated = DynamicLearningEngine.adaptOrCreatePrototype(
            existing = _state.value.prototypes,
            label = label,
            category = category,
            rawPoints = targetStroke,
            boundMacroCommand = boundMacroCommand
        )
        _state.update { it.copy(prototypes = updated) }
        scope.launch { DynamicLearningEngine.savePrototypes(appContext, updated) }
        onAnnounce("Learned dynamic pattern ${label.uppercase()} bound to $boundMacroCommand.")
    }

    private fun evaluateAndAutoTrace(stroke: List<TracePoint>, externalDisplayActive: Boolean) {
        val match = DynamicLearningEngine.classifyTrajectory(stroke, _state.value.prototypes) ?: return
        val (proto, similarity) = match
        val cur = _state.value
        val displayExcepted = cur.isReferenceDisplayed || externalDisplayActive
        val shouldExecute = cur.autoTraceEnabled && !displayExcepted && similarity >= 0.44f

        if (similarity >= 0.70f) {
            val adapted = DynamicLearningEngine.adaptOrCreatePrototype(
                existing = cur.prototypes,
                label = proto.label,
                category = proto.category,
                rawPoints = stroke,
                boundMacroCommand = proto.boundMacroCommand
            )
            _state.update { it.copy(prototypes = adapted) }
            scope.launch { DynamicLearningEngine.savePrototypes(appContext, adapted) }
        }

        val event = PatternRecognitionEvent(
            id = "pat_${System.currentTimeMillis()}",
            matchedLabel = proto.label,
            category = proto.category,
            similarityScore = similarity,
            autoMacroExecuted = shouldExecute,
            exceptedBecauseDisplayed = cur.autoTraceEnabled && displayExcepted,
            boundCommand = proto.boundMacroCommand,
            timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        )
        _state.update { it.copy(lastMatch = event, recognitionHistory = (listOf(event) + it.recognitionHistory).take(20)) }
        if (shouldExecute) onAutoMacroTriggered(proto.boundMacroCommand, proto.label)
    }

    private fun push3DSample(x: Double, y: Double, z: Double) {
        if (trajectory3DWindow.size >= 20) trajectory3DWindow.removeFirst()
        trajectory3DWindow.addLast(Triple(x, y, z))
        recomputeAllInverseStages()
    }

    private fun recomputeAllInverseStages() {
        val st = _state.value
        val window = trajectory3DWindow.toList()
        val km = DynamicLearningEngine.updateKoopmanAndInverseTelemetry(window, st.manifoldTopology)

        var kInvMat: Array<DoubleArray>? = null
        if (window.size >= 6) {
            val m = window.size - 1
            val xMat = Array(3) { DoubleArray(m) }
            val yMat = Array(3) { DoubleArray(m) }
            for (t in 0 until m) {
                xMat[0][t] = window[t].first; xMat[1][t] = window[t].second; xMat[2][t] = window[t].third
                yMat[0][t] = window[t + 1].first; yMat[1][t] = window[t + 1].second; yMat[2][t] = window[t + 1].third
            }
            val xt = HarlequinesInverseEngine.InverseKoopmanEstimator.transpose(xMat)
            val xxt = HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(xMat, xt)
            for (i in 0..2) xxt[i][i] += 0.02
            val kMat = HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(
                HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(yMat, xt),
                HarlequinesInverseEngine.InverseKoopmanEstimator.invertSquareMatrix(xxt)
            )
            kInvMat = HarlequinesInverseEngine.InverseKoopmanEstimator.computeInverseOperator(kMat, ridgeLambda = 1e-3)
        }

        val latest = window.lastOrNull() ?: Triple(0.82, 0.28, 0.56)
        val prev = window.getOrNull(window.lastIndex - 1) ?: Triple(0.75, 0.25, 0.52)
        val prev2 = window.getOrNull(window.lastIndex - 2) ?: Triple(0.70, 0.23, 0.49)
        val dt = 0.016
        val vel = Triple((latest.first - prev.first) / dt, (latest.second - prev.second) / dt, (latest.third - prev.third) / dt)
        val prevVel = Triple((prev.first - prev2.first) / dt, (prev.second - prev2.second) / dt, (prev.third - prev2.third) / dt)
        val acc = Triple((vel.first - prevVel.first) / dt, (vel.second - prevVel.second) / dt, (vel.third - prevVel.third) / dt)

        val display = HarlequinesInverseEngine.InverseTelemetryPipeline.runFullDeconstruction(
            pos = latest,
            vel = vel,
            acc = acc,
            gamma = st.lorentzGamma.toDouble(),
            dt = dt,
            topology = st.manifoldTopology,
            phiExternal = st.phiExternal.toDouble(),
            hScale = st.hScale.toDouble(),
            rsParityBytes = st.rsParityBytes,
            kInvMatrix = kInvMat
        )

        _state.update { it.copy(koopmanMetrics = km, inverseDisplay = display) }
    }
}
