package com.example.aistudyapp.service

import android.content.Context
import android.net.Uri
import com.example.aistudyapp.data.local.SessionManager
import com.example.aistudyapp.data.model.QuestionAnswer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

class GeminiAIService(private val context: Context) : AIService {

    data class SolutionResult(
        val answer: QuestionAnswer,
        val usedCloudGemini: Boolean,
        val fallbackReason: String? = null
    )

    companion object {
        private const val MODEL_ID = "gemini-4-hydrogen"
        private const val INTERACTIONS_URL = "https://generativelanguage.googleapis.com/v1/interactions"
        private const val API_REVISION = "2026-05-20"

        /**
         * Parses JSON returned by the Gemini Interactions API (`steps` -> `model_output` -> `content`)
         * as well as legacy `outputs` / `candidates` payloads for resilience.
         */
        fun parseGeminiResponse(
            jsonString: String,
            questionText: String,
            imageUri: String?,
            userId: String,
            userLevel: String
        ): QuestionAnswer? {
            return try {
                val root = JSONObject(jsonString)
                var rawText = extractModelText(root)?.trim().orEmpty()
                if (rawText.isEmpty()) return null

                if (rawText.startsWith("```json")) {
                    rawText = rawText.removePrefix("```json").removeSuffix("```").trim()
                } else if (rawText.startsWith("```")) {
                    rawText = rawText.removePrefix("```").removeSuffix("```").trim()
                }

                val data = JSONObject(rawText)
                val extractedQuestion = data.optString("extractedQuestion", "").trim()
                val resolvedQuestion = when {
                    questionText.isNotBlank() -> questionText.trim()
                    extractedQuestion.isNotBlank() -> extractedQuestion
                    else -> "Question from attached image"
                }

                val subject = data.optString("subject", "Mathematics")
                val difficulty = data.optString("difficulty", "Intermediate")
                val confidence = data.optInt("confidenceScore", 98)
                val finalAnswer = data.optString("finalAnswer", "Solution found.")
                val stepsJson = data.optJSONArray("steps")?.toString() ?: "[\"Completed step-by-step reasoning\"]"
                val simplified = data.optString("simplifiedExplanation", "")
                val alternative = data.optString("alternativeMethod", "")
                val keyConcepts = data.optString("keyConcepts", "")
                val commonMistakes = data.optString("commonMistakes", "")
                val followUp = data.optString("followUpQuestion", "")

                QuestionAnswer(
                    id = "qa_" + UUID.randomUUID().toString().substring(0, 8),
                    userId = userId,
                    questionText = resolvedQuestion,
                    imageUri = imageUri,
                    subject = subject,
                    difficulty = difficulty,
                    timestamp = System.currentTimeMillis(),
                    confidenceScore = confidence,
                    finalAnswer = finalAnswer,
                    stepsJson = stepsJson,
                    simplifiedExplanation = simplified,
                    alternativeMethod = alternative,
                    keyConcepts = keyConcepts,
                    commonMistakes = commonMistakes,
                    followUpQuestion = followUp,
                    userLevel = userLevel,
                    isBookmarked = false,
                    syncStatus = "PENDING_SYNC"
                )
            } catch (e: Exception) {
                null
            }
        }

        private fun extractModelText(root: JSONObject): String? {
            // 1. Interactions API v1 (Api-Revision: 2026-05-20): steps[] -> model_output -> content[]
            val steps = root.optJSONArray("steps")
            if (steps != null) {
                val sb = StringBuilder()
                for (i in 0 until steps.length()) {
                    val step = steps.optJSONObject(i) ?: continue
                    if (step.optString("type") == "model_output") {
                        val contentArr = step.optJSONArray("content")
                        if (contentArr != null) {
                            for (j in 0 until contentArr.length()) {
                                val block = contentArr.optJSONObject(j) ?: continue
                                if (block.optString("type", "text") == "text") {
                                    sb.append(block.optString("text", ""))
                                }
                            }
                        } else if (step.has("text")) {
                            sb.append(step.optString("text", ""))
                        }
                    }
                }
                if (sb.isNotEmpty()) return sb.toString()
            }

            // 2. Fallback: older Interactions `outputs` shape if revision header is ignored
            val outputs = root.optJSONArray("outputs")
            if (outputs != null) {
                for (i in outputs.length() - 1 downTo 0) {
                    val item = outputs.optJSONObject(i) ?: continue
                    if (item.optString("type") == "text" && item.has("text")) {
                        return item.optString("text")
                    }
                }
            }

            // 3. Fallback: classic generateContent `candidates` shape
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            if (parts.length() == 0) return null
            return parts.optJSONObject(0)?.optString("text", "")
        }
    }

