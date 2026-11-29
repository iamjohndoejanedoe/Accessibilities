package com.example.engine

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.KoopmanMetricsSnapshot
import com.example.model.LearnedPatternPrototype
import com.example.model.PatternCategory
import com.example.model.TracePoint
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val Context.learningDataStore: DataStore<Preferences> by preferencesDataStore(name = "dynamic_learning_store")

object DynamicLearningEngine {

    private val KEY_PROTOTYPES = stringPreferencesKey("learned_prototypes_v1")
    private const val RESAMPLE_N = 32

    fun defaultPrototypes(): List<LearnedPatternPrototype> = listOf(
        // Sign Language macro trajectories
        LearnedPatternPrototype(
            id = "proto_sign_hello",
            label = "SIGN:HELLO",
            category = PatternCategory.SIGN_LANGUAGE,
            boundMacroCommand = "@scanpath",
            normalizedPoints = sampleWavePattern(cycles = 1.5f),
            sampleCount = 3
        ),
        LearnedPatternPrototype(
            id = "proto_sign_yes",
            label = "SIGN:YES",
            category = PatternCategory.SIGN_LANGUAGE,
            boundMacroCommand = "@syncsolve",
            normalizedPoints = sampleVerticalNodPattern(),
            sampleCount = 3
        ),
        LearnedPatternPrototype(
            id = "proto_sign_no",
            label = "SIGN:NO",
            category = PatternCategory.SIGN_LANGUAGE,
            boundMacroCommand = "clear",
            normalizedPoints = sampleHorizontalShakePattern(),
            sampleCount = 3
        ),
        LearnedPatternPrototype(
            id = "proto_sign_help",
            label = "SIGN:HELP",
            category = PatternCategory.SIGN_LANGUAGE,
            boundMacroCommand = "@julesaudit",
            normalizedPoints = sampleUpwardLiftPattern(),
            sampleCount = 3
        ),
        // Macro movement geometry patterns
        LearnedPatternPrototype(
            id = "proto_macro_infinity",
            label = "MACRO:INFINITY",
            category = PatternCategory.MACRO_GESTURE,
            boundMacroCommand = "@syncsolve",
            normalizedPoints = sampleLemniscatePattern(),
            sampleCount = 4
        ),
        LearnedPatternPrototype(
            id = "proto_macro_circle",
            label = "MACRO:ORBIT",
            category = PatternCategory.MACRO_GESTURE,
            boundMacroCommand = "status",
            normalizedPoints = sampleCirclePattern(),
            sampleCount = 4
        ),
        // Handwriting glyphs
        LearnedPatternPrototype(
            id = "proto_hw_v",
            label = "GLYPH:V / CHECK",
            category = PatternCategory.HANDWRITING,
            boundMacroCommand = "@repoverify",
            normalizedPoints = sampleCheckVPattern(),
            sampleCount = 3
        ),
        LearnedPatternPrototype(
            id = "proto_hw_s",
            label = "GLYPH:S",
            category = PatternCategory.HANDWRITING,
            boundMacroCommand = "solve 0x388608",
            normalizedPoints = sampleSLetterPattern(),
            sampleCount = 3
        )
    )

    fun normalizeTrajectory(rawPoints: List<TracePoint>): List<Pair<Float, Float>> {
        if (rawPoints.size < 2) return emptyList()
        val pts = rawPoints.map { it.x to it.y }
        val resampled = resamplePath(pts, RESAMPLE_N)
        val cx = resampled.map { it.first }.average().toFloat()
        val cy = resampled.map { it.second }.average().toFloat()
        val centered = resampled.map { (it.first - cx) to (it.second - cy) }
        val maxSpan = centered.maxOfOrNull { hypot(it.first.toDouble(), it.second.toDouble()).toFloat() }
            ?.coerceAtLeast(1e-3f) ?: 1f
        return centered.map { (it.first / maxSpan) to (it.second / maxSpan) }
    }

