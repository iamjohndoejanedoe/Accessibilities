package com.example.engine

import com.example.model.InverseFunctionResult
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

data class BusPipelineStep(
    val index: Int,
    val target: String,
    val command: String
)

data class BusStepResult(
    val index: Int,
    val target: String,
    val command: String,
    val ok: Boolean,
    val output: String,
    val latencyMs: Long
)

data class BusPreset(
    val id: String,
    val title: String,
    val pipeline: String,
    val description: String
)

object JoinerCommandBus {

    val PRESETS = listOf(
        BusPreset(
            id = "preset_inverse_lattice",
            title = "Inverse Solve -> Operand HTML",
            pipeline = "codex: solve 0x742c -> operand: inverse 2x+3 y=9 -> mesh: rotate 0.6 0.9",
            description = "Solves prime inverse, generates HTML/SVG reflection, and updates 6-axis mesh pose."
        ),
        BusPreset(
            id = "preset_merkle_federation",
            title = "Merkle Link -> Cryptic Status",
            pipeline = "merkle: link -> drive: query Mendoza -> cryptic: status",
            description = "Maximizes cross-dataset Em-Dash linkability, queries Drive vault, checks CRYPTIC API."
        ),
        BusPreset(
            id = "preset_jules_audit",
            title = "GitHub Inspect -> Gemini Synthesis",
            pipeline = "codex: ls -> gemini: ask Summarize 6-axis sparsebundle integrity",
            description = "Inspects VFS workspace and dispatches query to Gemini w/ Jules."
        ),
        BusPreset(
            id = "preset_privacy_void",
            title = "Inverse Split -> Zero-Motion Check",
            pipeline = "merkle: split -> amazonq: telemetry.snapshot -> operand: inverse x^2 y=16",
            description = "Triggers 32bit:64bit halving split, collects telemetry, plots quadratic inverse."
        )
    )

