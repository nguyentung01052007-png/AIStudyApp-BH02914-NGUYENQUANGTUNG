package com.example.aistudyapp.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.aistudyapp.data.model.QuestionAnswer
import com.example.aistudyapp.data.model.QuizResult
import com.example.aistudyapp.data.model.User

class StudyDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "aistudy_mentor.db"
        private const val DATABASE_VERSION = 4

        // Table User
        private const val TABLE_USER = "user_profile"
        private const val COL_USER_ID = "id"
        private const val COL_USER_NAME = "name"
        private const val COL_USER_EMAIL = "email"
        private const val COL_USER_PASSWORD = "password"
        private const val COL_USER_LEVEL_NAME = "education_level"
        private const val COL_USER_SUBJECTS = "target_subjects"
        private const val COL_USER_STYLE = "explanation_style"
        private const val COL_USER_XP = "total_xp"
        private const val COL_USER_LEVEL_NUM = "level"
        private const val COL_USER_STREAK = "streak_days"
        private const val COL_USER_QUESTIONS_COUNT = "questions_asked_count"
        private const val COL_USER_QUIZZES_COUNT = "quizzes_completed_count"
        private const val COL_USER_ACCURACY = "accuracy_rate"

        // Table QuestionAnswer
        private const val TABLE_QA = "questions_answers"
        private const val COL_QA_ID = "id"
        private const val COL_QA_USER_ID = "user_id"
        private const val COL_QA_QUESTION = "question_text"
        private const val COL_QA_IMAGE = "image_uri"
        private const val COL_QA_SUBJECT = "subject"
        private const val COL_QA_DIFFICULTY = "difficulty"
        private const val COL_QA_TIMESTAMP = "timestamp"
        private const val COL_QA_CONFIDENCE = "confidence_score"
        private const val COL_QA_FINAL_ANSWER = "final_answer"
        private const val COL_QA_STEPS_JSON = "steps_json"
        private const val COL_QA_SIMPLIFIED = "simplified_explanation"
        private const val COL_QA_ALTERNATIVE = "alternative_method"
        private const val COL_QA_KEY_CONCEPTS = "key_concepts"
        private const val COL_QA_MISTAKES = "common_mistakes"
        private const val COL_QA_FOLLOW_UP = "follow_up_question"
        private const val COL_QA_USER_LEVEL = "user_level"
        private const val COL_QA_BOOKMARKED = "is_bookmarked"
        private const val COL_QA_SYNC_STATUS = "sync_status"

        // Table QuizResult
        private const val TABLE_QUIZ = "quiz_results"
        private const val COL_QUIZ_ID = "id"
        private const val COL_QUIZ_USER_ID = "user_id"
        private const val COL_QUIZ_SUBJECT = "subject"
        private const val COL_QUIZ_SCORE = "score"
        private const val COL_QUIZ_TOTAL = "total_questions"
        private const val COL_QUIZ_XP = "xp_earned"
        private const val COL_QUIZ_TIMESTAMP = "timestamp"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createUserTable = """
            CREATE TABLE $TABLE_USER (
                $COL_USER_ID TEXT PRIMARY KEY,
                $COL_USER_NAME TEXT,
                $COL_USER_EMAIL TEXT UNIQUE,
                $COL_USER_PASSWORD TEXT,
                $COL_USER_LEVEL_NAME TEXT,
                $COL_USER_SUBJECTS TEXT,
                $COL_USER_STYLE TEXT,
                $COL_USER_XP INTEGER,
                $COL_USER_LEVEL_NUM INTEGER,
                $COL_USER_STREAK INTEGER,
                $COL_USER_QUESTIONS_COUNT INTEGER,
                $COL_USER_QUIZZES_COUNT INTEGER,
                $COL_USER_ACCURACY INTEGER
            )
        """.trimIndent()

        val createQATable = """
            CREATE TABLE $TABLE_QA (
                $COL_QA_ID TEXT PRIMARY KEY,
                $COL_QA_USER_ID TEXT,
                $COL_QA_QUESTION TEXT,
                $COL_QA_IMAGE TEXT,
                $COL_QA_SUBJECT TEXT,
                $COL_QA_DIFFICULTY TEXT,
                $COL_QA_TIMESTAMP INTEGER,
                $COL_QA_CONFIDENCE INTEGER,
                $COL_QA_FINAL_ANSWER TEXT,
                $COL_QA_STEPS_JSON TEXT,
                $COL_QA_SIMPLIFIED TEXT,
                $COL_QA_ALTERNATIVE TEXT,
                $COL_QA_KEY_CONCEPTS TEXT,
                $COL_QA_MISTAKES TEXT,
                $COL_QA_FOLLOW_UP TEXT,
                $COL_QA_USER_LEVEL TEXT,
                $COL_QA_BOOKMARKED INTEGER,
                $COL_QA_SYNC_STATUS TEXT
            )
        """.trimIndent()

        val createQuizTable = """
            CREATE TABLE $TABLE_QUIZ (
                $COL_QUIZ_ID TEXT PRIMARY KEY,
                $COL_QUIZ_USER_ID TEXT,
                $COL_QUIZ_SUBJECT TEXT,
                $COL_QUIZ_SCORE INTEGER,
                $COL_QUIZ_TOTAL INTEGER,
                $COL_QUIZ_XP INTEGER,
                $COL_QUIZ_TIMESTAMP INTEGER
            )
        """.trimIndent()

        db.execSQL(createUserTable)
        db.execSQL(createQATable)
        db.execSQL(createQuizTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_USER")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_QA")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_QUIZ")
            onCreate(db)
            return
        }
        if (oldVersion < 4) {
            // Migrate existing v3 profiles & seeded sample Q&As cleanly to English without wiping custom user data
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_LEVEL_NAME = 'Middle School (Grades 6 - 9)' WHERE $COL_USER_LEVEL_NAME LIKE '%THCS%'")
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_LEVEL_NAME = 'High School (Grades 10 - 12)' WHERE $COL_USER_LEVEL_NAME LIKE '%THPT%'")
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_LEVEL_NAME = 'College / University' WHERE $COL_USER_LEVEL_NAME LIKE '%Đại học%' OR $COL_USER_LEVEL_NAME LIKE '%Collage%'")
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_STYLE = 'Concise & Formulas' WHERE $COL_USER_STYLE LIKE '%Ngắn gọn%' OR $COL_USER_STYLE LIKE '%Short%'")
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_STYLE = 'Detailed & In-depth' WHERE $COL_USER_STYLE LIKE '%Chi tiết%' OR $COL_USER_STYLE LIKE '%Detailed%'")
            db.execSQL("UPDATE $TABLE_USER SET $COL_USER_STYLE = 'Step-by-step Explanation' WHERE $COL_USER_STYLE LIKE '%từng bước%' OR $COL_USER_STYLE LIKE '%Step by Step%'")
            db.execSQL("DELETE FROM $TABLE_QA WHERE $COL_QA_ID IN ('qa_001', 'qa_002', 'qa_003') AND ($COL_QA_QUESTION LIKE '%Giải phương trình%' OR $COL_QA_QUESTION LIKE '%Định luật%' OR $COL_QA_QUESTION LIKE '%Phân biệt%')")
        }
    }

    // -------------------------------------------------------------
    // USER PROFILE & AUTH (FR-AUTH, FR-SEC)
    // -------------------------------------------------------------

    fun saveUser(user: User) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USER_ID, user.id)
            put(COL_USER_NAME, user.name)
            put(COL_USER_EMAIL, user.email)
            put(COL_USER_PASSWORD, user.password)
            put(COL_USER_LEVEL_NAME, user.educationLevel)
            put(COL_USER_SUBJECTS, user.targetSubjects)
            put(COL_USER_STYLE, user.explanationStyle)
            put(COL_USER_XP, user.totalXp)
            put(COL_USER_LEVEL_NUM, user.level)
            put(COL_USER_STREAK, user.streakDays)
            put(COL_USER_QUESTIONS_COUNT, user.questionsAskedCount)
            put(COL_USER_QUIZZES_COUNT, user.quizzesCompletedCount)
            put(COL_USER_ACCURACY, user.accuracyRate)
        }
        db.insertWithOnConflict(TABLE_USER, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getUserById(userId: String): User? {
        val db = readableDatabase
        val cursor = db.query(TABLE_USER, null, "$COL_USER_ID = ?", arrayOf(userId), null, null, null)
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor)
        }
        cursor.close()
        return user
    }

    fun getUserByEmail(email: String): User? {
        val db = readableDatabase
        val cursor = db.query(TABLE_USER, null, "LOWER($COL_USER_EMAIL) = LOWER(?)", arrayOf(email.trim()), null, null, null)
        var user: User? = null
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor)
        }
        cursor.close()
        return user
    }

    fun getAnyUser(): User {
        val db = readableDatabase
        val cursor = db.query(TABLE_USER, null, null, null, null, null, null, "1")
        var user = User()
        if (cursor.moveToFirst()) {
            user = cursorToUser(cursor)
        }
        cursor.close()
        return user
    }

    private fun cursorToUser(cursor: android.database.Cursor): User {
        val idIdx = cursor.getColumnIndexOrThrow(COL_USER_ID)
        val nameIdx = cursor.getColumnIndexOrThrow(COL_USER_NAME)
        val emailIdx = cursor.getColumnIndexOrThrow(COL_USER_EMAIL)
        val pwdIdx = cursor.getColumnIndex(COL_USER_PASSWORD)
        val lvlNameIdx = cursor.getColumnIndexOrThrow(COL_USER_LEVEL_NAME)
        val subjIdx = cursor.getColumnIndexOrThrow(COL_USER_SUBJECTS)
        val styleIdx = cursor.getColumnIndexOrThrow(COL_USER_STYLE)
        val xpIdx = cursor.getColumnIndexOrThrow(COL_USER_XP)
        val lvlNumIdx = cursor.getColumnIndexOrThrow(COL_USER_LEVEL_NUM)
        val streakIdx = cursor.getColumnIndexOrThrow(COL_USER_STREAK)
        val qCountIdx = cursor.getColumnIndexOrThrow(COL_USER_QUESTIONS_COUNT)
        val quizCountIdx = cursor.getColumnIndexOrThrow(COL_USER_QUIZZES_COUNT)
        val accIdx = cursor.getColumnIndexOrThrow(COL_USER_ACCURACY)

        return User(
            id = cursor.getString(idIdx),
            name = cursor.getString(nameIdx),
            email = cursor.getString(emailIdx),
            password = if (pwdIdx != -1 && !cursor.isNull(pwdIdx)) cursor.getString(pwdIdx) else "Password123!",
            educationLevel = cursor.getString(lvlNameIdx),
            targetSubjects = cursor.getString(subjIdx),
            explanationStyle = cursor.getString(styleIdx),
            totalXp = cursor.getInt(xpIdx),
            level = cursor.getInt(lvlNumIdx),
            streakDays = cursor.getInt(streakIdx),
            questionsAskedCount = cursor.getInt(qCountIdx),
            quizzesCompletedCount = cursor.getInt(quizCountIdx),
            accuracyRate = cursor.getInt(accIdx)
        )
    }

    // -------------------------------------------------------------
    // QUESTION ANSWER WITH USER ISOLATION & OFFLINE/ONLINE SYNC
    // -------------------------------------------------------------

    fun saveQuestionAnswer(qa: QuestionAnswer) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_QA_ID, qa.id)
            put(COL_QA_USER_ID, qa.userId)
            put(COL_QA_QUESTION, qa.questionText)
            put(COL_QA_IMAGE, qa.imageUri)
            put(COL_QA_SUBJECT, qa.subject)
            put(COL_QA_DIFFICULTY, qa.difficulty)
            put(COL_QA_TIMESTAMP, qa.timestamp)
            put(COL_QA_CONFIDENCE, qa.confidenceScore)
            put(COL_QA_FINAL_ANSWER, qa.finalAnswer)
            put(COL_QA_STEPS_JSON, qa.stepsJson)
            put(COL_QA_SIMPLIFIED, qa.simplifiedExplanation)
            put(COL_QA_ALTERNATIVE, qa.alternativeMethod)
            put(COL_QA_KEY_CONCEPTS, qa.keyConcepts)
            put(COL_QA_MISTAKES, qa.commonMistakes)
            put(COL_QA_FOLLOW_UP, qa.followUpQuestion)
            put(COL_QA_USER_LEVEL, qa.userLevel)
            put(COL_QA_BOOKMARKED, if (qa.isBookmarked) 1 else 0)
            put(COL_QA_SYNC_STATUS, qa.syncStatus)
        }
        db.insertWithOnConflict(TABLE_QA, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getQuestionsByUserId(userId: String): List<QuestionAnswer> {
        val list = mutableListOf<QuestionAnswer>()
        val db = readableDatabase
        val cursor = db.query(TABLE_QA, null, "$COL_QA_USER_ID = ?", arrayOf(userId), null, null, "$COL_QA_TIMESTAMP DESC")
        if (cursor.moveToFirst()) {
            do {
                list.add(cursorToQA(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun getAllQuestionsAnswers(): List<QuestionAnswer> {
        val list = mutableListOf<QuestionAnswer>()
        val db = readableDatabase
        val cursor = db.query(TABLE_QA, null, null, null, null, null, "$COL_QA_TIMESTAMP DESC")
        if (cursor.moveToFirst()) {
            do {
                list.add(cursorToQA(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun getPendingSyncQuestions(userId: String): List<QuestionAnswer> {
        val list = mutableListOf<QuestionAnswer>()
        val db = readableDatabase
        val cursor = db.query(TABLE_QA, null, "$COL_QA_USER_ID = ? AND $COL_QA_SYNC_STATUS = ?", arrayOf(userId, "PENDING_SYNC"), null, null, null)
        if (cursor.moveToFirst()) {
            do {
                list.add(cursorToQA(cursor))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }

    fun markQuestionSynced(qaId: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_QA_SYNC_STATUS, "SYNCED")
        }
        db.update(TABLE_QA, values, "$COL_QA_ID = ?", arrayOf(qaId))
    }

    fun toggleBookmark(qaId: String): Boolean {
        val db = writableDatabase
        val cursor = db.query(TABLE_QA, arrayOf(COL_QA_BOOKMARKED), "$COL_QA_ID = ?", arrayOf(qaId), null, null, null)
        var newStatus = true
        if (cursor.moveToFirst()) {
            val currentStatus = cursor.getInt(0) == 1
            newStatus = !currentStatus
            val values = ContentValues().apply {
                put(COL_QA_BOOKMARKED, if (newStatus) 1 else 0)
                put(COL_QA_SYNC_STATUS, "PENDING_SYNC")
            }
            db.update(TABLE_QA, values, "$COL_QA_ID = ?", arrayOf(qaId))
        }
        cursor.close()
        return newStatus
    }

    fun deleteQuestionAnswer(qaId: String): Boolean {
        val db = writableDatabase
        val rows = db.delete(TABLE_QA, "$COL_QA_ID = ?", arrayOf(qaId))
        return rows > 0
    }

    private fun cursorToQA(cursor: android.database.Cursor): QuestionAnswer {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_ID))
        val userIdIdx = cursor.getColumnIndex(COL_QA_USER_ID)
        val userId = if (userIdIdx != -1 && !cursor.isNull(userIdIdx)) cursor.getString(userIdIdx) else "user_default"
        val question = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_QUESTION))
        val imageUri = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_IMAGE))
        val subject = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_SUBJECT))
        val diff = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_DIFFICULTY))
        val time = cursor.getLong(cursor.getColumnIndexOrThrow(COL_QA_TIMESTAMP))
        val conf = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QA_CONFIDENCE))
        val finalAns = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_FINAL_ANSWER))
        val steps = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_STEPS_JSON))
        val simp = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_SIMPLIFIED))
        val alt = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_ALTERNATIVE))
        val keys = cursor.getString(cursor.getColumnIndexOrThrow(COL_QA_KEY_CONCEPTS))

        val mistakesIdx = cursor.getColumnIndex(COL_QA_MISTAKES)
        val followUpIdx = cursor.getColumnIndex(COL_QA_FOLLOW_UP)
        val levelIdx = cursor.getColumnIndex(COL_QA_USER_LEVEL)
        val syncIdx = cursor.getColumnIndex(COL_QA_SYNC_STATUS)

        val mistakes = if (mistakesIdx != -1 && !cursor.isNull(mistakesIdx)) cursor.getString(mistakesIdx) else ""
        val followUp = if (followUpIdx != -1 && !cursor.isNull(followUpIdx)) cursor.getString(followUpIdx) else ""
        val level = if (levelIdx != -1 && !cursor.isNull(levelIdx)) cursor.getString(levelIdx) else "High School"
        val syncStatus = if (syncIdx != -1 && !cursor.isNull(syncIdx)) cursor.getString(syncIdx) else "SYNCED"

        val isBookmarked = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QA_BOOKMARKED)) == 1

        return QuestionAnswer(
            id = id,
            userId = userId,
            questionText = question,
            imageUri = imageUri,
            subject = subject,
            difficulty = diff,
            timestamp = time,
            confidenceScore = conf,
            finalAnswer = finalAns,
            stepsJson = steps,
            simplifiedExplanation = simp,
            alternativeMethod = alt,
            keyConcepts = keys,
            commonMistakes = mistakes,
            followUpQuestion = followUp,
            userLevel = level,
            isBookmarked = isBookmarked,
            syncStatus = syncStatus
        )
    }

    // -------------------------------------------------------------
    // QUIZ RESULTS
    // -------------------------------------------------------------

    fun saveQuizResult(result: QuizResult, userId: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_QUIZ_ID, result.id)
            put(COL_QUIZ_USER_ID, userId)
            put(COL_QUIZ_SUBJECT, result.subject)
            put(COL_QUIZ_SCORE, result.score)
            put(COL_QUIZ_TOTAL, result.totalQuestions)
            put(COL_QUIZ_XP, result.xpEarned)
            put(COL_QUIZ_TIMESTAMP, result.timestamp)
        }
        db.insert(TABLE_QUIZ, null, values)
    }

    fun calculateOverallQuizAccuracy(userId: String): Int {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT SUM($COL_QUIZ_SCORE), SUM($COL_QUIZ_TOTAL) FROM $TABLE_QUIZ WHERE $COL_QUIZ_USER_ID = ?", arrayOf(userId))
        var accuracy = 85
        if (cursor.moveToFirst()) {
            val totalScore = cursor.getInt(0)
            val totalQuestions = cursor.getInt(1)
            if (totalQuestions > 0) {
                accuracy = ((totalScore.toDouble() / totalQuestions) * 100).toInt()
            }
        }
        cursor.close()
        return accuracy
    }
}
