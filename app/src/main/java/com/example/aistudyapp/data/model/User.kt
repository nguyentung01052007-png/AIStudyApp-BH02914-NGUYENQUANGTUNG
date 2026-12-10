package com.example.aistudyapp.data.model

data class User(
    val id: String = "user_default",
    val name: String = "Student",
    val email: String = "student@brightpath.edu",
    val password: String = "Password123!",
    val educationLevel: String = "High School (Grades 10 - 12)",
    val targetSubjects: String = "Math, Physics, Computer Science",
    val explanationStyle: String = "Step-by-step Explanation",
    val totalXp: Int = 450,
    val level: Int = 3,
    val streakDays: Int = 5,
    val questionsAskedCount: Int = 18,
    val quizzesCompletedCount: Int = 6,
    val accuracyRate: Int = 88
)