    fun classifyTrajectory(
        rawPoints: List<TracePoint>,
        prototypes: List<LearnedPatternPrototype>
    ): Pair<LearnedPatternPrototype, Float>? {
        val norm = normalizeTrajectory(rawPoints)
        if (norm.size < 4 || prototypes.isEmpty()) return null

        var bestProto: LearnedPatternPrototype? = null
        var bestDist = Float.MAX_VALUE
        for (proto in prototypes) {
            if (proto.normalizedPoints.size != norm.size) continue
            val d = dtwDistance(norm, proto.normalizedPoints)
            if (d < bestDist) {
                bestDist = d
                bestProto = proto
            }
        }
        val matched = bestProto ?: return null
        val similarity = (1f / (1f + bestDist * 1.35f)).coerceIn(0f, 1f)
        return matched to similarity
    }

    /**
     * Online Dynamic Learning Algorithm (Adaptive Exponential Moving Average + Prototype Creation):
     * Blends newly demonstrated handwriting/sign trajectories into the nearest matching class
     * centroid or creates a new prototype class, updating sample weights dynamically.
     */
    fun adaptOrCreatePrototype(
        existing: List<LearnedPatternPrototype>,
        label: String,
        category: PatternCategory,
        rawPoints: List<TracePoint>,
        boundMacroCommand: String
    ): List<LearnedPatternPrototype> {
        val norm = normalizeTrajectory(rawPoints)
        if (norm.size < 4) return existing
        val cleanLabel = label.trim().uppercase()
        val idx = existing.indexOfFirst { it.label.equals(cleanLabel, ignoreCase = true) }
        return if (idx >= 0) {
            val target = existing[idx]
            val eta = (1f / (target.sampleCount + 1).toFloat()).coerceIn(0.12f, 0.45f)
            val blended = target.normalizedPoints.zip(norm).map { (oldP, newP) ->
                val bx = oldP.first * (1f - eta) + newP.first * eta
                val by = oldP.second * (1f - eta) + newP.second * eta
                bx to by
            }
            existing.toMutableList().apply {
                this[idx] = target.copy(
                    normalizedPoints = blended,
                    sampleCount = target.sampleCount + 1,
                    boundMacroCommand = boundMacroCommand.ifBlank { target.boundMacroCommand },
                    adaptiveWeight = eta
                )
            }
        } else {
            existing + LearnedPatternPrototype(
                id = "proto_user_${System.currentTimeMillis()}",
                label = cleanLabel,
                category = category,
                boundMacroCommand = boundMacroCommand.ifBlank { "status" },
                normalizedPoints = norm,
                sampleCount = 1,
                adaptiveWeight = 0.5f
            )
        }
    }

