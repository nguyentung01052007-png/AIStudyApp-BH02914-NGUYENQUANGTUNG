package com.example.aistudyapp.data.repository

import android.content.Context
import com.example.aistudyapp.data.local.PasswordSecurity
import com.example.aistudyapp.data.local.SessionManager
import com.example.aistudyapp.data.local.StudyDatabaseHelper
import com.example.aistudyapp.data.model.Badge
import com.example.aistudyapp.data.model.QuestionAnswer
import com.example.aistudyapp.data.model.QuizQuestion
import com.example.aistudyapp.data.model.QuizResult
import com.example.aistudyapp.data.model.User
import com.example.aistudyapp.service.FirebaseCloudSync
import com.example.aistudyapp.service.GeminiAIService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.UUID

class StudyRepository(context: Context) {

    private val dbHelper = StudyDatabaseHelper(context)
    val sessionManager = SessionManager(context)
    val cloudSync = FirebaseCloudSync(context)
    val geminiService = GeminiAIService(context)
    private val scope = CoroutineScope(Dispatchers.IO)

    init {
        val existingQuestions = dbHelper.getAllQuestionsAnswers()
        if (existingQuestions.isEmpty()) {
            seedSampleData()
        }
    }

    private fun seedSampleData() {
        val existingDemoUser = dbHelper.getUserById("user_001")
        if (existingDemoUser == null) {
            val sampleUser = User(
                id = "user_001",
                name = "Tung Nguyen",
                email = "student@brightpath.edu",
                password = PasswordSecurity.hashPassword("Password123!"),
                educationLevel = "High School (Grades 10 - 12)",
                targetSubjects = "Math, Physics, Computer Science",
                explanationStyle = "Step-by-step Explanation",
                totalXp = 750,
                level = 4,
                streakDays = 6,
                questionsAskedCount = 14,
                quizzesCompletedCount = 5,
                accuracyRate = 92
            )
            dbHelper.saveUser(sampleUser)
        }

        val activeUserId = sessionManager.getActiveUserId() ?: "user_001"
        val sampleOwnerId = if (existingDemoUser != null) activeUserId else "user_001"

        val sample1 = QuestionAnswer(
            id = "qa_001",
            userId = sampleOwnerId,
            questionText = "Solve the quadratic equation 2x² + 5x - 3 = 0 using the quadratic formula.",
            subject = "Mathematics",
            difficulty = "Intermediate",
            timestamp = System.currentTimeMillis() - 86400000,
            confidenceScore = 98,
            finalAnswer = "Solutions: x₁ = 0.5 and x₂ = -3",
            stepsJson = JSONArray().apply {
                put("Step 1: Identify coefficients: a = 2, b = 5, c = -3.")
                put("Step 2: Compute the discriminant: Δ = b² - 4ac = 5² - 4(2)(-3) = 25 + 24 = 49.")
                put("Step 3: Since Δ > 0, there are two distinct real roots with √49 = 7.")
                put("Step 4: Calculate x₁ = (-5 + 7)/4 = 0.5 and x₂ = (-5 - 7)/4 = -3.")
            }.toString(),
            simplifiedExplanation = "Plug a, b, and c into the discriminant formula. Since √49 = 7, you get x = 0.5 and x = -3.",
            alternativeMethod = "Factoring: 2x² + 5x - 3 = (2x - 1)(x + 3) = 0 => x = 0.5 or x = -3.",
            keyConcepts = "Discriminant (Δ), Quadratic Formula, Vieta's Formulas",
            commonMistakes = "Sign error when multiplying -4ac with negative c.",
            followUpQuestion = "Try solving x² - 4x + 4 = 0 and observe what happens when Δ = 0!",
            userLevel = "High School",
            isBookmarked = true,
            syncStatus = "SYNCED"
        )

        val sample2 = QuestionAnswer(
            id = "qa_002",
            userId = sampleOwnerId,
            questionText = "State and derive Newton's Second Law of Motion (F = ma).",
            subject = "Physics",
            difficulty = "Foundational",
            timestamp = System.currentTimeMillis() - 172800000,
            confidenceScore = 96,
            finalAnswer = "Net force equals mass times acceleration: F = m · a.",
            stepsJson = JSONArray().apply {
                put("Step 1: Newton's Second Law states that net force equals the rate of change of momentum: F = dp/dt.")
                put("Step 2: Momentum is defined as p = m · v, so F = d(mv)/dt.")
                put("Step 3: When mass m is constant over time, F = m · (dv/dt).")
                put("Step 4: Since acceleration a = dv/dt, we obtain the classic formula F = m · a.")
            }.toString(),
            simplifiedExplanation = "Heavier objects require proportionally more force to achieve the same acceleration.",
            alternativeMethod = "Dimensional analysis: [F] = kg · m/s² = Mass · Acceleration.",
            keyConcepts = "Momentum, Force, Acceleration, Inertia",
            commonMistakes = "Forgetting to convert mass to standard SI kilograms (kg).",
            followUpQuestion = "A 4 kg object experiences a 20 N force from rest. What is its velocity after 3 s?",
            userLevel = "High School",
            isBookmarked = false,
            syncStatus = "SYNCED"
        )

        val sample3 = QuestionAnswer(
            id = "qa_003",
            userId = sampleOwnerId,
            questionText = "Compare TCP and UDP protocols in computer networking.",
            subject = "Computer Science",
            difficulty = "Intermediate",
            timestamp = System.currentTimeMillis() - 259200000,
            confidenceScore = 99,
            finalAnswer = "TCP is connection-oriented and reliable/ordered, whereas UDP is connectionless, low-overhead, and best-effort.",
            stepsJson = JSONArray().apply {
                put("Step 1: TCP establishes a session via a 3-way handshake (SYN, SYN-ACK, ACK) before sending data.")
                put("Step 2: TCP enforces flow control, packet retransmission, and in-order delivery.")
                put("Step 3: UDP sends datagrams directly without a handshake or retransmission guarantees.")
                put("Step 4: Use cases: TCP for Web (HTTP/HTTPS), Email, File Transfer; UDP for Video Streaming, Online Gaming, VoIP.")
            }.toString(),
            simplifiedExplanation = "TCP is like registered mail with delivery confirmation; UDP is like a live broadcast focused on speed.",
            alternativeMethod = "Compare header overhead: TCP uses a 20-byte header while UDP uses only 8 bytes.",
            keyConcepts = "OSI Model, Transport Layer, 3-Way Handshake",
            commonMistakes = "Assuming UDP is rarely used because it lacks reliability guarantees.",
            followUpQuestion = "Do DNS and DHCP typically use TCP or UDP, and why?",
            userLevel = "College",
            isBookmarked = true,
            syncStatus = "SYNCED"
        )

        dbHelper.saveQuestionAnswer(sample1)
        dbHelper.saveQuestionAnswer(sample2)
        dbHelper.saveQuestionAnswer(sample3)
    }

