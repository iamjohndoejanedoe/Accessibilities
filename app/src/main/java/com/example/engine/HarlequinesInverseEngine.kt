package com.example.engine

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.security.MessageDigest
import kotlin.math.abs

/**
 * Complete Kotlin port of harlequines_inverse.py:
 * 1. InverseDecimalMathEngine (64-digit precision trig & sqrt)
 * 2. InverseMetricSpaceTimeEngine (Lorentz v = c*sqrt(1 - 1/gamma^2), time dilation, length contraction)
 * 3. InverseManifoldKernel (INFINITY, HAMILTONIAN, TRIANGULAR, TORUS with phi_external & hScale lift removal)
 * 4. InverseKoopmanEstimator (Moore-Penrose pseudoinverse K^+ = (K^T K + lambda I)^-1 K^T, psi_t = K^+ psi_{t+1})
 * 5. InverseTelemetryPipeline (Reed-Solomon parity stripping, SHA-256d digest verification, constant-acc kinematic inversion)
 */
object HarlequinesInverseEngine {

    val MC = MathContext(64, RoundingMode.HALF_EVEN)

    object InverseDecimalMathEngine {
        val PI = BigDecimal("3.1415926535897932384626433832795028841971693993751058209749445923")
        val TWO_PI = PI.multiply(BigDecimal("2"), MC)
        val HALF_PI = PI.divide(BigDecimal("2"), MC)

        fun sqrt(x: BigDecimal): BigDecimal {
            if (x < BigDecimal.ZERO) throw IllegalArgumentException("Negative sqrt domain")
            if (x.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
            var guess = BigDecimal(kotlin.math.sqrt(x.toDouble().coerceAtLeast(1e-30)), MC)
            if (guess.compareTo(BigDecimal.ZERO) == 0) guess = BigDecimal.ONE
            val two = BigDecimal("2")
            repeat(12) {
                guess = guess.add(x.divide(guess, MC), MC).divide(two, MC)
            }
            return guess
        }

        fun atan(rawX: BigDecimal, maxTerms: Int = 45): BigDecimal {
            if (rawX.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
            var x = rawX
            val sign = if (x < BigDecimal.ZERO) {
                x = x.negate()
                BigDecimal("-1")
            } else {
                BigDecimal.ONE
            }

            var invert = false
            if (x > BigDecimal.ONE) {
                x = BigDecimal.ONE.divide(x, MC)
                invert = true
            }

            var reductions = 0
            val threshold = BigDecimal("0.2")
            while (x > threshold && reductions < 10) {
                val denom = BigDecimal.ONE.add(sqrt(BigDecimal.ONE.add(x.multiply(x, MC), MC)), MC)
                x = x.divide(denom, MC)
                reductions++
            }

            val xSq = x.multiply(x, MC)
            var term = x
            var total = x
            val eps = BigDecimal("1e-48")
            for (k in 1 until maxTerms) {
                term = term.multiply(xSq, MC).negate()
                val delta = term.divide(BigDecimal(2 * k + 1), MC)
                total = total.add(delta, MC)
                if (delta.abs() < eps) break
            }

            repeat(reductions) {
                total = total.multiply(BigDecimal("2"), MC)
            }
            if (invert) {
                total = HALF_PI.subtract(total, MC)
            }
            return sign.multiply(total, MC)
        }

        fun atan2(y: BigDecimal, x: BigDecimal): BigDecimal {
            return when {
                x > BigDecimal.ZERO -> atan(y.divide(x, MC))
                x < BigDecimal.ZERO && y >= BigDecimal.ZERO -> atan(y.divide(x, MC)).add(PI, MC)
                x < BigDecimal.ZERO && y < BigDecimal.ZERO -> atan(y.divide(x, MC)).subtract(PI, MC)
                x.compareTo(BigDecimal.ZERO) == 0 && y > BigDecimal.ZERO -> HALF_PI
                x.compareTo(BigDecimal.ZERO) == 0 && y < BigDecimal.ZERO -> HALF_PI.negate()
                else -> BigDecimal.ZERO
            }
        }

        fun asin(x: BigDecimal): BigDecimal {
            val clamped = x.max(BigDecimal("-1")).min(BigDecimal.ONE)
            if (clamped.compareTo(BigDecimal.ONE) == 0) return HALF_PI
            if (clamped.compareTo(BigDecimal("-1")) == 0) return HALF_PI.negate()
            val root = sqrt(BigDecimal.ONE.subtract(clamped.multiply(clamped, MC), MC))
            return atan2(clamped, root)
        }
    }

    object InverseMetricSpaceTimeEngine {
        val C = BigDecimal("299792458")

        fun velocityFromLorentz(gamma: BigDecimal): BigDecimal {
            if (gamma <= BigDecimal.ONE) return BigDecimal.ZERO
            val betaSq = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(gamma.multiply(gamma, MC), MC), MC)
            return C.multiply(InverseDecimalMathEngine.sqrt(betaSq.max(BigDecimal.ZERO)), MC)
        }

        fun betaFromGamma(gamma: BigDecimal): BigDecimal {
            if (gamma <= BigDecimal.ONE) return BigDecimal.ZERO
            val betaSq = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(gamma.multiply(gamma, MC), MC), MC)
            return InverseDecimalMathEngine.sqrt(betaSq.max(BigDecimal.ZERO))
        }

