package com.example.aistudyapp.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.aistudyapp.QuizActivity
import com.example.aistudyapp.R
import com.example.aistudyapp.data.repository.StudyRepository

class PracticeFragment : Fragment() {

    private lateinit var repository: StudyRepository
    private lateinit var tvPracticeQuizzesCount: TextView
    private lateinit var tvPracticeAccuracy: TextView
    private lateinit var tvPracticeXp: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_practice, container, false)
        repository = StudyRepository(requireContext())

        tvPracticeQuizzesCount = view.findViewById(R.id.tv_practice_quizzes_count)
        tvPracticeAccuracy = view.findViewById(R.id.tv_practice_accuracy)
        tvPracticeXp = view.findViewById(R.id.tv_practice_xp)

        val btnAiQuiz = view.findViewById<View>(R.id.btn_ai_generate_quiz)
        val cardMath = view.findViewById<View>(R.id.card_quiz_math)
        val cardPhysics = view.findViewById<View>(R.id.card_quiz_physics)
        val cardChemistry = view.findViewById<View>(R.id.card_quiz_chemistry)
        val cardCs = view.findViewById<View>(R.id.card_quiz_cs)

        btnAiQuiz.setOnClickListener { startQuiz("Math") }
        cardMath.setOnClickListener { startQuiz("Math") }
        cardPhysics.setOnClickListener { startQuiz("Physics") }
        cardChemistry.setOnClickListener { startQuiz("Chemistry") }
        cardCs.setOnClickListener { startQuiz("Computer Science") }

        updateStats()

        return view
    }

    override fun onResume() {
        super.onResume()
        updateStats()
    }

    private fun updateStats() {
        val user = repository.getUser()
        tvPracticeQuizzesCount.text = user.quizzesCompletedCount.toString()
        tvPracticeAccuracy.text = "${user.accuracyRate}%"
        tvPracticeXp.text = "+${user.totalXp}"
    }

    private fun startQuiz(subject: String) {
        val intent = Intent(requireContext(), QuizActivity::class.java)
        intent.putExtra("EXTRA_SUBJECT", subject)
        startActivity(intent)
    }
}