    // -------------------------------------------------------------
    // AUTHENTICATION & MULTI-USER SYSTEM
    // -------------------------------------------------------------

    fun registerUser(name: String, email: String, rawPassword: String): Boolean {
        val existing = dbHelper.getUserByEmail(email)
        if (existing != null) {
            return false
        }
        val hashedPassword = PasswordSecurity.hashPassword(rawPassword)
        val newUserId = "user_" + UUID.randomUUID().toString().substring(0, 8)
        val newUser = User(
            id = newUserId,
            name = name,
            email = email,
            password = hashedPassword,
            educationLevel = "High School (Grades 10 - 12)",
            targetSubjects = "Math, Physics, Computer Science",
            explanationStyle = "Step-by-step Explanation",
            totalXp = 100,
            level = 1,
            streakDays = 1,
            questionsAskedCount = 0,
            quizzesCompletedCount = 0,
            accuracyRate = 100
        )
        dbHelper.saveUser(newUser)
        sessionManager.createLoginSession(newUserId, email, name)
        return true
    }

    fun loginUser(email: String, rawPassword: String): User? {
        val user = dbHelper.getUserByEmail(email)
        if (user != null) {
            val isMatch = PasswordSecurity.verifyPassword(rawPassword, user.password)
            if (isMatch) {
                sessionManager.createLoginSession(user.id, user.email, user.name)
                scope.launch {
                    cloudSync.syncPendingQuestions(user.id)
                }
                return user
            }
        }
        return null
    }

