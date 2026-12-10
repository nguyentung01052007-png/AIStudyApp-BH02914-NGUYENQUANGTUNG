package com.example.aistudyapp

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.aistudyapp.data.model.QuizQuestion
import com.example.aistudyapp.data.model.QuizResult
import com.example.aistudyapp.data.repository.StudyRepository
import java.util.UUID

class QuizActivity : AppCompatActivity() {

    private lateinit var repository: StudyRepository
    private var subjectName = "Math"
    private var questionsList = listOf<QuizQuestion>()

    private var currentIndex = 0
    private var currentScore = 0
    private var isAnswered = false

    private lateinit var tvSubjectTitle: TextView
    private lateinit var tvProgressText: TextView
    private lateinit var tvScoreBadge: TextView
    private lateinit var tvQuestionText: TextView

    private lateinit var optionViews: List<TextView>
    private lateinit var layoutFeedback: LinearLayout
    private lateinit var tvFeedbackTitle: TextView
    private lateinit var tvFeedbackExplanation: TextView
    private lateinit var btnNext: RelativeLayout
    private lateinit var tvBtnNextText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_quiz)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = StudyRepository(this)
        subjectName = intent.getStringExtra("EXTRA_SUBJECT") ?: "Math"

        initViews()
        questionsList = repository.getSampleQuizzes(subjectName)

        if (questionsList.isEmpty()) {
            Toast.makeText(this, "No Quiz for $subjectName", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        displayCurrentQuestion()
    }

    private fun initViews() {
        val btnBack = findViewById<ImageView>(R.id.btn_quiz_back)
        tvSubjectTitle = findViewById(R.id.tv_quiz_subject_title)
        tvProgressText = findViewById(R.id.tv_quiz_progress_text)
        tvScoreBadge = findViewById(R.id.tv_quiz_score_badge)
        tvQuestionText = findViewById(R.id.tv_quiz_question_text)

        optionViews = listOf(
            findViewById(R.id.opt_a),
            findViewById(R.id.opt_b),
            findViewById(R.id.opt_c),
            findViewById(R.id.opt_d)
        )

        layoutFeedback = findViewById(R.id.layout_quiz_feedback)
        tvFeedbackTitle = findViewById(R.id.tv_feedback_title)
        tvFeedbackExplanation = findViewById(R.id.tv_feedback_explanation)
        btnNext = findViewById(R.id.btn_next_question)
        tvBtnNextText = findViewById(R.id.tv_btn_next_text)

        tvSubjectTitle.text = "Quiz for: $subjectName"
        btnBack.setOnClickListener { finish() }

        btnNext.setOnClickListener {
            if (currentIndex < questionsList.size - 1) {
                currentIndex++
                displayCurrentQuestion()
            } else {
                finishQuiz()
            }
        }
    }

    private fun displayCurrentQuestion() {
        isAnswered = false
        layoutFeedback.visibility = View.GONE
        btnNext.visibility = View.GONE

        val currentQ = questionsList[currentIndex]
        tvProgressText.text = "Question ${currentIndex + 1} / ${questionsList.size}"
        tvScoreBadge.text = "Grade: $currentScore / ${questionsList.size}"
        tvQuestionText.text = currentQ.questionText

        for (i in optionViews.indices) {
            val optionView = optionViews[i]
            if (i < currentQ.options.size) {
                optionView.visibility = View.VISIBLE
                val prefix = when(i) { 0 -> "A"; 1 -> "B"; 2 -> "C"; else -> "D" }
                optionView.text = "$prefix) ${currentQ.options[i]}"
                optionView.setBackgroundResource(R.drawable.bg_card_white)
                optionView.setTextColor(ContextCompat.getColor(this, R.color.text_primary))

                optionView.setOnClickListener {
                    if (!isAnswered) {
                        checkAnswer(i, currentQ)
                    }
                }
            } else {
                optionView.visibility = View.GONE
            }
        }
    }

    private fun checkAnswer(selectedIndex: Int, q: QuizQuestion) {
        isAnswered = true
        val isCorrect = selectedIndex == q.correctOptionIndex

        if (isCorrect) {
            currentScore++
            tvScoreBadge.text = "Grade: $currentScore / ${questionsList.size}"
            optionViews[selectedIndex].setBackgroundResource(R.drawable.bg_bar_green)
            optionViews[selectedIndex].setTextColor(ContextCompat.getColor(this, R.color.white))
            tvFeedbackTitle.text = "✓ Correct deeper explanation by AI tutor:"
            tvFeedbackTitle.setTextColor(ContextCompat.getColor(this, R.color.success))
        } else {
            optionViews[selectedIndex].setBackgroundResource(R.drawable.bg_bar_red)
            optionViews[selectedIndex].setTextColor(ContextCompat.getColor(this, R.color.white))
            optionViews[q.correctOptionIndex].setBackgroundResource(R.drawable.bg_bar_green)
            optionViews[q.correctOptionIndex].setTextColor(ContextCompat.getColor(this, R.color.white))
            tvFeedbackTitle.text = "✕ Incorrect deeper explanation by AI tutor:"
            tvFeedbackTitle.setTextColor(ContextCompat.getColor(this, R.color.error))
        }

        tvFeedbackExplanation.text = q.explanation
        layoutFeedback.visibility = View.VISIBLE
        btnNext.visibility = View.VISIBLE

        if (currentIndex == questionsList.size - 1) {
            tvBtnNextText.text = "Completed and gained XP!"
        } else {
            tvBtnNextText.text = "Next ➔"
        }
    }

    private fun finishQuiz() {
        val xpEarned = currentScore * 40 + 30
        val result = QuizResult(
            id = "quiz_" + UUID.randomUUID().toString().substring(0, 8),
            subject = subjectName,
            score = currentScore,
            totalQuestions = questionsList.size,
            xpEarned = xpEarned
        )
        repository.recordQuizCompletion(result)

        Toast.makeText(this, "Congrats! you got $currentScore/${questionsList.size} and earned +$xpEarned XP!", Toast.LENGTH_LONG).show()
        finish()
    }
}
