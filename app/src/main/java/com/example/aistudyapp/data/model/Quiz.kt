package com.example.aistudyapp.data.model

data class QuizQuestion(
    val id: String,
    val subject: String,
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String
)

data class QuizResult(
    val id: String,
    val subject: String,
    val score: Int,
    val totalQuestions: Int,
    val xpEarned: Int,
    val timestamp: Long = System.currentTimeMillis()
)