    fun logout() {
        sessionManager.logout()
    }

    fun getUser(): User {
        val activeUserId = sessionManager.getActiveUserId()
        if (!activeUserId.isNullOrBlank()) {
            val user = dbHelper.getUserById(activeUserId)
            if (user != null) return user
        }
        return dbHelper.getAnyUser()
    }

    fun updateUserProfile(name: String, email: String, level: String, subjects: String, style: String) {
        val currentUser = getUser()
        val updatedUser = currentUser.copy(
            name = if (name.isNotBlank()) name else currentUser.name,
            email = if (email.isNotBlank()) email else currentUser.email,
            educationLevel = level,
            targetSubjects = subjects,
            explanationStyle = style
        )
        dbHelper.saveUser(updatedUser)
        sessionManager.createLoginSession(updatedUser.id, updatedUser.email, updatedUser.name)
    }

    fun addXp(amount: Int) {
        val user = getUser()
        val newXp = user.totalXp + amount
        val newLevel = (newXp / 200) + 1
        dbHelper.saveUser(user.copy(totalXp = newXp, level = newLevel))
    }

    fun incrementQuestionsAsked() {
        val user = getUser()
        dbHelper.saveUser(user.copy(questionsAskedCount = user.questionsAskedCount + 1))
    }

    // -------------------------------------------------------------
    // QUESTION ANSWER WITH HYBRID OFFLINE/ONLINE SYNC
    // -------------------------------------------------------------

    fun saveQuestionAnswer(qa: QuestionAnswer) {
        dbHelper.saveQuestionAnswer(qa)
        incrementQuestionsAsked()
        addXp(30)

        scope.launch {
            cloudSync.uploadQuestionDirect(qa)
        }
    }

    fun getQuestionsAnswers(): List<QuestionAnswer> {
        val user = getUser()
        val questions = dbHelper.getQuestionsByUserId(user.id)
        if (questions.isEmpty()) {
            seedSampleQuestionsForUser(user.id)
            return dbHelper.getQuestionsByUserId(user.id)
        }
        return questions
    }