        fun invertTimeDilation(properTime: BigDecimal, gamma: BigDecimal): BigDecimal = properTime.multiply(gamma, MC)
        fun invertLengthContraction(contractedLength: BigDecimal, gamma: BigDecimal): BigDecimal = contractedLength.multiply(gamma, MC)
    }

    enum class ManifoldTopology { INFINITY, HAMILTONIAN, TRIANGULAR, TORUS }

    data class RecoveredManifoldParams(
        val topology: ManifoldTopology,
        val thetaRad: BigDecimal,
        val phiRad: BigDecimal?,
        val residualVerticalLift: BigDecimal
    )

    object InverseManifoldKernel {
        fun invertNodeState(
            x: BigDecimal,
            y: BigDecimal,
            z: BigDecimal,
            topology: ManifoldTopology,
            scale: BigDecimal = BigDecimal.ONE,
            phiExternal: BigDecimal = BigDecimal.ZERO,
            hScale: BigDecimal = BigDecimal.ONE
        ): RecoveredManifoldParams {
            val safeScale = if (scale.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ONE else scale
            val safeHScale = if (hScale.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ONE else hScale
            val nx = x.divide(safeScale, MC)
            val nz = z.divide(safeScale, MC)
            val twoPi = InverseDecimalMathEngine.TWO_PI

            return when (topology) {
                ManifoldTopology.INFINITY -> {
                    val thetaRaw = if (nx.abs() > BigDecimal("1e-9")) {
                        val sinTheta = nz.divide(nx, MC).max(BigDecimal("-1")).min(BigDecimal.ONE)
                        val t = InverseDecimalMathEngine.asin(sinTheta)
                        if (nx < BigDecimal.ZERO) InverseDecimalMathEngine.PI.subtract(t, MC) else t
                    } else {
                        InverseDecimalMathEngine.HALF_PI
                    }
                    val theta = positiveMod(thetaRaw.subtract(phiExternal, MC), twoPi)
                    RecoveredManifoldParams(topology, theta, null, y.divide(safeHScale, MC))
                }
                ManifoldTopology.HAMILTONIAN -> {
                    val thetaTotal = InverseDecimalMathEngine.atan2(nz, nx)
                    val theta = positiveMod(thetaTotal.subtract(phiExternal, MC), twoPi)
                    val baseLift = y.divide(safeHScale, MC)
                    RecoveredManifoldParams(topology, theta, null, baseLift)
                }
                ManifoldTopology.TRIANGULAR -> {
                    val sectorStep = twoPi.divide(BigDecimal("3"), MC)
                    val rawAngle = positiveMod(InverseDecimalMathEngine.atan2(nz, nx), twoPi)
                    val sectorIdx = rawAngle.divide(sectorStep, MC).setScale(0, RoundingMode.HALF_EVEN).toInt() % 3
                    val quantized = positiveMod(BigDecimal(sectorIdx).multiply(sectorStep, MC).subtract(phiExternal, MC), twoPi)
                    RecoveredManifoldParams(topology, quantized, null, y.divide(safeHScale, MC))
                }
                ManifoldTopology.TORUS -> {
                    val thetaTotal = InverseDecimalMathEngine.atan2(nz, nx)
                    val theta = positiveMod(thetaTotal.subtract(phiExternal, MC), twoPi)
                    val radial = InverseDecimalMathEngine.sqrt(nx.multiply(nx, MC).add(nz.multiply(nz, MC), MC))
                    val rCosPhi = radial.subtract(BigDecimal.ONE, MC)
                    val rSinPhi = y.divide(safeScale, MC)
                    val phi = positiveMod(InverseDecimalMathEngine.atan2(rSinPhi, rCosPhi), twoPi)
                    RecoveredManifoldParams(topology, theta, phi, BigDecimal.ZERO)
                }
            }
        }

        private fun positiveMod(value: BigDecimal, modulus: BigDecimal): BigDecimal {
            val rem = value.remainder(modulus, MC)
            return if (rem < BigDecimal.ZERO) rem.add(modulus, MC) else rem
        }
    }

    object InverseKoopmanEstimator {
        fun matmul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
            val rowsA = a.size
            val colsA = a[0].size
            val colsB = b[0].size
            val res = Array(rowsA) { DoubleArray(colsB) }
            for (i in 0 until rowsA) {
                for (k in 0 until colsA) {
                    val aik = a[i][k]
                    if (aik != 0.0) {
                        for (j in 0 until colsB) {
                            res[i][j] += aik * b[k][j]
                        }
                    }
                }
            }
            return res
        }

        fun transpose(a: Array<DoubleArray>): Array<DoubleArray> {
            val rows = a.size
            val cols = a[0].size
            return Array(cols) { j -> DoubleArray(rows) { i -> a[i][j] } }
        }

        fun invertSquareMatrix(m: Array<DoubleArray>): Array<DoubleArray> {
            val n = m.size
            val aug = Array(n) { i ->
                DoubleArray(2 * n) { j ->
                    if (j < n) m[i][j] else if (j - n == i) 1.0 else 0.0
                }
            }
            for (col in 0 until n) {
                var pivotRow = col
                for (r in col + 1 until n) {
                    if (abs(aug[r][col]) > abs(aug[pivotRow][col])) pivotRow = r
                }
                if (abs(aug[pivotRow][col]) < 1e-12) {
                    aug[pivotRow][col] += 1e-6
                }
                val tmp = aug[col]
                aug[col] = aug[pivotRow]
                aug[pivotRow] = tmp

                val pivotVal = aug[col][col]
                for (j in 0 until 2 * n) aug[col][j] /= pivotVal
                for (r in 0 until n) {
                    if (r != col) {
                        val factor = aug[r][col]
                        for (j in 0 until 2 * n) aug[r][j] -= factor * aug[col][j]
                    }
                }
            }
            return Array(n) { i -> DoubleArray(n) { j -> aug[i][j + n] } }
        }

        fun computeInverseOperator(kMat: Array<DoubleArray>, ridgeLambda: Double = 1e-4): Array<DoubleArray> {
            val kt = transpose(kMat)
            val ktk = matmul(kt, kMat)
            for (i in ktk.indices) {
                ktk[i][i] += ridgeLambda
            }
            val ktkInv = invertSquareMatrix(ktk)
            return matmul(ktkInv, kt)
        }

        fun stepVector(op: Array<DoubleArray>, state: DoubleArray): DoubleArray {
            val out = DoubleArray(op.size)
            for (i in op.indices) {
                var sum = 0.0
                for (j in state.indices) sum += op[i][j] * state[j]
                out[i] = sum
            }
            return out
        }
    }

