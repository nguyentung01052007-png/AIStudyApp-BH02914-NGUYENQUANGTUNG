package com.example.aistudyapp.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.aistudyapp.R
import com.example.aistudyapp.data.repository.StudyRepository
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private lateinit var repository: StudyRepository
    private lateinit var tvGreeting: TextView
    private lateinit var tvStreak: TextView
    private lateinit var tvLevelInfo: TextView
    private lateinit var tvStatQuestions: TextView
    private lateinit var tvStatAccuracy: TextView
    private lateinit var tvStatXp: TextView
    private lateinit var tvRecommendation: TextView
    private lateinit var layoutRecentList: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_home, container, false)
        repository = StudyRepository(requireContext())

        tvGreeting = view.findViewById(R.id.tv_home_greeting)
        tvStreak = view.findViewById(R.id.tv_home_streak)
        tvLevelInfo = view.findViewById(R.id.tv_home_level_info)
        tvStatQuestions = view.findViewById(R.id.tv_home_stat_questions)
        tvStatAccuracy = view.findViewById(R.id.tv_home_stat_accuracy)
        tvStatXp = view.findViewById(R.id.tv_home_stat_xp)
        tvRecommendation = view.findViewById(R.id.tv_home_recommendation)
        layoutRecentList = view.findViewById(R.id.layout_home_recent_list)

        val btnAskQuick = view.findViewById<View>(R.id.btn_home_ask_quick)
        val tvViewAll = view.findViewById<View>(R.id.tv_home_view_all_history)

        val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_navigation)

        btnAskQuick.setOnClickListener {
            bottomNav?.selectedItemId = R.id.nav_ask
        }

        tvViewAll.setOnClickListener {
            bottomNav?.selectedItemId = R.id.nav_library
        }

        loadData()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val user = repository.getUser()
        tvGreeting.text = "Hello, ${user.name}! 👋"
        tvStreak.text = "${user.streakDays} Days 🔥"
        tvLevelInfo.text = "Level: ${user.educationLevel} • ${user.explanationStyle}"
        tvStatQuestions.text = user.questionsAskedCount.toString()
        tvStatAccuracy.text = "${user.accuracyRate}%"
        tvStatXp.text = user.totalXp.toString()
        tvRecommendation.text = repository.getAIRecommendation()

        renderRecentQuestions()
    }

    private fun renderRecentQuestions() {
        layoutRecentList.removeAllViews()
        val allQuestions = repository.getQuestionsAnswers().take(3)

        if (allQuestions.isEmpty()) {
            val emptyTv = TextView(requireContext()).apply {
                text = "No questions yet. Tap 'Ask AI Tutor' to get started!"
                setTextColor(resources.getColor(R.color.text_muted, null))
                textSize = 13f
                setPadding(0, 16, 0, 16)
            }
            layoutRecentList.addView(emptyTv)
            return
        }

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        for (qa in allQuestions) {
            val cardView = LayoutInflater.from(requireContext()).inflate(R.layout.item_library_card, layoutRecentList, false)
            val tvSubject = cardView.findViewById<TextView>(R.id.tv_item_subject)
            val tvDate = cardView.findViewById<TextView>(R.id.tv_item_date)
            val tvSync = cardView.findViewById<TextView>(R.id.tv_item_sync)
            val ivDelete = cardView.findViewById<View>(R.id.iv_delete_item)
            val tvQuestion = cardView.findViewById<TextView>(R.id.tv_item_question)
            val tvAnswerSnippet = cardView.findViewById<TextView>(R.id.tv_item_answer_snippet)

            ivDelete?.visibility = View.GONE
            tvSubject.text = qa.subject
            tvDate.text = dateFormat.format(Date(qa.timestamp))
            tvSync?.text = if (qa.syncStatus == "SYNCED") "☁️ Firebase" else "💾 SQLite"
            tvQuestion.text = qa.questionText
            tvAnswerSnippet.text = "Answer: ${qa.finalAnswer}"

            cardView.setOnClickListener {
                val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottom_navigation)
                bottomNav?.selectedItemId = R.id.nav_library
            }

            layoutRecentList.addView(cardView)
        }
    }
}