    private val sessionManager = SessionManager(context)
    private val localEngine = AIStudyEngine()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun hasValidApiKey(): Boolean = sessionManager.getGeminiApiKey().trim().length >= 20

    override suspend fun generateSolution(
        userId: String,
        questionText: String,
        selectedSubject: String?,
        userLevel: String,
        imageUri: String?,
        explanationStyle: String?
    ): QuestionAnswer {
        return generateSolutionWithStatus(
            userId = userId,
            questionText = questionText,
            selectedSubject = selectedSubject,
            userLevel = userLevel,
            imageUri = imageUri,
            explanationStyle = explanationStyle
        ).answer
    }

    suspend fun generateSolutionWithStatus(
        userId: String,
        questionText: String,
        selectedSubject: String?,
        userLevel: String,
        imageUri: String?,
        explanationStyle: String?
    ): SolutionResult = withContext(Dispatchers.IO) {
        ContentSafetyFilter.validateRequest(userId, questionText)

        val apiKey = sessionManager.getGeminiApiKey().trim()
        if (apiKey.length < 20) {
            val fallback = localEngine.generateSolution(
                userId, questionText, selectedSubject, userLevel, imageUri, explanationStyle
            )
            return@withContext SolutionResult(
                answer = fallback,
                usedCloudGemini = false,
                fallbackReason = if (!imageUri.isNullOrBlank()) {
                    "Offline mode (add a Gemini API Key in Profile to enable Cloud Vision)"
                } else {
                    null
                }
            )
        }

        val base64Image = if (!imageUri.isNullOrBlank()) {
            ImageUtils.encodeUriToBase64Jpeg(context, Uri.parse(imageUri))
        } else {
            null
        }

        if (!imageUri.isNullOrBlank() && base64Image == null && questionText.isBlank()) {
            val fallback = localEngine.generateSolution(
                userId, "Unable to read attached image file", selectedSubject, userLevel, imageUri, explanationStyle
            )
            return@withContext SolutionResult(
                answer = fallback,
                usedCloudGemini = false,
                fallbackReason = "Unable to read attached image data"
            )
        }

        try {
            val prompt = buildAcademicPrompt(
                questionText = questionText,
                selectedSubject = selectedSubject,
                userLevel = userLevel,
                explanationStyle = explanationStyle,
                hasImage = base64Image != null
            )
            val requestBodyJson = buildInteractionsRequestBody(prompt, base64Image)

            val primaryUrl = "$INTERACTIONS_URL?key=$apiKey"
            val request = Request.Builder()
                .url(primaryUrl)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Api-Revision", API_REVISION)
                .addHeader("Content-Type", "application/json")
                .post(requestBodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            var primaryResponseBody = ""
            var primarySuccess = false
            var lastErrorMsg = "API key or endpoint error"

            try {
                client.newCall(request).execute().use { response ->
                    primaryResponseBody = response.body?.string().orEmpty()
                    primarySuccess = response.isSuccessful
                    if (!primarySuccess) {
                        lastErrorMsg = extractApiErrorMessage(primaryResponseBody, response.code)
                    }
                }
            } catch (e: Exception) {
                primarySuccess = false
                lastErrorMsg = "Network error (${e.javaClass.simpleName})"
            }

            if (primarySuccess) {
                val parsedQA = parseGeminiResponse(primaryResponseBody, questionText, imageUri, userId, userLevel)
                if (parsedQA != null) {
                    return@withContext SolutionResult(
                        answer = parsedQA,
                        usedCloudGemini = true
                    )
                }
            }

            // Secondary Fallback: Standard Gemini generateContent endpoint
            val fallbackUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
            val generateContentBody = buildGenerateContentRequestBody(prompt, base64Image)
            val fallbackRequest = Request.Builder()
                .url(fallbackUrl)
                .addHeader("x-goog-api-key", apiKey)
                .addHeader("Content-Type", "application/json")
                .post(generateContentBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            try {
                client.newCall(fallbackRequest).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val parsedQA = parseGeminiResponse(responseBody, questionText, imageUri, userId, userLevel)
                        if (parsedQA != null) {
                            return@withContext SolutionResult(
                                answer = parsedQA,
                                usedCloudGemini = true
                            )
                        }
                    } else {
                        lastErrorMsg = extractApiErrorMessage(responseBody, response.code)
                    }
                }
            } catch (e: Exception) {
                // Ignore fallback exception
            }

            val fallback = localEngine.generateSolution(
                userId, questionText, selectedSubject, userLevel, imageUri, explanationStyle
            )
            return@withContext SolutionResult(
                answer = fallback,
                usedCloudGemini = false,
                fallbackReason = "Gemini API ($lastErrorMsg) — switched to Offline Engine"
            )
        } catch (e: Exception) {
            val fallback = localEngine.generateSolution(
                userId, questionText, selectedSubject, userLevel, imageUri, explanationStyle
            )
            return@withContext SolutionResult(
                answer = fallback,
                usedCloudGemini = false,
                fallbackReason = "Network error (${e.javaClass.simpleName}) — switched to Offline mode"
            )
        }
    }