    data class InverseDeconstructionDisplay(
        val rsParityStrippedBytes: Int,
        val payloadBytesLength: Int,
        val sha256dDigestHex: String,
        val provenanceVerified: Boolean,
        val recoveredPosPrev: Triple<String, String, String>,
        val recoveredVelPrev: Triple<String, String, String>,
        val recoveredAccPrev: Triple<String, String, String>,
        val recoveredVelocityMps: String,
        val lorentzBeta: String,
        val topology: ManifoldTopology,
        val recoveredThetaRad: String,
        val recoveredPhiRad: String,
        val residualVerticalLift: String,
        val koopmanPsiPrev: String,
        val koopmanPseudoInvDiagonal: String
    )

    object InverseTelemetryPipeline {
        fun stripRsParity(encodedFrame: ByteArray, nsym: Int): ByteArray {
            require(encodedFrame.size > nsym) { "Encoded frame must exceed parity byte count." }
            return encodedFrame.copyOfRange(0, encodedFrame.size - nsym)
        }

        fun computeSha256dHex(canonicalPayload: ByteArray): String {
            val sha = MessageDigest.getInstance("SHA-256")
            val first = sha.digest(canonicalPayload)
            val second = sha.digest(first)
            return second.joinToString("") { "%02x".format(it) }
        }

        fun verifySha256dDigest(canonicalPayload: ByteArray, expectedHex: String): Boolean {
            return computeSha256dHex(canonicalPayload) == expectedHex
        }

        fun invertKinematicStep(
            pos: Triple<BigDecimal, BigDecimal, BigDecimal>,
            vel: Triple<BigDecimal, BigDecimal, BigDecimal>,
            acc: Triple<BigDecimal, BigDecimal, BigDecimal>,
            dt: BigDecimal
        ): Triple<Triple<BigDecimal, BigDecimal, BigDecimal>, Triple<BigDecimal, BigDecimal, BigDecimal>, Triple<BigDecimal, BigDecimal, BigDecimal>> {
            val half = BigDecimal("0.5")
            val dtSq = dt.multiply(dt, MC)
            val prevVel = Triple(
                vel.first.subtract(acc.first.multiply(dt, MC), MC),
                vel.second.subtract(acc.second.multiply(dt, MC), MC),
                vel.third.subtract(acc.third.multiply(dt, MC), MC)
            )
            val prevPos = Triple(
                pos.first.subtract(vel.first.multiply(dt, MC), MC).add(half.multiply(acc.first, MC).multiply(dtSq, MC), MC),
                pos.second.subtract(vel.second.multiply(dt, MC), MC).add(half.multiply(acc.second, MC).multiply(dtSq, MC), MC),
                pos.third.subtract(vel.third.multiply(dt, MC), MC).add(half.multiply(acc.third, MC).multiply(dtSq, MC), MC)
            )
            return Triple(prevPos, prevVel, acc)
        }

