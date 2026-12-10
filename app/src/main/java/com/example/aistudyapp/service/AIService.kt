package com.example.aistudyapp.service

import com.example.aistudyapp.data.model.QuestionAnswer

interface AIService {
    suspend fun generateSolution(
        userId: String,
        questionText: String,
        selectedSubject: String?,
        userLevel: String,
        imageUri: String? = null,
        explanationStyle: String? = null
    ): QuestionAnswer

    fun getSimplifiedExplanation(qa: QuestionAnswer): String
    fun getAlternativeMethod(qa: QuestionAnswer): String
    fun getKeyConcepts(qa: QuestionAnswer): String
    fun getCommonMistakes(qa: QuestionAnswer): String
    fun getFollowUpPractice(qa: QuestionAnswer): String
}