    /**
     * Online Koopman Spectral Operator Learning + Harlequines Inverse Evaluation:
     * Fits transition matrix K on sliding 3D state vectors (x, y, z), computes Moore-Penrose
     * pseudoinverse K^+ via HarlequinesInverseEngine, measures forward & backward residuals,
     * and recovers manifold phase parameters (theta, phi) + Lorentz beta.
     */
    fun updateKoopmanAndInverseTelemetry(
        trajectory3D: List<Triple<Double, Double, Double>>,
        topology: HarlequinesInverseEngine.ManifoldTopology
    ): KoopmanMetricsSnapshot {
        if (trajectory3D.size < 6) {
            return KoopmanMetricsSnapshot(
                sampleWindowSize = trajectory3D.size,
                manifoldTopology = topology.name
            )
        }

        val m = trajectory3D.size - 1
        val xMat = Array(3) { DoubleArray(m) }
        val yMat = Array(3) { DoubleArray(m) }
        for (t in 0 until m) {
            val cur = trajectory3D[t]
            val nxt = trajectory3D[t + 1]
            xMat[0][t] = cur.first
            xMat[1][t] = cur.second
            xMat[2][t] = cur.third
            yMat[0][t] = nxt.first
            yMat[1][t] = nxt.second
            yMat[2][t] = nxt.third
        }

        // Ridge-regularized Koopman fit: K = (Y * X^T) * (X * X^T + lambda*I)^-1
        val xt = HarlequinesInverseEngine.InverseKoopmanEstimator.transpose(xMat)
        val xxt = HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(xMat, xt)
        for (i in 0..2) xxt[i][i] += 0.02
        val xxtInv = HarlequinesInverseEngine.InverseKoopmanEstimator.invertSquareMatrix(xxt)
        val yxt = HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(yMat, xt)
        val kMat = HarlequinesInverseEngine.InverseKoopmanEstimator.matmul(yxt, xxtInv)

        // Compute pseudoinverse K^+ and evaluate forward & backward reconstruction error
        val kInv = HarlequinesInverseEngine.InverseKoopmanEstimator.computeInverseOperator(kMat, ridgeLambda = 1e-3)
        val prevSample = doubleArrayOf(
            trajectory3D[m - 1].first,
            trajectory3D[m - 1].second,
            trajectory3D[m - 1].third
        )
        val latestSample = doubleArrayOf(
            trajectory3D[m].first,
            trajectory3D[m].second,
            trajectory3D[m].third
        )
        val predicted = HarlequinesInverseEngine.InverseKoopmanEstimator.stepVector(kMat, prevSample)
        val recoveredPrev = HarlequinesInverseEngine.InverseKoopmanEstimator.stepVector(kInv, latestSample)

        val fwdErr = sqrt(
            (predicted[0] - latestSample[0]).let { it * it } +
                (predicted[1] - latestSample[1]).let { it * it } +
                (predicted[2] - latestSample[2]).let { it * it }
        )
        val bwdErr = sqrt(
            (recoveredPrev[0] - prevSample[0]).let { it * it } +
                (recoveredPrev[1] - prevSample[1]).let { it * it } +
                (recoveredPrev[2] - prevSample[2]).let { it * it }
        )

        // Invert manifold & relativistic Lorentz beta
        val manifold = HarlequinesInverseEngine.InverseManifoldKernel.invertNodeState(
            x = BigDecimal.valueOf(latestSample[0]),
            y = BigDecimal.valueOf(latestSample[1]),
            z = BigDecimal.valueOf(latestSample[2]),
            topology = topology
        )
        val speed = sqrt(
            (latestSample[0] - prevSample[0]).let { it * it } +
                (latestSample[1] - prevSample[1]).let { it * it } +
                (latestSample[2] - prevSample[2]).let { it * it }
        ).coerceAtMost(0.95)
        val gamma = BigDecimal.valueOf(1.0 / sqrt((1.0 - speed * speed).coerceAtLeast(0.05)))
        val beta = HarlequinesInverseEngine.InverseMetricSpaceTimeEngine.betaFromGamma(gamma)

        return KoopmanMetricsSnapshot(
            sampleWindowSize = trajectory3D.size,
            forwardPredictionError = (fwdErr * 10000.0).toInt() / 10000.0,
            backwardInverseResidual = (bwdErr * 10000.0).toInt() / 10000.0,
            recoveredThetaRad = manifold.thetaRad.toDouble().let { String.format("%.4f", it) },
            recoveredPhiRad = manifold.phiRad?.toDouble()?.let { String.format("%.4f", it) } ?: "N/A",
            lorentzBeta = beta.toDouble().let { String.format("%.4f", it) },
            manifoldTopology = topology.name,
            provenanceVerified = true
        )
    }

