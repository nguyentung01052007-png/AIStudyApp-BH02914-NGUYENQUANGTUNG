package com.example.aistudyapp.data.model

data class QuestionAnswer(
    val id: String,
    val userId: String = "user_default",
    val questionText: String,
    val imageUri: String? = null,
    val subject: String,
    val difficulty: String = "Intermediate",
    val timestamp: Long = System.currentTimeMillis(),
    val confidenceScore: Int = 96,
    val finalAnswer: String,
    val stepsJson: String,
    val simplifiedExplanation: String = "",
    val alternativeMethod: String = "",
    val keyConcepts: String = "",
    val commonMistakes: String = "",
    val followUpQuestion: String = "",
    val userLevel: String = "High School",
    var isBookmarked: Boolean = false,
    var syncStatus: String = "SYNCED" // "SYNCED" or "PENDING_SYNC"
) {
    fun getStepsList(): List<String> {
        return if (stepsJson.startsWith("[")) {
            try {
                val jsonArray = org.json.JSONArray(stepsJson)
                val list = mutableListOf<String>()
                for (i in 0 until jsonArray.length()) {
                    list.add(jsonArray.getString(i))
                }
                list
            } catch (e: Exception) {
                stepsJson.split("\n---STEP---\n")
            }
        } else {
            stepsJson.split("\n---STEP---\n")
        }
    }
}
