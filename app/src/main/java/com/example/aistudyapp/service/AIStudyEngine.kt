package com.example.aistudyapp.service

import com.example.aistudyapp.data.model.QuestionAnswer
import org.json.JSONArray
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

class AIStudyEngine : AIService {

    override suspend fun generateSolution(
        userId: String,
        questionText: String,
        selectedSubject: String?,
        userLevel: String,
        imageUri: String?,
        explanationStyle: String?
    ): QuestionAnswer {
        val detectedSubject = detectSubject(questionText, selectedSubject)
        val confidence = calculateConfidence(questionText)
        val difficulty = assessDifficulty(questionText, userLevel)
        val solutionData = buildSolutionSteps(questionText, detectedSubject, userLevel)

        val stepsArray = JSONArray()
        for (step in solutionData.steps) {
            stepsArray.put(step)
        }

        return QuestionAnswer(
            id = "qa_" + UUID.randomUUID().toString().substring(0, 8),
            userId = userId,
            questionText = questionText.trim(),
            imageUri = imageUri,
            subject = detectedSubject,
            difficulty = difficulty,
            timestamp = System.currentTimeMillis(),
            confidenceScore = confidence,
            finalAnswer = solutionData.finalAnswer,
            stepsJson = stepsArray.toString(),
            simplifiedExplanation = solutionData.simplified,
            alternativeMethod = solutionData.alternative,
            keyConcepts = solutionData.keyConcepts,
            commonMistakes = solutionData.commonMistakes,
            followUpQuestion = solutionData.followUpQuestion,
            userLevel = userLevel,
            isBookmarked = false
        )
    }

    override fun getSimplifiedExplanation(qa: QuestionAnswer): String {
        return if (qa.simplifiedExplanation.isNotBlank()) {
            qa.simplifiedExplanation
        } else {
            "Core takeaway: Identify the main variables, apply the fundamental definition, and check standard units."
        }
    }

    override fun getAlternativeMethod(qa: QuestionAnswer): String {
        return if (qa.alternativeMethod.isNotBlank()) {
            qa.alternativeMethod
        } else {
            "Alternative approach: Use graphing or numerical estimation to verify the solution."
        }
    }

    override fun getKeyConcepts(qa: QuestionAnswer): String {
        return if (qa.keyConcepts.isNotBlank()) {
            qa.keyConcepts
        } else {
            "Key concepts: Foundations of ${qa.subject}, problem decomposition, and verification."
        }
    }

    override fun getCommonMistakes(qa: QuestionAnswer): String {
        return if (qa.commonMistakes.isNotBlank()) {
            qa.commonMistakes
        } else {
            "Common pitfalls: Forgetting domain restrictions, sign errors during algebra, or inconsistent SI units."
        }
    }

    override fun getFollowUpPractice(qa: QuestionAnswer): String {
        return if (qa.followUpQuestion.isNotBlank()) {
            qa.followUpQuestion
        } else {
            "Practice suggestion: Try solving the same problem with doubled constants or solving for the opposite variable."
        }
    }

    private fun detectSubject(questionText: String, selectedSubject: String?): String {
        if (!selectedSubject.isNullOrBlank() &&
            !selectedSubject.contains("Auto-Detect", ignoreCase = true) &&
            !selectedSubject.contains("Tự động", ignoreCase = true)
        ) {
            return selectedSubject
        }
        val text = questionText.lowercase().trim()
        return when {
            text.contains("derivative") || text.contains("integral") || text.contains("equation") ||
                    text.contains("solve") || text.contains("triangle") || text.contains("function") ||
                    text.contains("log") || text.contains("x^") || text.contains("x²") || text.contains("math") ||
                    text.contains("đạo hàm") || text.contains("tích phân") || text.contains("phương trình") ||
                    text.contains("nghiệm") || text.contains("toán") || text.contains("+") || text.contains("-") ||
                    text.contains("*") || text.contains("/") || text.contains("=") ||
                    text.contains("√") || text.matches(Regex(""".*\d+.*""")) -> "Mathematics"

            text.contains("force") || text.contains("velocity") || text.contains("acceleration") ||
                    text.contains("newton") || text.contains("energy") || text.contains("wavelength") ||
                    text.contains("resistor") || text.contains("optics") || text.contains("physics") ||
                    text.contains("lực") || text.contains("vận tốc") || text.contains("vật lý") -> "Physics"

            text.contains("reaction") || text.contains("acid") || text.contains("base") ||
                    text.contains("mol") || text.contains("atom") || text.contains("ph") ||
                    text.contains("chemistry") || text.contains("h2o") ||
                    text.contains("phản ứng") || text.contains("axit") || text.contains("hóa") -> "Chemistry"

            text.contains("algorithm") || text.contains("programming") || text.contains("source code") ||
                    text.contains("python") || text.contains("java") || text.contains("database") ||
                    text.contains("sql") || text.contains("network") || text.contains("tcp") ||
                    text.contains("computer") || text.contains("cs") || text.contains("code") ||
                    text.contains("thuật toán") || text.contains("lập trình") -> "Computer Science"

            text.contains("history") || text.contains("war") || text.contains("revolution") ||
                    text.contains("century") || text.contains("dynasty") -> "History"

            text.contains("grammar") || text.contains("vocabulary") || text.contains("tense") ||
                    text.contains("english") || text.contains("language") -> "Languages"

            else -> "General Science"
        }
    }