    private fun seedSampleQuestionsForUser(ownerId: String) {
        val sample1 = QuestionAnswer(
            id = "qa_001_$ownerId",
            userId = ownerId,
            questionText = "Solve the quadratic equation 2x² + 5x - 3 = 0 using the quadratic formula.",
            subject = "Mathematics",
            difficulty = "Intermediate",
            timestamp = System.currentTimeMillis() - 86400000,
            confidenceScore = 98,
            finalAnswer = "Solutions: x₁ = 0.5 and x₂ = -3",
            stepsJson = JSONArray().apply {
                put("Step 1: Identify coefficients: a = 2, b = 5, c = -3.")
                put("Step 2: Compute the discriminant: Δ = b² - 4ac = 5² - 4(2)(-3) = 25 + 24 = 49.")
                put("Step 3: Since Δ > 0, there are two distinct real roots with √49 = 7.")
                put("Step 4: Calculate x₁ = (-5 + 7)/4 = 0.5 and x₂ = (-5 - 7)/4 = -3.")
            }.toString(),
            simplifiedExplanation = "Plug a, b, and c into the discriminant formula. Since √49 = 7, you get x = 0.5 and x = -3.",
            alternativeMethod = "Factoring: 2x² + 5x - 3 = (2x - 1)(x + 3) = 0 => x = 0.5 or x = -3.",
            keyConcepts = "Discriminant (Δ), Quadratic Formula, Vieta's Formulas",
            commonMistakes = "Sign error when multiplying -4ac with negative c.",
            followUpQuestion = "Try solving x² - 4x + 4 = 0 and observe what happens when Δ = 0!",
            userLevel = "High School",
            isBookmarked = true,
            syncStatus = "SYNCED"
        )

        val sample2 = QuestionAnswer(
            id = "qa_002_$ownerId",
            userId = ownerId,
            questionText = "State and derive Newton's Second Law of Motion (F = ma).",
            subject = "Physics",
            difficulty = "Foundational",
            timestamp = System.currentTimeMillis() - 172800000,
            confidenceScore = 96,
            finalAnswer = "Net force equals mass times acceleration: F = m · a.",
            stepsJson = JSONArray().apply {
                put("Step 1: Newton's Second Law states that net force equals the rate of change of momentum: F = dp/dt.")
                put("Step 2: Momentum is defined as p = m · v, so F = d(mv)/dt.")
                put("Step 3: When mass m is constant over time, F = m · (dv/dt).")
                put("Step 4: Since acceleration a = dv/dt, we obtain the classic formula F = m · a.")
            }.toString(),
            simplifiedExplanation = "Heavier objects require proportionally more force to achieve the same acceleration.",
            alternativeMethod = "Dimensional analysis: [F] = kg · m/s² = Mass · Acceleration.",
            keyConcepts = "Momentum, Force, Acceleration, Inertia",
            commonMistakes = "Forgetting to convert mass to standard SI kilograms (kg).",
            followUpQuestion = "A 4 kg object experiences a 20 N force from rest. What is its velocity after 3 s?",
            userLevel = "High School",
            isBookmarked = false,
            syncStatus = "SYNCED"
        )

        val sample3 = QuestionAnswer(
            id = "qa_003_$ownerId",
            userId = ownerId,
            questionText = "Compare TCP and UDP protocols in computer networking.",
            subject = "Computer Science",
            difficulty = "Intermediate",
            timestamp = System.currentTimeMillis() - 259200000,
            confidenceScore = 99,
            finalAnswer = "TCP is connection-oriented and reliable/ordered, whereas UDP is connectionless, low-overhead, and best-effort.",
            stepsJson = JSONArray().apply {
                put("Step 1: TCP establishes a session via a 3-way handshake (SYN, SYN-ACK, ACK) before sending data.")
                put("Step 2: TCP enforces flow control, packet retransmission, and in-order delivery.")
                put("Step 3: UDP sends datagrams directly without a handshake or retransmission guarantees.")
                put("Step 4: Use cases: TCP for Web (HTTP/HTTPS), Email, File Transfer; UDP for Video Streaming, Online Gaming, VoIP.")
            }.toString(),
            simplifiedExplanation = "TCP is like registered mail with delivery confirmation; UDP is like a live broadcast focused on speed.",
            alternativeMethod = "Compare header overhead: TCP uses a 20-byte header while UDP uses only 8 bytes.",
            keyConcepts = "OSI Model, Transport Layer, 3-Way Handshake",
            commonMistakes = "Assuming UDP is rarely used because it lacks reliability guarantees.",
            followUpQuestion = "Do DNS and DHCP typically use TCP or UDP, and why?",
            userLevel = "College",
            isBookmarked = true,
            syncStatus = "SYNCED"
        )

        dbHelper.saveQuestionAnswer(sample1)
        dbHelper.saveQuestionAnswer(sample2)
        dbHelper.saveQuestionAnswer(sample3)
    }

    fun toggleBookmark(qaId: String): Boolean {
        val status = dbHelper.toggleBookmark(qaId)
        val user = getUser()
        scope.launch {
            cloudSync.syncPendingQuestions(user.id)
        }
        return status
    }

    fun deleteQuestionAnswer(qaId: String): Boolean = dbHelper.deleteQuestionAnswer(qaId)