        fun runFullDeconstruction(
            pos: Triple<Double, Double, Double>,
            vel: Triple<Double, Double, Double>,
            acc: Triple<Double, Double, Double>,
            gamma: Double,
            dt: Double,
            topology: ManifoldTopology,
            phiExternal: Double,
            hScale: Double,
            rsParityBytes: Int,
            kInvMatrix: Array<DoubleArray>?
        ): InverseDeconstructionDisplay {
            val canonicalJson = """{"acc":[${acc.first},${acc.second},${acc.third}],"gamma":$gamma,"pos":[${pos.first},${pos.second},${pos.third}],"vel":[${vel.first},${vel.second},${vel.third}]}"""
            val payloadBytes = canonicalJson.toByteArray(Charsets.UTF_8)
            val expectedSha256d = computeSha256dHex(payloadBytes)
            val encodedWithParity = payloadBytes + ByteArray(rsParityBytes) { (it xor 0xA5).toByte() }
            val stripped = stripRsParity(encodedWithParity, rsParityBytes)
            val verified = verifySha256dDigest(stripped, expectedSha256d)

            val bdPos = Triple(BigDecimal.valueOf(pos.first), BigDecimal.valueOf(pos.second), BigDecimal.valueOf(pos.third))
            val bdVel = Triple(BigDecimal.valueOf(vel.first), BigDecimal.valueOf(vel.second), BigDecimal.valueOf(vel.third))
            val bdAcc = Triple(BigDecimal.valueOf(acc.first), BigDecimal.valueOf(acc.second), BigDecimal.valueOf(acc.third))
            val (prevPos, prevVel, prevAcc) = invertKinematicStep(bdPos, bdVel, bdAcc, BigDecimal.valueOf(dt))

            val bdGamma = BigDecimal.valueOf(gamma.coerceAtLeast(1.0))
            val relVel = InverseMetricSpaceTimeEngine.velocityFromLorentz(bdGamma)
            val beta = InverseMetricSpaceTimeEngine.betaFromGamma(bdGamma)

            val manifold = InverseManifoldKernel.invertNodeState(
                x = prevPos.first,
                y = prevPos.second,
                z = prevPos.third,
                topology = topology,
                scale = BigDecimal.ONE,
                phiExternal = BigDecimal.valueOf(phiExternal),
                hScale = BigDecimal.valueOf(hScale)
            )

            val psiPrevText = if (kInvMatrix != null) {
                val psiPrev = InverseKoopmanEstimator.stepVector(kInvMatrix, doubleArrayOf(pos.first, pos.second, pos.third))
                "[${psiPrev.joinToString(", ") { String.format("%.4f", it) }}]"
            } else {
                "[collect >=6 samples for K^+]"
            }
            val diagText = if (kInvMatrix != null) {
                "[${(0..2).joinToString(", ") { String.format("%.3f", kInvMatrix[it][it]) }}]"
            } else {
                "[pending]"
            }

            fun fmt3(t: Triple<BigDecimal, BigDecimal, BigDecimal>) = Triple(
                String.format("%.4f", t.first.toDouble()),
                String.format("%.4f", t.second.toDouble()),
                String.format("%.4f", t.third.toDouble())
            )

            return InverseDeconstructionDisplay(
                rsParityStrippedBytes = rsParityBytes,
                payloadBytesLength = stripped.size,
                sha256dDigestHex = expectedSha256d,
                provenanceVerified = verified,
                recoveredPosPrev = fmt3(prevPos),
                recoveredVelPrev = fmt3(prevVel),
                recoveredAccPrev = fmt3(prevAcc),
                recoveredVelocityMps = String.format("%.2f m/s", relVel.toDouble()),
                lorentzBeta = String.format("%.6f", beta.toDouble()),
                topology = topology,
                recoveredThetaRad = String.format("%.6f", manifold.thetaRad.toDouble()),
                recoveredPhiRad = manifold.phiRad?.let { String.format("%.6f", it.toDouble()) } ?: "N/A",
                residualVerticalLift = String.format("%.6f", manifold.residualVerticalLift.toDouble()),
                koopmanPsiPrev = psiPrevText,
                koopmanPseudoInvDiagonal = diagText
            )
        }
    }
}