    private fun extractApiErrorMessage(body: String, code: Int): String {
        return try {
            val errObj = JSONObject(body).optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty()
            if (msg.isNotBlank()) "HTTP $code: ${msg.take(90)}" else "HTTP $code"
        } catch (e: Exception) {
            "HTTP $code"
        }
    }

    private fun buildAcademicPrompt(
        questionText: String,
        selectedSubject: String?,
        userLevel: String,
        explanationStyle: String?,
        hasImage: Boolean
    ): String {
        val imageDirective = if (hasImage) {
            """
            An image of the student's homework/exercise is attached.
            Carefully inspect the image and read ALL printed text, handwritten writing, mathematical symbols, fractions, exponents, equations, diagrams, graphs, or tables directly from the image.
            If OCR text is also supplied below, treat it only as a rough hint and rely primarily on what you visually see in the image.
            Put a clean, complete transcription of the question in "extractedQuestion".
            """.trimIndent()
        } else {
            """Put the student's question in "extractedQuestion"."""
        }

        val questionSection = if (questionText.isNotBlank()) {
            questionText.trim()
        } else {
            "(No typed text provided — read the full problem directly from the attached image.)"
        }

        return """
            You are 'AI Study Mentor', an expert academic tutoring AI for middle school, high school, and university students.
            Respond in clear, natural English (preserving mathematical symbols, formulas, and standard notation).
            Student academic level: '$userLevel'.
            Preferred explanation style: '${explanationStyle ?: "Step-by-step Explanation"}'.
            Subject context: '${selectedSubject ?: "Auto-Detect"}'.

            $imageDirective

            Student Question / OCR Text:
            $questionSection
        """.trimIndent()
    }

