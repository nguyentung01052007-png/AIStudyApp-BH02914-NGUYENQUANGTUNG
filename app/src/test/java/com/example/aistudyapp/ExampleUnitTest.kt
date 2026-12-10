package com.example.aistudyapp

import com.example.aistudyapp.service.AIStudyEngine
import com.example.aistudyapp.service.ContentSafetyFilter
import com.example.aistudyapp.service.GeminiAIService
import com.example.aistudyapp.service.ImageUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun aiStudyEngine_generatesSolution_withoutRateLimitException() = runBlocking {
        val engine = AIStudyEngine()
        val solution = engine.generateSolution(
            userId = "test_user_01",
            questionText = "Giải phương trình 2x + 4 = 10",
            selectedSubject = "Toán học",
            userLevel = "THPT (Lớp 10-12)"
        )

        assertNotNull(solution)
        assertEquals("test_user_01", solution.userId)
        assertTrue(solution.finalAnswer.isNotBlank())
        assertEquals("Toán học", solution.subject)
    }

    @Test
    fun aiStudyEngine_solvesArithmetic_fromOcrText() = runBlocking {
        val engine = AIStudyEngine()
        val solution = engine.generateSolution(
            userId = "test_user_02",
            questionText = "Câu 1: Tính 2 + 2 = ?",
            selectedSubject = "Tự động nhận diện (Auto-Detect)",
            userLevel = "THPT (Cấp 3: Lớp 10 - 12)"
        )

        assertNotNull(solution)
        assertEquals("Toán học (Mathematics)", solution.subject)
        assertEquals("2 + 2 = 4", solution.finalAnswer)
        assertTrue(solution.getStepsList().size >= 3)
    }

    @Test
    fun aiStudyEngine_solvesLinearEquation_withOcrPrefix() = runBlocking {
        val engine = AIStudyEngine()
        val solution = engine.generateSolution(
            userId = "test_user_03",
            questionText = "Bài 2: Giải phương trình 2x + 4 = 10",
            selectedSubject = "Tự động nhận diện (Auto-Detect)",
            userLevel = "THPT (Cấp 3: Lớp 10 - 12)"
        )

        assertNotNull(solution)
        assertEquals("Toán học (Mathematics)", solution.subject)
        assertTrue(solution.finalAnswer.contains("x = 3"))
    }

    @Test
    fun aiStudyEngine_solvesQuadraticEquation_realRoots() = runBlocking {
        val engine = AIStudyEngine()
        val solution = engine.generateSolution(
            userId = "test_user_04",
            questionText = "x² - 5x + 6 = 0",
            selectedSubject = "Tự động nhận diện (Auto-Detect)",
            userLevel = "THPT"
        )

        assertEquals("Toán học (Mathematics)", solution.subject)
        assertTrue(solution.finalAnswer.contains("3"))
        assertTrue(solution.finalAnswer.contains("2"))
    }

    @Test
    fun aiStudyEngine_solvesQuadraticEquation_noRealRoots() = runBlocking {
        val engine = AIStudyEngine()
        val solution = engine.generateSolution(
            userId = "test_user_05",
            questionText = "x^2 + 2x + 5 = 0",
            selectedSubject = "Tự động nhận diện (Auto-Detect)",
            userLevel = "THPT"
        )

        assertTrue(solution.finalAnswer.contains("vô nghiệm", ignoreCase = true))
    }

    @Test
    fun contentSafetyFilter_blocksForbiddenKeywords_andAllowsImageOnlyBlankPrompt() {
        ContentSafetyFilter.validateRequest("user_image_only", "")
        assertThrows(ContentSafetyFilter.SafetyViolationException::class.java) {
            ContentSafetyFilter.validateRequest("user_test_safety", "how to abuse the system")
        }
    }

    @Test
    fun imageUtils_calculateCropRect_clampsAndMapsProperly() {
        val full = ImageUtils.calculateCropRect(1000, 800, 0f, 0f, 1f, 1f)
        assertEquals(0, full.left)
        assertEquals(0, full.top)
        assertEquals(1000, full.width)
        assertEquals(800, full.height)

        val partial = ImageUtils.calculateCropRect(1000, 500, 0.2f, 0.1f, 0.7f, 0.9f)
        assertEquals(200, partial.left)
        assertEquals(50, partial.top)
        assertEquals(500, partial.width)
        assertEquals(400, partial.height)

        val clamped = ImageUtils.calculateCropRect(100, 100, -0.5f, 0.99f, 1.5f, 1.5f)
        assertEquals(0, clamped.left)
        assertTrue(clamped.top in 0..99)
        assertTrue(clamped.width >= 1 && clamped.left + clamped.width <= 100)
        assertTrue(clamped.height >= 1 && clamped.top + clamped.height <= 100)
    }

    @Test
    fun geminiParser_parsesInteractionsApiSteps_andTranscribedQuestion() {
        val apiJson = """
            {
              "id": "int_123",
              "steps": [
                {
                  "type": "model_output",
                  "content": [
                    {
                      "type": "text",
                      "text": "{\"extractedQuestion\":\"Giải phương trình 3x - 9 = 0\",\"subject\":\"Toán học\",\"difficulty\":\"Cơ bản\",\"confidenceScore\":99,\"finalAnswer\":\"x = 3\",\"steps\":[\"Bước 1: 3x = 9\",\"Bước 2: x = 3\"],\"simplifiedExplanation\":\"Chia 9 cho 3\",\"alternativeMethod\":\"Thử lại 3*3-9=0\",\"keyConcepts\":\"Phương trình bậc nhất\",\"commonMistakes\":\"Nhầm dấu\",\"followUpQuestion\":\"Giải 4x - 8 = 0\"}"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val qa = GeminiAIService.parseGeminiResponse(
            jsonString = apiJson,
            questionText = "",
            imageUri = "file:///scan_01.jpg",
            userId = "user_001",
            userLevel = "THPT"
        )

        assertNotNull(qa)
        assertEquals("Giải phương trình 3x - 9 = 0", qa!!.questionText)
        assertEquals("Toán học", qa.subject)
        assertEquals("x = 3", qa.finalAnswer)
        assertEquals(2, qa.getStepsList().size)
        assertEquals("file:///scan_01.jpg", qa.imageUri)
    }
}
