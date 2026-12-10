package com.example.aistudyapp.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.aistudyapp.data.local.SessionManager
import com.example.aistudyapp.data.local.StudyDatabaseHelper
import com.example.aistudyapp.data.model.QuestionAnswer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class FirebaseCloudSync(private val context: Context) {

    private val dbHelper = StudyDatabaseHelper(context)
    private val sessionManager = SessionManager(context)

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun isOnline(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun syncPendingQuestions(userId: String) = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            // Keep in local SQLite, wait for network (FR-OFF-03, FR-OFF-04)
            return@withContext
        }

        val pendingList = dbHelper.getPendingSyncQuestions(userId)
        if (pendingList.isEmpty()) return@withContext

        for (qa in pendingList) {
            if (uploadQuestionToFirebase(qa)) {
                dbHelper.markQuestionSynced(qa.id)
            }
        }
    }

    suspend fun uploadQuestionDirect(qa: QuestionAnswer) = withContext(Dispatchers.IO) {
        if (!isOnline()) return@withContext
        if (uploadQuestionToFirebase(qa)) {
            dbHelper.markQuestionSynced(qa.id)
        }
    }

    private fun uploadQuestionToFirebase(qa: QuestionAnswer): Boolean {
        val projectId = sessionManager.getFirebaseProjectId()
        return try {
            val jsonPayload = JSONObject().apply {
                put("id", qa.id)
                put("userId", qa.userId)
                put("questionText", qa.questionText)
                put("subject", qa.subject)
                put("difficulty", qa.difficulty)
                put("timestamp", qa.timestamp)
                put("confidenceScore", qa.confidenceScore)
                put("finalAnswer", qa.finalAnswer)
                put("stepsJson", qa.stepsJson)
                put("simplifiedExplanation", qa.simplifiedExplanation)
                put("alternativeMethod", qa.alternativeMethod)
                put("keyConcepts", qa.keyConcepts)
                put("commonMistakes", qa.commonMistakes)
                put("followUpQuestion", qa.followUpQuestion)
                put("userLevel", qa.userLevel)
                put("isBookmarked", qa.isBookmarked)
            }

            // Push to Firebase Realtime Database endpoint
            val url = "https://$projectId-default-rtdb.firebaseio.com/users/${qa.userId}/questions/${qa.id}.json"
            val request = Request.Builder()
                .url(url)
                .put(jsonPayload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                response.isSuccessful
            }
        } catch (e: Exception) {
            // Leave in SQLite as PENDING_SYNC on network failure
            false
        }
    }
}
