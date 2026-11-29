package com.example.platform

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAiRepository"

sealed interface GeminiStreamState {
    data object Loading : GeminiStreamState
    data class Streaming(val partialText: String) : GeminiStreamState
    data class Success(val fullText: String) : GeminiStreamState
    data class Error(val message: String) : GeminiStreamState
}

class GeminiAiRepository {

    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    fun streamJulesQuery(prompt: String): Flow<GeminiStreamState> = flow {
        emit(GeminiStreamState.Loading)
        val fullPrompt = """
            You are Gemini w/ Jules inside the Multiplexed Accessibility Terminal & 6-Axis Sierpinski Mesh Workstation.
            Provide a concise, technically accurate, high-signal terminal response for:
            $prompt
        """.trimIndent()
        val acc = StringBuilder()
        try {
            withTimeout(60_000L) {
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        acc.append(piece)
                        emit(GeminiStreamState.Streaming(acc.toString()))
                    }
                }
            }
            if (acc.isNotBlank()) {
                emit(GeminiStreamState.Success(acc.toString()))
            } else {
                emit(GeminiStreamState.Error("Gemini returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Jules query timed out", e)
            emit(GeminiStreamState.Error("Generation timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Jules query failed", e)
            emit(GeminiStreamState.Error(e.localizedMessage ?: "Gemini generation failed."))
        }
    }

    suspend fun analyzeVision(bitmap: Bitmap, prompt: String): Result<String> {
        return try {
            val scaled = scaleDownIfNeeded(bitmap, 1280)
            val effectivePrompt = prompt.ifBlank {
                "Analyze this terminal or visual artifact: extract visible code, hashes, terminal telemetry, UI geometry, and accessibility insights."
            }
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(scaled)
                        text(effectivePrompt)
                    }
                )
            }
            val text = response.text
            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Gemini Vision returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini Vision timed out", e)
            Result.failure(IllegalStateException("Vision analysis timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Vision failed", e)
            Result.failure(e)
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