    private fun buildInteractionsRequestBody(prompt: String, base64Image: String?): JSONObject {
        val inputArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("type", "text")
                    put("text", prompt)
                }
            )
            if (!base64Image.isNullOrBlank()) {
                put(
                    JSONObject().apply {
                        put("type", "image")
                        put("mime_type", "image/jpeg")
                        put("data", base64Image)
                    }
                )
            }
        }

        val schema = JSONObject().apply {
            put("type", "object")
            put(
                "properties",
                JSONObject().apply {
                    put("extractedQuestion", JSONObject().put("type", "string").put("description", "Clean transcription of the question from image or text."))
                    put("subject", JSONObject().put("type", "string").put("description", "Detected academic subject in English (e.g., Mathematics, Physics, Chemistry, Computer Science)."))
                    put("difficulty", JSONObject().put("type", "string").put("description", "Foundational, Intermediate, or Advanced."))
                    put("confidenceScore", JSONObject().put("type", "integer"))
                    put("finalAnswer", JSONObject().put("type", "string"))
                    put(
                        "steps",
                        JSONObject().apply {
                            put("type", "array")
                            put("items", JSONObject().put("type", "string"))
                        }
                    )
                    put("simplifiedExplanation", JSONObject().put("type", "string"))
                    put("alternativeMethod", JSONObject().put("type", "string"))
                    put("keyConcepts", JSONObject().put("type", "string"))
                    put("commonMistakes", JSONObject().put("type", "string"))
                    put("followUpQuestion", JSONObject().put("type", "string"))
                }
            )
            put(
                "required",
                JSONArray(
                    listOf(
                        "extractedQuestion",
                        "subject",
                        "difficulty",
                        "confidenceScore",
                        "finalAnswer",
                        "steps",
                        "simplifiedExplanation",
                        "alternativeMethod",
                        "keyConcepts",
                        "commonMistakes",
                        "followUpQuestion"
                    )
                )
            )
        }

        val responseFormat = JSONObject().apply {
            put("type", "text")
            put("mime_type", "application/json")
            put("schema", schema)
        }

        return JSONObject().apply {
            put("model", MODEL_ID)
            put("input", inputArray)
            put("response_format", responseFormat)
        }
    }

    private fun buildGenerateContentRequestBody(prompt: String, base64Image: String?): JSONObject {
        val partsArray = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            if (!base64Image.isNullOrBlank()) {
                put(
                    JSONObject().apply {
                        put(
                            "inline_data",
                            JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64Image)
                            }
                        )
                    }
                )
            }
        }

        val contentsArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", partsArray)
                }
            )
        }

        val schema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("extractedQuestion", JSONObject().put("type", "STRING"))
                    put("subject", JSONObject().put("type", "STRING"))
                    put("difficulty", JSONObject().put("type", "STRING"))
                    put("confidenceScore", JSONObject().put("type", "INTEGER"))
                    put("finalAnswer", JSONObject().put("type", "STRING"))
                    put(
                        "steps",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                        }
                    )
                    put("simplifiedExplanation", JSONObject().put("type", "STRING"))
                    put("alternativeMethod", JSONObject().put("type", "STRING"))
                    put("keyConcepts", JSONObject().put("type", "STRING"))
                    put("commonMistakes", JSONObject().put("type", "STRING"))
                    put("followUpQuestion", JSONObject().put("type", "STRING"))
                }
            )
            put(
                "required",
                JSONArray(
                    listOf(
                        "extractedQuestion",
                        "subject",
                        "difficulty",
                        "confidenceScore",
                        "finalAnswer",
                        "steps",
                        "simplifiedExplanation",
                        "alternativeMethod",
                        "keyConcepts",
                        "commonMistakes",
                        "followUpQuestion"
                    )
                )
            )
        }

        val generationConfig = JSONObject().apply {
            put("response_mime_type", "application/json")
            put("response_schema", schema)
        }

        return JSONObject().apply {
            put("contents", contentsArray)
            put("generationConfig", generationConfig)
        }
    }

    override fun getSimplifiedExplanation(qa: QuestionAnswer): String = localEngine.getSimplifiedExplanation(qa)
    override fun getAlternativeMethod(qa: QuestionAnswer): String = localEngine.getAlternativeMethod(qa)
    override fun getKeyConcepts(qa: QuestionAnswer): String = localEngine.getKeyConcepts(qa)
    override fun getCommonMistakes(qa: QuestionAnswer): String = localEngine.getCommonMistakes(qa)
    override fun getFollowUpPractice(qa: QuestionAnswer): String = localEngine.getFollowUpPractice(qa)
}