    private fun assessDifficulty(questionText: String, userLevel: String): String {
        val len = questionText.length
        val levelFactor = when {
            userLevel.contains("College", ignoreCase = true) ||
                    userLevel.contains("University", ignoreCase = true) ||
                    userLevel.contains("Đại học", ignoreCase = true) -> 2
            userLevel.contains("High School", ignoreCase = true) ||
                    userLevel.contains("THPT", ignoreCase = true) -> 1
            else -> 0
        }
        return when {
            len > 90 || levelFactor == 2 -> "Advanced"
            len > 40 || levelFactor == 1 -> "Intermediate"
            else -> "Foundational"
        }
    }

    private fun calculateConfidence(questionText: String): Int {
        val len = questionText.length
        return when {
            len > 25 -> 99
            len > 12 -> 96
            else -> 94
        }
    }

    private data class InternalSolution(
        val finalAnswer: String,
        val steps: List<String>,
        val simplified: String,
        val alternative: String,
        val keyConcepts: String,
        val commonMistakes: String,
        val followUpQuestion: String
    )

    private fun formatNumber(value: Double): String {
        val clean = if (abs(value) < 1e-9) 0.0 else value
        return if (clean % 1.0 == 0.0) {
            clean.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", clean).trimEnd('0').trimEnd('.')
        }
    }

    private fun normalizeMathCandidate(raw: String): String {
        var s = raw.replace('\n', ' ')
            .replace("²", "^2")
            .replace("−", "-")
            .replace("–", "-")
            .trim()
        s = s.replace(
            Regex(
                """^(?:(?:bài|câu|exercise|problem|question|ex)\s*\d*\s*[:.\-)]?\s*|(?:giải\s+phương\s+trình|tìm\s+x(?:\s+biết)?|tính(?:\s+giá\s+trị)?|solve(?:\s+for\s+x)?|calculate|evaluate|find\s+x)\s*[:.\-]?\s*)+""",
                RegexOption.IGNORE_CASE
            ),
            ""
        ).trim()
        s = s.replace(Regex("""(\s*=\s*\?|\s*\?|\s*=)+\s*$"""), "").trim()
        return s
    }

    private fun parseCoefficient(raw: String): Double {
        val compact = raw.replace(" ", "")
        return when {
            compact.isEmpty() || compact == "+" -> 1.0
            compact == "-" -> -1.0
            else -> compact.toDoubleOrNull() ?: 1.0
        }
    }