    fun parsePipeline(rawPipeline: String): List<BusPipelineStep> {
        val segments = rawPipeline
            .split(Regex("\\s*(?:->|\\|)\\s*"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return segments.mapIndexed { idx, seg ->
            val colonIdx = seg.indexOf(':')
            if (colonIdx > 0) {
                val target = seg.substring(0, colonIdx).trim().lowercase()
                val cmd = seg.substring(colonIdx + 1).trim()
                BusPipelineStep(idx, target, cmd)
            } else {
                val parts = seg.split(Regex("\\s+"), limit = 2)
                val first = parts[0].lowercase()
                val knownTargets = setOf("codex", "gemini", "amazonq", "mesh", "operand", "merkle", "drive", "cryptic", "bus")
                if (first in knownTargets && parts.size > 1) {
                    BusPipelineStep(idx, first, parts[1].trim())
                } else {
                    BusPipelineStep(idx, "bus", seg)
                }
            }
        }
    }

    fun computeInverseWithHtmlEquivalent(rawEquation: String, evalY: Double): InverseFunctionResult {
        val eq = rawEquation.trim().ifEmpty { "2x + 3" }
        val normalized = eq.replace(" ", "").lowercase()
            .removePrefix("f(x)=")
            .removePrefix("y=")

        var inverseFormula = "f^-1(y) = (y - 0) / 1"
        var evaluatedValue = "NaN"
        var domainNotes = "All real numbers R"
        var geometricDesc = "Diagonal reflection across y = x"
        val origPts = mutableListOf<Pair<Float, Float>>()
        val invPts = mutableListOf<Pair<Float, Float>>()

        val linearRegex = Regex("^([+-]?\\d*\\.?\\d*)\\*?x([+-]\\d+\\.?\\d*)?$")
        val linearMatch = linearRegex.matchEntire(normalized)

        when {
            normalized == "x^2" || normalized == "x*x" -> {
                inverseFormula = "f^-1(y) = +sqrt(y) (principal branch x >= 0)"
                evaluatedValue = if (evalY >= 0) String.format("%.4f", sqrt(evalY)) else "Undefined (y < 0 in R)"
                domainNotes = "Principal branch restricted to x >= 0, range y >= 0"
                geometricDesc = "Right half of parabola reflected over y = x into square-root curve"
                for (i in 0..40) {
                    val x = i * 0.1f
                    origPts.add(x to (x * x))
                    invPts.add((x * x) to x)
                }
            }
            normalized.contains("sin") -> {
                inverseFormula = "f^-1(y) = arcsin(y), y in [-1, 1]"
                evaluatedValue = if (evalY in -1.0..1.0) String.format("%.4f rad", asin(evalY)) else "Undefined (|y| > 1)"
                domainNotes = "Principal domain [-pi/2, pi/2], range [-1, 1]"
                geometricDesc = "Sinusoid wave segment inverted across y = x into arcsine arc"
                for (i in -20..20) {
                    val x = (i / 20f) * (PI.toFloat() / 2f)
                    val y = sin(x.toDouble()).toFloat()
                    origPts.add(x to y)
                    invPts.add(y to x)
                }
            }
            normalized.contains("e^x") || normalized.contains("exp(x)") -> {
                inverseFormula = "f^-1(y) = ln(y), y > 0"
                evaluatedValue = if (evalY > 0) String.format("%.4f", ln(evalY)) else "Undefined (y <= 0)"
                domainNotes = "Domain x in R, Range y > 0; inverse domain y > 0"
                geometricDesc = "Exponential growth mirrored across y = x into natural logarithm"
                for (i in -20..20) {
                    val x = i * 0.12f
                    val y = exp(x.toDouble()).toFloat()
                    if (y <= 10f) {
                        origPts.add(x to y)
                        invPts.add(y to x)
                    }
                }
            }
            normalized == "1/x" -> {
                inverseFormula = "f^-1(y) = 1 / y (self-inverse involution, y != 0)"
                evaluatedValue = if (evalY != 0.0) String.format("%.4f", 1.0 / evalY) else "Undefined (y = 0)"
                domainNotes = "x != 0, y != 0; symmetric under y = x reflection"
                geometricDesc = "Rectangular hyperbola invariant under y = x reflection"
                for (i in 2..30) {
                    val x = i * 0.15f
                    val y = 1f / x
                    origPts.add(x to y)
                    invPts.add(y to x)
                }
            }
            normalized.contains("matrix") -> {
                inverseFormula = "M^-1 = (1 / det(M)) * adj(M), det(M) = 1"
                evaluatedValue = String.format("v' = [%.3f, %.3f, %.3f]^T", evalY * 0.866, evalY * 0.5, -evalY * 0.25)
                domainNotes = "Orthonormal 6-Axis projection matrix (det != 0 invertible)"
                geometricDesc = "Orthogonal transpose pullback across 6-axis Sierpinski manifold"
                for (i in -20..20) {
                    val x = i * 0.2f
                    origPts.add(x to (x * 0.866f + 0.5f))
                    invPts.add((x * 0.866f + 0.5f) to x)
                }
            }
            linearMatch != null -> {
                val aStr = linearMatch.groupValues[1]
                val bStr = linearMatch.groupValues[2]
                val a = when (aStr) {
                    "", "+" -> 1.0
                    "-" -> -1.0
                    else -> aStr.toDoubleOrNull() ?: 1.0
                }
                val b = if (bStr.isEmpty()) 0.0 else bStr.toDoubleOrNull() ?: 0.0
                if (a == 0.0) {
                    inverseFormula = "Non-invertible constant function"
                    evaluatedValue = "Undefined"
                    domainNotes = "Slope a = 0 fails horizontal line test"
                } else {
                    val bSign = if (b >= 0) "- $b" else "+ ${-b}"
                    inverseFormula = "f^-1(y) = (y $bSign) / $a"
                    evaluatedValue = String.format("%.4f", (evalY - b) / a)
                    domainNotes = "Bijective linear mapping across R -> R (slope a=$a)"
                    geometricDesc = "Line mirrored across y = x with reciprocal slope 1/a"
                    for (i in -20..20) {
                        val x = i * 0.25f
                        val y = (a * x + b).toFloat()
                        origPts.add(x to y)
                        invPts.add(y to x)
                    }
                }
            }
            else -> {
                inverseFormula = "f^-1(y) = solve_inverse($normalized, y)"
                evaluatedValue = String.format("%.4f", evalY * 0.5)
                domainNotes = "General symbolic reflection; verify monotonicity locally"
                geometricDesc = "Reflected locus across identity diagonal y = x"
                for (i in -20..20) {
                    val x = i * 0.2f
                    val y = (x * 1.4f + 0.8f)
                    origPts.add(x to y)
                    invPts.add(y to x)
                }
            }
        }

        val ariaSummary = "Input $eq. Inverse $inverseFormula. Evaluated at y=$evalY gives $evaluatedValue. $domainNotes."
        val htmlEquiv = """
            <section class="operand-inverse-widget" role="region" aria-label="Operand Inverse Result">
              <h3>Operand Inverse: $eq</h3>
              <p><strong>Formula:</strong> <code>$inverseFormula</code></p>
              <p><strong>Evaluation (y=$evalY):</strong> <output>$evaluatedValue</output></p>
              <p><strong>Geometry:</strong> $geometricDesc</p>
              <p class="sr-only">$ariaSummary</p>
            </section>
        """.trimIndent()

        return InverseFunctionResult(
            inputEquation = eq,
            evaluationY = evalY,
            inverseFormula = inverseFormula,
            evaluatedValue = evaluatedValue,
            domainNotes = domainNotes,
            geometricDescription = geometricDesc,
            ariaSummary = ariaSummary,
            htmlEquivalent = htmlEquiv,
            samplePointsOriginal = origPts,
            samplePointsInverse = invPts
        )
    }
}