    fun recordQuizCompletion(result: QuizResult) {
        val user = getUser()
        dbHelper.saveQuizResult(result, user.id)
        val newQuizCount = user.quizzesCompletedCount + 1
        val updatedAccuracy = dbHelper.calculateOverallQuizAccuracy(user.id)
        dbHelper.saveUser(user.copy(quizzesCompletedCount = newQuizCount, accuracyRate = updatedAccuracy))
        addXp(result.xpEarned)
    }

    fun getAIRecommendation(): String {
        val user = getUser()
        val questions = getQuestionsAnswers()
        val mostAskedSubject = if (questions.isNotEmpty()) {
            questions.groupBy { it.subject }.maxByOrNull { it.value.size }?.key ?: "Mathematics"
        } else {
            "Mathematics"
        }
        val syncNote = if (cloudSync.isOnline()) "Cloud & Firebase Sync Connected" else "Offline Mode (Saved safely on device)"
        return "Today's study tip: You're making great progress in $mostAskedSubject! Try a quick practice quiz to boost accuracy and keep your ${user.streakDays}-day streak going. ($syncNote)"
    }

    fun getBadges(): List<Badge> {
        val user = getUser()
        return listOf(
            Badge(
                id = "b1",
                title = "Curious Mind",
                description = "Ask your first academic question to AI Study Mentor",
                iconName = "ic_sparkles",
                isUnlocked = user.questionsAskedCount >= 1,
                progress = "${minOf(user.questionsAskedCount, 1)}/1"
            ),
            Badge(
                id = "b2",
                title = "Active Explorer",
                description = "Ask 10+ study questions via text or cropped photos",
                iconName = "ic_school",
                isUnlocked = user.questionsAskedCount >= 10,
                progress = "${minOf(user.questionsAskedCount, 10)}/10"
            ),
            Badge(
                id = "b3",
                title = "Consistency Flame",
                description = "Maintain a study streak of 5 days or more",
                iconName = "ic_fire",
                isUnlocked = user.streakDays >= 5,
                progress = "${minOf(user.streakDays, 5)}/5 days"
            ),
            Badge(
                id = "b4",
                title = "Quiz Master",
                description = "Complete 5 AI practice quizzes",
                iconName = "ic_check_circle",
                isUnlocked = user.quizzesCompletedCount >= 5,
                progress = "${minOf(user.quizzesCompletedCount, 5)}/5 quizzes"
            ),
            Badge(
                id = "b5",
                title = "Scholar Level 4",
                description = "Reach Level 4 with over 600 XP earned",
                iconName = "ic_shield_check",
                isUnlocked = user.totalXp >= 600,
                progress = "${minOf(user.totalXp, 600)}/600 XP"
            ),
            Badge(
                id = "b6",
                title = "Knowledge Ambassador",
                description = "Earn 1000+ XP across study subjects",
                iconName = "ic_sparkles",
                isUnlocked = user.totalXp >= 1000,
                progress = "${minOf(user.totalXp, 1000)}/1000 XP"
            )
        )
    }