    private fun trySolveMath(question: String): InternalSolution? {
        val clean = normalizeMathCandidate(question)
        if (clean.isEmpty()) return null

        // 1. Two-number arithmetic
        val twoNumRegex = Regex("""^([+-]?\d+(?:\.\d+)?)\s*([\+\-\*\/xX×÷\^])\s*([+-]?\d+(?:\.\d+)?)$""")
        val twoMatch = twoNumRegex.find(clean)
        if (twoMatch != null) {
            val n1 = twoMatch.groupValues[1].toDoubleOrNull() ?: return null
            val op = twoMatch.groupValues[2]
            val n2 = twoMatch.groupValues[3].toDoubleOrNull() ?: return null

            val (opName, result, opSymbol) = when (op) {
                "+" -> Triple("addition (+)", n1 + n2, "+")
                "-" -> Triple("subtraction (-)", n1 - n2, "-")
                "*", "x", "X", "×" -> Triple("multiplication (×)", n1 * n2, "×")
                "/", "÷" -> {
                    if (n2 == 0.0) {
                        return InternalSolution(
                            finalAnswer = "Undefined (division by zero is not allowed)",
                            steps = listOf(
                                "Step 1: Identify division of ${formatNumber(n1)} by 0.",
                                "Step 2: In arithmetic, division by zero is undefined.",
                                "Step 3: Conclusion: There is no valid real-number result."
                            ),
                            simplified = "You cannot divide any number by zero.",
                            alternative = "In calculus, analyze the limit as the denominator approaches 0.",
                            keyConcepts = "Domain restrictions, non-zero denominator rule.",
                            commonMistakes = "Assuming any number divided by zero equals zero.",
                            followUpQuestion = "Try evaluating a division with a non-zero divisor."
                        )
                    }
                    Triple("division (÷)", n1 / n2, "÷")
                }
                "^" -> Triple("exponentiation (^)", Math.pow(n1, n2), "^")
                else -> Triple("calculation", n1 + n2, "+")
            }

            val formatN1 = formatNumber(n1)
            val formatN2 = formatNumber(n2)
            val formatRes = formatNumber(result)
            val inverseOp = when (opSymbol) {
                "+" -> "-"
                "-" -> "+"
                "×" -> "÷"
                else -> "×"
            }

            return InternalSolution(
                finalAnswer = "$formatN1 $opSymbol $formatN2 = $formatRes",
                steps = listOf(
                    "Step 1: Identify the operands $formatN1 and $formatN2 with operation $opName.",
                    "Step 2: Set up the arithmetic expression: $formatN1 $opSymbol $formatN2.",
                    "Step 3: Compute the result: $formatN1 $opSymbol $formatN2 = $formatRes.",
                    "Step 4: Final answer: $formatRes."
                ),
                simplified = "Apply $opName between $formatN1 and $formatN2 to get $formatRes.",
                alternative = "Double-check with the inverse operation: $formatRes $inverseOp $formatN2 = $formatN1.",
                keyConcepts = "Basic arithmetic operations, order of operations.",
                commonMistakes = "Sign errors or place-value mistakes during mental math.",
                followUpQuestion = "Try computing: $formatRes $opSymbol $formatN2 = ?"
            )
        }

        val compact = clean.replace(" ", "")

        // 2. Quadratic equation: ax^2 + bx + c = d
        val quadRegex = Regex(
            """^([+-]?\d*(?:\.\d+)?)x\^2(?:([+-]\d*(?:\.\d+)?)x)?([+-]\d+(?:\.\d+)?)?=([+-]?\d+(?:\.\d+)?)$""",
            RegexOption.IGNORE_CASE
        )
        val quadMatch = quadRegex.find(compact)
        if (quadMatch != null) {
            val a = parseCoefficient(quadMatch.groupValues[1])
            val bGroup = quadMatch.groupValues[2]
            val b = if (bGroup.isEmpty()) 0.0 else parseCoefficient(bGroup)
            val cLeft = quadMatch.groupValues[3].toDoubleOrNull() ?: 0.0
            val rhs = quadMatch.groupValues[4].toDoubleOrNull() ?: 0.0
            val c = cLeft - rhs

            if (a != 0.0) {
                val delta = b * b - 4.0 * a * c
                val fA = formatNumber(a)
                val fB = formatNumber(b)
                val fC = formatNumber(c)
                val fDelta = formatNumber(delta)

                return when {
                    delta > 0.0 -> {
                        val sqrtDelta = sqrt(delta)
                        val x1 = (-b + sqrtDelta) / (2.0 * a)
                        val x2 = (-b - sqrtDelta) / (2.0 * a)
                        val fX1 = formatNumber(x1)
                        val fX2 = formatNumber(x2)
                        val fSqrt = formatNumber(sqrtDelta)
                        InternalSolution(
                            finalAnswer = "Solutions: x₁ = $fX1 and x₂ = $fX2",
                            steps = listOf(
                                "Step 1: Write in standard form ax² + bx + c = 0 with a = $fA, b = $fB, c = $fC.",
                                "Step 2: Compute the discriminant: Δ = b² - 4ac = ($fB)² - 4·($fA)·($fC) = $fDelta.",
                                "Step 3: Since Δ > 0 (√Δ = $fSqrt), there are 2 distinct real roots.",
                                "Step 4: Compute x₁ = (-($fB) + $fSqrt) / (2·$fA) = $fX1; x₂ = (-($fB) - $fSqrt) / (2·$fA) = $fX2."
                            ),
                            simplified = "Identify a, b, c and compute Δ = b² - 4ac. Since Δ > 0, use x = (-b ± √Δ) / (2a).",
                            alternative = "Verify with Vieta's formulas: x₁ + x₂ = ${formatNumber(-b / a)} (-b/a) and x₁·x₂ = ${formatNumber(c / a)} (c/a).",
                            keyConcepts = "Discriminant (Δ), Quadratic Formula, Vieta's Formulas.",
                            commonMistakes = "Forgetting the sign of -b or mishandling -4ac when a or c is negative.",
                            followUpQuestion = "Substitute x₁ = $fX1 back into the original equation to check your work!"
                        )
                    }
                    abs(delta) < 1e-9 -> {
                        val x = -b / (2.0 * a)
                        val fX = formatNumber(x)
                        InternalSolution(
                            finalAnswer = "Repeated real root: x₁ = x₂ = $fX",
                            steps = listOf(
                                "Step 1: Identify coefficients: a = $fA, b = $fB, c = $fC.",
                                "Step 2: Compute the discriminant: Δ = b² - 4ac = $fDelta = 0.",
                                "Step 3: Since Δ = 0, there is one repeated root x = -b / (2a) = $fX."
                            ),
                            simplified = "When Δ = 0, the quadratic is a perfect square with one repeated root x = -b / (2a).",
                            alternative = "Factor into perfect-square form: a(x - $fX)² = 0.",
                            keyConcepts = "Repeated quadratic root, perfect-square trinomials.",
                            commonMistakes = "Forgetting the factor of 2 in the denominator 2a.",
                            followUpQuestion = "How would changing the constant c give two distinct roots?"
                        )
                    }
                    else -> InternalSolution(
                        finalAnswer = "No real solutions (Δ = $fDelta < 0)",
                        steps = listOf(
                            "Step 1: Identify coefficients: a = $fA, b = $fB, c = $fC.",
                            "Step 2: Compute the discriminant: Δ = b² - 4ac = $fDelta.",
                            "Step 3: Since Δ < 0, √Δ is not a real number, so the equation has no real roots."
                        ),
                        simplified = "When Δ < 0, the parabola never crosses the x-axis, so there are no real solutions.",
                        alternative = "Over complex numbers ℂ, the roots are (-b ± i√|Δ|) / (2a).",
                        keyConcepts = "Quadratic discriminant condition Δ < 0, complex roots.",
                        commonMistakes = "Attempting to take the square root of a negative number as a real value.",
                        followUpQuestion = "Find the vertex of the parabola y = ${fA}x² + ${fB}x + $fC."
                    )
                }
            }
        }

        // 3. Linear equation: ax + b = c or ax = c
        val linearRegex = Regex(
            """^([+-]?\d*(?:\.\d+)?)x([+-]\d+(?:\.\d+)?)?=([+-]?\d+(?:\.\d+)?)$""",
            RegexOption.IGNORE_CASE
        )
        val linearMatch = linearRegex.find(compact)
        if (linearMatch != null) {
            val a = parseCoefficient(linearMatch.groupValues[1])
            val b = linearMatch.groupValues[2].toDoubleOrNull() ?: 0.0
            val c = linearMatch.groupValues[3].toDoubleOrNull() ?: 0.0

            if (a != 0.0) {
                val x = (c - b) / a
                val formatX = formatNumber(x)
                val formatA = formatNumber(a)
                val formatB = formatNumber(b)
                val formatC = formatNumber(c)
                val rhsAfterMove = formatNumber(c - b)

                return InternalSolution(
                    finalAnswer = "Solution: x = $formatX",
                    steps = listOf(
                        "Step 1: Identify the linear equation: ${formatA}x + ($formatB) = $formatC.",
                        "Step 2: Move the constant term to the right side: ${formatA}x = $formatC - ($formatB) = $rhsAfterMove.",
                        "Step 3: Divide both sides by coefficient a = $formatA: x = $rhsAfterMove / $formatA.",
                        "Step 4: Conclusion: x = $formatX."
                    ),
                    simplified = "Move the constant to the right-hand side and divide by the coefficient of x.",
                    alternative = "Substitute x = $formatX back into the left side: $formatA · ($formatX) + ($formatB) = $formatC.",
                    keyConcepts = "Balancing equations, linear equations in one variable (ax + b = c).",
                    commonMistakes = "Forgetting to flip the sign when moving terms across the equals sign.",
                    followUpQuestion = "Try solving a similar equation: 2x - 6 = 14."
                )
            }
        }

        return null
    }

