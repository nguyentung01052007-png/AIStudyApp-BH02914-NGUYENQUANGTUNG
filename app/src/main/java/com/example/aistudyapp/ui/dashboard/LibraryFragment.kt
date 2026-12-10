package com.example.aistudyapp.ui.dashboard

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.aistudyapp.R
import com.example.aistudyapp.data.model.QuestionAnswer
import com.example.aistudyapp.data.repository.StudyRepository
import com.example.aistudyapp.service.ImageUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LibraryFragment : Fragment() {

    private lateinit var repository: StudyRepository
    private lateinit var tvLibraryCount: TextView
    private lateinit var etSearchLibrary: EditText
    private lateinit var layoutLibraryList: LinearLayout
    private lateinit var tvEmptyLibrary: TextView

    private lateinit var chipAll: TextView
    private lateinit var chipBookmarks: TextView
    private lateinit var chipMath: TextView
    private lateinit var chipPhysics: TextView
    private lateinit var chipCs: TextView

    private var allItems = listOf<QuestionAnswer>()
    private var activeSubjectFilter = "All"
    private var searchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_library, container, false)
        repository = StudyRepository(requireContext())

        tvLibraryCount = view.findViewById(R.id.tv_library_count)
        etSearchLibrary = view.findViewById(R.id.et_search_library)
        layoutLibraryList = view.findViewById(R.id.layout_library_list)
        tvEmptyLibrary = view.findViewById(R.id.tv_empty_library)

        chipAll = view.findViewById(R.id.chip_all)
        chipBookmarks = view.findViewById(R.id.chip_bookmarks)
        chipMath = view.findViewById(R.id.chip_math)
        chipPhysics = view.findViewById(R.id.chip_physics)
        chipCs = view.findViewById(R.id.chip_cs)

        setupFilters()
        setupSearch()
        loadLibraryData()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadLibraryData()
    }

    private fun loadLibraryData() {
        allItems = repository.getQuestionsAnswers()
        tvLibraryCount.text = "${allItems.size} saved questions & solutions"
        renderFilteredList()
    }

    private fun setupSearch() {
        etSearchLibrary.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim() ?: ""
                renderFilteredList()
            }
        })
    }

    private fun setupFilters() {
        val chips = listOf(
            Triple(chipAll, "All", "All Subjects"),
            Triple(chipBookmarks, "Bookmarks", "⭐ Bookmarks"),
            Triple(chipMath, "Math", "Mathematics"),
            Triple(chipPhysics, "Physics", "Physics"),
            Triple(chipCs, "CS", "Computer Science")
        )

        for ((chipView, filterKey, _) in chips) {
            chipView.setOnClickListener {
                activeSubjectFilter = filterKey
                updateChipStyles(chips)
                renderFilteredList()
            }
        }
    }

    private fun updateChipStyles(chips: List<Triple<TextView, String, String>>) {
        val activeBg = R.drawable.bg_chip_selected
        val inactiveBg = R.drawable.bg_chip_unselected
        val activeColor = ContextCompat.getColor(requireContext(), R.color.white)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.text_primary)

        for ((chipView, filterKey, _) in chips) {
            if (filterKey == activeSubjectFilter) {
                chipView.setBackgroundResource(activeBg)
                chipView.setTextColor(activeColor)
            } else {
                chipView.setBackgroundResource(inactiveBg)
                chipView.setTextColor(inactiveColor)
            }
        }
    }

    private fun renderFilteredList() {
        val filtered = allItems.filter { qa ->
            val matchesSubject = when (activeSubjectFilter) {
                "All" -> true
                "Bookmarks" -> qa.isBookmarked
                else -> qa.subject.contains(activeSubjectFilter, ignoreCase = true)
            }

            val matchesSearch = if (searchQuery.isBlank()) {
                true
            } else {
                qa.questionText.contains(searchQuery, ignoreCase = true) ||
                        qa.finalAnswer.contains(searchQuery, ignoreCase = true) ||
                        qa.subject.contains(searchQuery, ignoreCase = true)
            }

            matchesSubject && matchesSearch
        }

        layoutLibraryList.removeAllViews()

        if (filtered.isEmpty()) {
            tvEmptyLibrary.visibility = View.VISIBLE
        } else {
            tvEmptyLibrary.visibility = View.GONE
            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

            for (qa in filtered) {
                val cardView = LayoutInflater.from(requireContext()).inflate(R.layout.item_library_card, layoutLibraryList, false)
                val tvSubject = cardView.findViewById<TextView>(R.id.tv_item_subject)
                val tvDate = cardView.findViewById<TextView>(R.id.tv_item_date)
                val tvSync = cardView.findViewById<TextView>(R.id.tv_item_sync)
                val ivDelete = cardView.findViewById<ImageView>(R.id.iv_delete_item)
                val ivBookmark = cardView.findViewById<ImageView>(R.id.iv_bookmark)
                val tvQuestion = cardView.findViewById<TextView>(R.id.tv_item_question)
                val tvAnswerSnippet = cardView.findViewById<TextView>(R.id.tv_item_answer_snippet)

                tvSubject.text = qa.subject
                tvDate.text = dateFormat.format(Date(qa.timestamp))
                tvSync.text = if (qa.syncStatus == "SYNCED") "☁️ Firebase" else "💾 SQLite"
                tvQuestion.text = qa.questionText
                tvAnswerSnippet.text = "Answer: ${qa.finalAnswer}"

                if (qa.isBookmarked) {
                    ivBookmark.setColorFilter(ContextCompat.getColor(requireContext(), R.color.warning))
                } else {
                    ivBookmark.setColorFilter(ContextCompat.getColor(requireContext(), R.color.text_muted))
                }

                ivBookmark.setOnClickListener {
                    val newStatus = repository.toggleBookmark(qa.id)
                    qa.isBookmarked = newStatus
                    if (newStatus) {
                        ivBookmark.setColorFilter(ContextCompat.getColor(requireContext(), R.color.warning))
                        Toast.makeText(requireContext(), "Bookmarked ⭐", Toast.LENGTH_SHORT).show()
                    } else {
                        ivBookmark.setColorFilter(ContextCompat.getColor(requireContext(), R.color.text_muted))
                        Toast.makeText(requireContext(), "Removed from bookmarks", Toast.LENGTH_SHORT).show()
                    }
                }

                // Delete Question (FR-LIB-07)
                ivDelete.setOnClickListener {
                    AlertDialog.Builder(requireContext())
                        .setTitle("Delete Question")
                        .setMessage("Are you sure you want to delete this question from your study history?")
                        .setPositiveButton("Delete") { _, _ ->
                            repository.deleteQuestionAnswer(qa.id)
                            loadLibraryData()
                            Toast.makeText(requireContext(), "Deleted question from history", Toast.LENGTH_SHORT).show()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }

                cardView.setOnClickListener {
                    showQuestionDetailDialog(qa)
                }

                layoutLibraryList.addView(cardView)
            }
        }
    }

    private fun showQuestionDetailDialog(qa: QuestionAnswer) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_question_detail, null)
        val tvDialogSubject = dialogView.findViewById<TextView>(R.id.tv_dialog_subject)
        val tvDialogQuestion = dialogView.findViewById<TextView>(R.id.tv_dialog_question)
        val ivDialogImage = dialogView.findViewById<ImageView>(R.id.iv_dialog_image)
        val tvDialogFinal = dialogView.findViewById<TextView>(R.id.tv_dialog_final_answer)
        val layoutDialogSteps = dialogView.findViewById<LinearLayout>(R.id.layout_dialog_steps)
        val tvDialogSimplified = dialogView.findViewById<TextView>(R.id.tv_dialog_simplified)
        val btnCloseDialog = dialogView.findViewById<TextView>(R.id.btn_close_dialog)

        tvDialogSubject.text = "${qa.subject} (${qa.confidenceScore}% Confidence)"
        tvDialogQuestion.text = qa.questionText
        if (!qa.imageUri.isNullOrBlank()) {
            val bitmap = ImageUtils.loadOrientedBitmap(
                requireContext(),
                android.net.Uri.parse(qa.imageUri),
                maxDimension = 900
            )
            if (bitmap != null) {
                ivDialogImage.setImageBitmap(bitmap)
                ivDialogImage.visibility = View.VISIBLE
            }
        }
        tvDialogFinal.text = qa.finalAnswer
        tvDialogSimplified.text = if (qa.simplifiedExplanation.isNotBlank()) qa.simplifiedExplanation else "Focus on the main variables and fundamental formulas."

        layoutDialogSteps.removeAllViews()
        val steps = qa.getStepsList()
        for (stepText in steps) {
            val stepView = LayoutInflater.from(requireContext()).inflate(R.layout.item_step_card, layoutDialogSteps, false)
            val tvStepText = stepView.findViewById<TextView>(R.id.tv_step_text)
            tvStepText.text = stepText
            layoutDialogSteps.addView(stepView)
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        btnCloseDialog.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
