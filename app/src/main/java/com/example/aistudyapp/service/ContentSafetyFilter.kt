package com.example.aistudyapp.service

import java.util.concurrent.ConcurrentHashMap

object ContentSafetyFilter {

    private val userLastRequestTime = ConcurrentHashMap<String, Long>()
    private const val MIN_REQUEST_INTERVAL_MS = 500L // Rate limit: 500ms between question submissions

    private val forbiddenKeywords = listOf(
        "abuse", "hack", "malware", "exploit", "spam", "violence", "threat", "hate"
    )

    class SafetyViolationException(message: String) : Exception(message)
    class RateLimitException(message: String) : Exception(message)

    @Throws(SafetyViolationException::class, RateLimitException::class)
    fun validateRequest(userId: String, prompt: String) {
        // 1. Rate Limiting Check (FR12)
        val now = System.currentTimeMillis()
        val lastTime = userLastRequestTime[userId] ?: 0L
        if (now - lastTime < MIN_REQUEST_INTERVAL_MS) {
            throw RateLimitException("Please wait a moment before asking another question (Rate limit active).")
        }
        userLastRequestTime[userId] = now

        // 2. Abusive / Content Moderation Filter (FR12)
        val lowerPrompt = prompt.lowercase()
        for (keyword in forbiddenKeywords) {
            if (lowerPrompt.contains(keyword)) {
                throw SafetyViolationException("Your question contains content that violates our academic integrity & safety policy.")
            }
        }
    }
}