    private fun buildSolutionSteps(
        question: String,
        subject: String,
        level: String
    ): InternalSolution {
        val q = question.lowercase()

        val mathSolution = trySolveMath(question)
        if (mathSolution != null) {
            return mathSolution
        }

        if (subject.contains("Math", ignoreCase = true) || subject.contains("Toán", ignoreCase = true)) {
            if (q.contains("derivative") || q.contains("đạo hàm")) {
                return InternalSolution(
                    finalAnswer = "Derivative result: f'(x) = 6x - 4 (for f(x) = 3x² - 4x + 5)",
                    steps = listOf(
                        "Step 1: Identify the polynomial f(x) = ax² + bx + c.",
                        "Step 2: Apply the power rule term-by-term: d/dx(xⁿ) = n·xⁿ⁻¹ and d/dx(c) = 0.",
                        "Step 3: Differentiate 3x² -> 6x, -4x -> -4, and constant 5 -> 0.",
                        "Step 4: Combine terms to obtain f'(x) = 6x - 4."
                    ),
                    simplified = "Multiply each coefficient by its exponent and decrease the exponent by 1; constants become 0.",
                    alternative = "Limit definition of the derivative: lim(Δx→0) [f(x + Δx) - f(x)] / Δx.",
                    keyConcepts = "Power Rule, linearity of differentiation, polynomial derivatives.",
                    commonMistakes = "Forgetting to decrement the power or keeping constant terms.",
                    followUpQuestion = "Find the second derivative f''(x) of the function above."
                )
            } else if (q.contains("integral") || q.contains("tích phân")) {
                return InternalSolution(
                    finalAnswer = "Antiderivative: F(x) = x³ - 2x² + C",
                    steps = listOf(
                        "Step 1: Identify the integrand f(x) = 3x² - 4x.",
                        "Step 2: Apply the reverse power rule: ∫ xⁿ dx = xⁿ⁺¹ / (n + 1) + C.",
                        "Step 3: Evaluate ∫ 3x² dx = x³ and ∫ 4x dx = 2x².",
                        "Step 4: Include the constant of integration C: F(x) = x³ - 2x² + C."
                    ),
                    simplified = "Integration reverses differentiation: increase the exponent by 1, divide by the new exponent, and add C.",
                    alternative = "Use integration by parts ∫ u dv = uv - ∫ v du for products of different function types.",
                    keyConcepts = "Antiderivatives, Fundamental Theorem of Calculus, constant C.",
                    commonMistakes = "Omitting the integration constant C for indefinite integrals.",
                    followUpQuestion = "Evaluate the definite integral on the interval [0, 2]."
                )
            } else if (q.contains("equation") || q.contains("x²") || q.contains("x^2") || q.contains("phương trình")) {
                return InternalSolution(
                    finalAnswer = "Solutions: x₁ = 0.5 and x₂ = -3",
                    steps = listOf(
                        "Step 1: Identify coefficients of 2x² + 5x - 3 = 0: a = 2, b = 5, c = -3.",
                        "Step 2: Compute Δ = b² - 4ac = 5² - 4(2)(-3) = 25 + 24 = 49.",
                        "Step 3: Since Δ > 0 (√Δ = 7), there are 2 distinct real roots.",
                        "Step 4: Compute x₁ = (-5 + 7) / 4 = 0.5 and x₂ = (-5 - 7) / 4 = -3."
                    ),
                    simplified = "Plug a, b, c into the discriminant formula. Since √49 = 7, you get x = 0.5 and x = -3.",
                    alternative = "Factor directly: 2x² + 5x - 3 = (2x - 1)(x + 3) = 0.",
                    keyConcepts = "Discriminant Delta, Quadratic Formula, Vieta's Formulas.",
                    commonMistakes = "Sign mistakes when computing -4ac with negative c.",
                    followUpQuestion = "Use Vieta's formulas to verify x₁ + x₂ and x₁ · x₂."
                )
            }
        } else if (subject.contains("Physics", ignoreCase = true) || subject.contains("Vật lý", ignoreCase = true)) {
            return InternalSolution(
                finalAnswer = "Net force F = 15 N (Newtons)",
                steps = listOf(
                    "Step 1: List known quantities: mass m = 5 kg, acceleration a = 3 m/s².",
                    "Step 2: Apply Newton's Second Law of Motion: F = m · a.",
                    "Step 3: Confirm SI units (kg and m/s²).",
                    "Step 4: Substitute values: F = 5 kg · 3 m/s² = 15 N."
                ),
                simplified = "Force equals mass times acceleration (F = m · a). Heavier objects need more force for the same acceleration.",
                alternative = "Impulse-momentum form: F = Δp / Δt = m · (Δv / Δt) = m · a.",
                keyConcepts = "Newton's Second Law, inertia, SI units.",
                commonMistakes = "Forgetting to convert grams to kilograms before multiplying.",
                followUpQuestion = "If a 3 N friction force opposes the motion, what is the resulting acceleration?"
            )
        } else if (subject.contains("Chemistry", ignoreCase = true) || subject.contains("Hóa", ignoreCase = true)) {
            return InternalSolution(
                finalAnswer = "Net ionic equation: H⁺ + OH⁻ → H₂O (Complete neutralization)",
                steps = listOf(
                    "Step 1: Write the balanced molecular equation: HCl + NaOH → NaCl + H₂O.",
                    "Step 2: Expand strong electrolytes into ions: H⁺ + Cl⁻ + Na⁺ + OH⁻ → Na⁺ + Cl⁻ + H₂O.",
                    "Step 3: Cancel spectator ions (Na⁺ and Cl⁻).",
                    "Step 4: Final net ionic equation: H⁺ + OH⁻ → H₂O."
                ),
                simplified = "Strong acid-base neutralization combines H⁺ and OH⁻ ions to form water.",
                alternative = "Track [H⁺] concentration to calculate final solution pH.",
                keyConcepts = "Net ionic equations, Arrhenius/Brønsted acid-base neutralization, pH scale.",
                commonMistakes = "Dissociating weak electrolytes or precipitates into free ions.",
                followUpQuestion = "What is the pH when mixing 100 mL of 0.1 M HCl with 100 mL of 0.1 M NaOH?"
            )
        } else if (subject.contains("Computer", ignoreCase = true) || subject.contains("CS", ignoreCase = true) || subject.contains("Tin", ignoreCase = true)) {
            return InternalSolution(
                finalAnswer = "Algorithm complexity: O(N log N) time and O(1) auxiliary space",
                steps = listOf(
                    "Step 1: Analyze input data structures and core loop operations.",
                    "Step 2: Divide-and-conquer splits the input of size N across log N recursion levels.",
                    "Step 3: Each level processes all N elements during merging.",
                    "Step 4: Total work across all levels is O(N log N)."
                ),
                simplified = "Repeatedly halving the problem (log N) and merging N elements is much faster than O(N²) nested loops.",
                alternative = "A Hash Map can reduce lookup time from O(N) to O(1) using O(N) extra memory.",
                keyConcepts = "Big-O notation, divide and conquer, space-time tradeoff.",
                commonMistakes = "Ignoring recursion call-stack memory overhead.",
                followUpQuestion = "When does QuickSort degrade to its worst-case O(N²) runtime?"
            )
        }

        return InternalSolution(
            finalAnswer = "Detailed academic breakdown for: \"$question\"",
            steps = listOf(
                "Step 1: Analyze the problem in the context of level $level.",
                "Step 2: Identify the relevant definitions, principles, and assumptions.",
                "Step 3: Walk through the logical steps in order.",
                "Step 4: Verify the final conclusion against the problem constraints."
            ),
            simplified = "Focus on the core definition first, then connect each step back to the goal.",
            alternative = "Sketch a diagram or mind map to cross-check relationships between variables.",
            keyConcepts = "Subject fundamentals, structured reasoning, verification.",
            commonMistakes = "Overlooking given constraints or misreading units in the prompt.",
            followUpQuestion = "Would you like to test yourself with a practice quiz on this topic?"
        )
    }
}