    fun getSampleQuizzes(subject: String): List<QuizQuestion> {
        val sub = subject.lowercase()
        return when {
            sub.contains("math") || sub.contains("toán") -> listOf(
                QuizQuestion(
                    id = "m1",
                    subject = "Mathematics",
                    questionText = "What is the derivative of f(x) = 3x³ - 4x + 7?",
                    options = listOf("f'(x) = 9x² - 4", "f'(x) = 9x³ - 4", "f'(x) = 6x² - 4x", "f'(x) = 3x² - 4"),
                    correctOptionIndex = 0,
                    explanation = "Apply the power rule d/dx(xⁿ) = n·xⁿ⁻¹: (3x³)' = 9x², (-4x)' = -4, and (7)' = 0, giving f'(x) = 9x² - 4."
                ),
                QuizQuestion(
                    id = "m2",
                    subject = "Mathematics",
                    questionText = "Solve log₂(x) + log₂(4) = 5 for x:",
                    options = listOf("x = 4", "x = 8", "x = 16", "x = 32"),
                    correctOptionIndex = 1,
                    explanation = "Using the product rule of logarithms: log₂(4x) = 5 <=> 4x = 2⁵ = 32, so x = 32 / 4 = 8."
                ),
                QuizQuestion(
                    id = "m3",
                    subject = "Mathematics",
                    questionText = "Evaluate the indefinite integral I = ∫ 2x dx:",
                    options = listOf("x² + C", "2x² + C", "x + C", "x²/2 + C"),
                    correctOptionIndex = 0,
                    explanation = "Using the reverse power rule: ∫ 2x dx = 2 · (x² / 2) + C = x² + C."
                )
            )
            sub.contains("physic") || sub.contains("vật lý") -> listOf(
                QuizQuestion(
                    id = "p1",
                    subject = "Physics",
                    questionText = "A 5 kg object accelerates at 3 m/s². What is the net force acting on it?",
                    options = listOf("8 N", "15 N", "1.67 N", "45 N"),
                    correctOptionIndex = 1,
                    explanation = "By Newton's Second Law: F = m · a = 5 kg · 3 m/s² = 15 N."
                ),
                QuizQuestion(
                    id = "p2",
                    subject = "Physics",
                    questionText = "Which formula represents translational kinetic energy?",
                    options = listOf("KE = m·g·h", "KE = 1/2 · m · v²", "KE = F · s", "KE = m · v"),
                    correctOptionIndex = 1,
                    explanation = "Kinetic energy of a mass m moving at speed v is KE = 1/2 · m · v²."
                )
            )
            sub.contains("chem") || sub.contains("hóa") -> listOf(
                QuizQuestion(
                    id = "ch1",
                    subject = "Chemistry",
                    questionText = "A solution with pH = 3 is classified as:",
                    options = listOf("Basic", "Acidic", "Neutral", "A salt"),
                    correctOptionIndex = 1,
                    explanation = "On the pH scale at 25°C, pH < 7 is acidic, pH = 7 is neutral, and pH > 7 is basic."
                ),
                QuizQuestion(
                    id = "ch2",
                    subject = "Chemistry",
                    questionText = "What is the approximate molar mass of water (H₂O)?",
                    options = listOf("16 g/mol", "18 g/mol", "20 g/mol", "17 g/mol"),
                    correctOptionIndex = 1,
                    explanation = "M(H₂O) = 2 · M(H) + M(O) = 2 · 1 + 16 = 18 g/mol."
                )
            )
            sub.contains("cs") || sub.contains("computer") || sub.contains("tin") -> listOf(
                QuizQuestion(
                    id = "c1",
                    subject = "Computer Science",
                    questionText = "What is the average/worst-case lookup time complexity in a balanced Binary Search Tree (BST)?",
                    options = listOf("O(1)", "O(n)", "O(log n)", "O(n log n)"),
                    correctOptionIndex = 2,
                    explanation = "In a balanced BST, each comparison halves the remaining search space, giving O(log n) time."
                ),
                QuizQuestion(
                    id = "c2",
                    subject = "Computer Science",
                    questionText = "Which HTTP status code indicates a resource was Not Found?",
                    options = listOf("200 OK", "401 Unauthorized", "404 Not Found", "500 Server Error"),
                    correctOptionIndex = 2,
                    explanation = "HTTP status 404 Not Found means the server cannot find the requested resource."
                )
            )
            else -> listOf(
                QuizQuestion(
                    id = "g1",
                    subject = subject,
                    questionText = "Which plant cell organelle performs photosynthesis?",
                    options = listOf("Mitochondrion", "Chloroplast", "Vacuole", "Nucleus"),
                    correctOptionIndex = 1,
                    explanation = "Chloroplasts contain chlorophyll, which absorbs light energy to drive photosynthesis."
                ),
                QuizQuestion(
                    id = "g2",
                    subject = subject,
                    questionText = "What is the area formula for a circle with radius R?",
                    options = listOf("A = 2πR", "A = πR²", "A = 4πR²", "A = πR"),
                    correctOptionIndex = 1,
                    explanation = "The area of a circle with radius R is A = π · R²."
                )
            )
        }
    }
}