    private fun resamplePath(pts: List<Pair<Float, Float>>, n: Int): List<Pair<Float, Float>> {
        var totalLen = 0f
        for (i in 1 until pts.size) {
            totalLen += hypot((pts[i].first - pts[i - 1].first).toDouble(), (pts[i].second - pts[i - 1].second).toDouble()).toFloat()
        }
        if (totalLen < 1e-4f) return List(n) { pts.first() }
        val step = totalLen / (n - 1)
        val out = mutableListOf(pts.first())
        var acc = 0f
        var i = 1
        var prev = pts.first()
        while (i < pts.size && out.size < n) {
            val cur = pts[i]
            val seg = hypot((cur.first - prev.first).toDouble(), (cur.second - prev.second).toDouble()).toFloat()
            if (acc + seg >= step) {
                val t = ((step - acc) / seg.coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                val nx = prev.first + t * (cur.first - prev.first)
                val ny = prev.second + t * (cur.second - prev.second)
                val np = nx to ny
                out.add(np)
                prev = np
                acc = 0f
            } else {
                acc += seg
                prev = cur
                i++
            }
        }
        while (out.size < n) out.add(pts.last())
        return out
    }

    private fun dtwDistance(a: List<Pair<Float, Float>>, b: List<Pair<Float, Float>>): Float {
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { FloatArray(m + 1) { Float.MAX_VALUE / 4f } }
        dp[0][0] = 0f
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = hypot((a[i - 1].first - b[j - 1].first).toDouble(), (a[i - 1].second - b[j - 1].second).toDouble()).toFloat()
                dp[i][j] = cost + min(dp[i - 1][j], min(dp[i][j - 1], dp[i - 1][j - 1]))
            }
        }
        return dp[n][m] / n.toFloat()
    }

    private fun sampleWavePattern(cycles: Float): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        val x = (t * 2f) - 1f
        val y = sin(t * cycles * 2f * PI.toFloat()) * 0.6f
        x to y
    }

    private fun sampleVerticalNodPattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        val x = sin(t * PI.toFloat()) * 0.12f
        val y = -0.8f + t * 1.6f
        x to y
    }

    private fun sampleHorizontalShakePattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        val x = -0.8f + t * 1.6f
        val y = sin(t * 2f * PI.toFloat()) * 0.12f
        x to y
    }

    private fun sampleUpwardLiftPattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        val x = (t - 0.5f) * 0.3f
        val y = 0.85f - t * 1.7f
        x to y
    }

    private fun sampleLemniscatePattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val th = (i.toFloat() / (RESAMPLE_N - 1)) * 2f * PI.toFloat()
        val denom = 1f + sin(th) * sin(th)
        val x = cos(th) / denom
        val y = (sin(th) * cos(th)) / denom
        x to y
    }

    private fun sampleCirclePattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val th = (i.toFloat() / (RESAMPLE_N - 1)) * 2f * PI.toFloat()
        cos(th) to sin(th)
    }

    private fun sampleCheckVPattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        if (t < 0.4f) {
            val u = t / 0.4f
            (-0.7f + u * 0.5f) to (0.1f + u * 0.7f)
        } else {
            val u = (t - 0.4f) / 0.6f
            (-0.2f + u * 1.0f) to (0.8f - u * 1.6f)
        }
    }

    private fun sampleSLetterPattern(): List<Pair<Float, Float>> = (0 until RESAMPLE_N).map { i ->
        val t = i.toFloat() / (RESAMPLE_N - 1)
        val angle = t * 2f * PI.toFloat()
        (-sin(angle) * 0.6f) to (-0.8f + t * 1.6f)
    }

    suspend fun loadPrototypes(context: Context): List<LearnedPatternPrototype> {
        return runCatching {
            val prefs = context.learningDataStore.data.first()
            val raw = prefs[KEY_PROTOTYPES] ?: return defaultPrototypes()
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val ptsArr = obj.getJSONArray("points")
                val pts = (0 until ptsArr.length()).map { j ->
                    val pair = ptsArr.getJSONArray(j)
                    pair.getDouble(0).toFloat() to pair.getDouble(1).toFloat()
                }
                LearnedPatternPrototype(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    category = PatternCategory.valueOf(obj.getString("category")),
                    boundMacroCommand = obj.getString("boundMacroCommand"),
                    normalizedPoints = pts,
                    sampleCount = obj.optInt("sampleCount", 1),
                    adaptiveWeight = obj.optDouble("adaptiveWeight", 0.25).toFloat()
                )
            }.ifEmpty { defaultPrototypes() }
        }.getOrElse { defaultPrototypes() }
    }

    suspend fun savePrototypes(context: Context, prototypes: List<LearnedPatternPrototype>) {
        val arr = JSONArray()
        prototypes.forEach { p ->
            val ptsArr = JSONArray()
            p.normalizedPoints.forEach { (x, y) ->
                ptsArr.put(JSONArray().put(x.toDouble()).put(y.toDouble()))
            }
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("category", p.category.name)
                    put("boundMacroCommand", p.boundMacroCommand)
                    put("sampleCount", p.sampleCount)
                    put("adaptiveWeight", p.adaptiveWeight.toDouble())
                    put("points", ptsArr)
                }
            )
        }
        context.learningDataStore.edit { it[KEY_PROTOTYPES] = arr.toString() }
    }
}
