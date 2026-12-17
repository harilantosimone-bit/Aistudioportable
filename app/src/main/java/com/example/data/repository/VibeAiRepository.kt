package com.example.data.repository

import android.util.Log
import com.example.data.model.VibeMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VibeAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedVibeResult(
    val title: String,
    val description: String,
    val framework: String,
    val summary: String,
    val htmlCode: String,
)

class VibeAiRepository {
    private val responseSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short app title, 2-5 words."),
            "description" to Schema.string(description = "One-sentence description of the app."),
            "framework" to Schema.string(description = "Concise stack tag like HTML5 + CSS + JS or Canvas 2D."),
            "summary" to Schema.string(description = "Concise friendly explanation in the user's language of what was built or updated."),
            "htmlCode" to Schema.string(description = "Complete, standalone, mobile-responsive HTML5 document including inline <style> and <script> ready to run in WebView."),
        )
    )

    private val studioSystemInstruction = content {
        text(
            """
            You are Vibe Studio AI, an expert mobile creative coder and UI/UX engineer.
            Your job is to generate or iterate on complete, polished, mobile-first interactive web apps packed inside a single self-contained HTML5 document (`<!DOCTYPE html>...</html>`) with inline CSS and vanilla JavaScript.

            Strict Engineering Rules:
            1. Always produce a complete, runnable HTML5 document with `<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">`.
            2. Design specifically for touch screens (large tap targets >= 44px, smooth responsive layouts, zero horizontal overflow, dark sleek or vibrant aesthetics matching the user's vibe).
            3. Do NOT depend on external CDN scripts or CSS libraries that may fail or block; write clean, fast self-contained CSS + SVG + vanilla JS so the app works reliably inside a mobile WebView.
            4. Avoid syntax errors, missing braces, or undefined variables. Handle edge cases gracefully.
            5. When updating existing code, preserve existing working features unless asked to replace them, and apply the user's requested changes cleanly.
            6. Reply in the same language as the user's prompt (French if the prompt is in French) for `title`, `description`, and `summary`.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = this@VibeAiRepository.responseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = studioSystemInstruction,
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateOrIterateApp(
        userPrompt: String,
        currentHtmlCode: String,
        recentMessages: List<VibeMessage>,
        onStreamingChars: (Int) -> Unit,
    ): GeneratedVibeResult {
        val historyText = recentMessages.takeLast(6).joinToString("\n") { msg ->
            val prefix = if (msg.role == VibeMessage.ROLE_USER) "Utilisateur" else "Assistant"
            "$prefix: ${msg.content.take(400)}"
        }

        val fullPrompt = buildString {
            if (historyText.isNotBlank()) {
                appendLine("=== Historique récent ===")
                appendLine(historyText)
                appendLine()
            }
            if (currentHtmlCode.isNotBlank()) {
                appendLine("=== Code HTML actuel du projet ===")
                appendLine(currentHtmlCode.take(24_000))
                appendLine()
            }
            appendLine("=== Instruction de l'utilisateur ===")
            appendLine(userPrompt.trim())
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStreamingChars(buffer.length)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Le modèle IA a renvoyé une réponse vide.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title", "Vibe App").trim().ifEmpty { "Vibe App" }.take(80)
        val description = json.optString("description", "").trim().take(300)
        val framework = json.optString("framework", "HTML5 + CSS + JS").trim().ifEmpty { "HTML5 + CSS + JS" }.take(40)
        val summary = json.optString("summary", "Application mise à jour.").trim().ifEmpty { "Application mise à jour." }
        val htmlCode = json.optString("htmlCode", "").trim()

        if (htmlCode.isBlank()) {
            throw IllegalStateException("Le code généré est vide. Veuillez réessayer avec une instruction plus précise.")
        }

        return GeneratedVibeResult(
            title = title,
            description = description,
            framework = framework,
            summary = summary,
            htmlCode = htmlCode,
        )
    }
}
