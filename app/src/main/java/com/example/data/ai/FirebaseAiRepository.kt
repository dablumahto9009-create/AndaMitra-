package com.example.data.ai

import android.util.Log
import com.example.i18n.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

/**
 * Live Gemini poultry disease & feed formulation advisory backed by Firebase AI Logic.
 * Uses lazy initialization and realistic 60-second coroutine timeouts.
 */
class FirebaseAiRepository : AiRepository {
    private val model by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    override suspend fun getPoultryAdvisory(
        question: String,
        language: AppLanguage,
        flockContextSummary: String
    ): AiAdvisoryResponse {
        val langInstruction = when (language) {
            AppLanguage.HINDI -> "Respond in clear, practical Hindi (Devanagari script) suitable for an Indian layer poultry farmer."
            AppLanguage.HINGLISH -> "Respond in friendly, practical Hinglish (Roman Hindi + English poultry terms) suitable for an Indian layer poultry farmer."
            AppLanguage.ENGLISH -> "Respond in clear, concise English suitable for an Indian layer poultry farmer."
        }

        val prompt = """
            You are an expert Indian commercial layer poultry veterinarian and nutritionist.
            $langInstruction
            Farm live context: $flockContextSummary
            Farmer question: $question

            Provide actionable, concise guidance covering practical management steps, feed/nutrition or biosecurity checks, and when to consult a local poultry veterinarian for clinical diagnosis. Keep it under 180 words with clean bullet points.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) {
                val title = when (language) {
                    AppLanguage.HINDI -> "Gemini पोल्ट्री विशेषज्ञ सलाह"
                    AppLanguage.HINGLISH -> "Gemini Poultry Expert Salah"
                    AppLanguage.ENGLISH -> "Gemini Poultry Expert Advisory"
                }
                AiAdvisoryResponse(title = title, body = text, isPlaceholder = false)
            } else {
                throw IllegalStateException("Gemini returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI generation timed out", e)
            throw IllegalStateException("Request timed out after 60 seconds. Please check connection and retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI generation failed", e)
            throw e
        }
    }

    private companion object {
        const val TAG = "FirebaseAiRepo"
    }
}
