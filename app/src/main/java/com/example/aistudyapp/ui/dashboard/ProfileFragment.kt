package com.example.aistudyapp.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.aistudyapp.MainActivity
import com.example.aistudyapp.R
import com.example.aistudyapp.data.repository.StudyRepository

class ProfileFragment : Fragment() {

    private lateinit var repository: StudyRepository

    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileLevel: TextView
    private lateinit var tvProfileXpText: TextView
    private lateinit var progressProfileXp: ProgressBar

    private lateinit var spinnerLevel: Spinner
    private lateinit var spinnerStyle: Spinner
    private lateinit var btnSaveProfile: TextView

    private lateinit var etGeminiKey: android.widget.EditText
    private lateinit var etFirebaseId: android.widget.EditText
    private lateinit var tvCloudStatus: TextView
    private lateinit var btnSaveCloud: TextView

    private lateinit var layoutBadges: LinearLayout
    private lateinit var layoutLeaderboard: LinearLayout
    private lateinit var btnLogout: View

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        repository = StudyRepository(requireContext())

        tvProfileName = view.findViewById(R.id.tv_profile_name)
        tvProfileEmail = view.findViewById(R.id.tv_profile_email)
        tvProfileLevel = view.findViewById(R.id.tv_profile_level)
        tvProfileXpText = view.findViewById(R.id.tv_profile_xp_text)
        progressProfileXp = view.findViewById(R.id.progress_profile_xp)

        spinnerLevel = view.findViewById(R.id.spinner_profile_level)
        spinnerStyle = view.findViewById(R.id.spinner_profile_style)
        btnSaveProfile = view.findViewById(R.id.btn_save_profile_prefs)

        etGeminiKey = view.findViewById(R.id.et_profile_gemini_key)
        etFirebaseId = view.findViewById(R.id.et_profile_firebase_id)
        tvCloudStatus = view.findViewById(R.id.tv_cloud_sync_status)
        btnSaveCloud = view.findViewById(R.id.btn_save_cloud_settings)

        layoutBadges = view.findViewById(R.id.layout_profile_badges)
        layoutLeaderboard = view.findViewById(R.id.layout_profile_leaderboard)
        btnLogout = view.findViewById(R.id.btn_logout)

        setupSpinners()
        setupListeners()
        loadProfileData()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadProfileData()
    }

    private fun setupSpinners() {
        val levels = arrayOf(
            "Middle School (Grades 6 - 9)",
            "High School (Grades 10 - 12)",
            "College / University"
        )
        val levelAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, levels)
        levelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerLevel.adapter = levelAdapter

        val styles = arrayOf(
            "Step-by-step Explanation",
            "Concise & Key Formulas",
            "Detailed & In-depth Analysis"
        )
        val styleAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, styles)
        styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStyle.adapter = styleAdapter
    }

    private fun setupListeners() {
        btnSaveProfile.setOnClickListener {
            val user = repository.getUser()
            val newLevel = spinnerLevel.selectedItem.toString()
            val newStyle = spinnerStyle.selectedItem.toString()

            repository.updateUserProfile(
                name = user.name,
                email = user.email,
                level = newLevel,
                subjects = user.targetSubjects,
                style = newStyle
            )
            Toast.makeText(requireContext(), "Successfully updated profile preferences! AI will adjust its explanation style.", Toast.LENGTH_SHORT).show()
        }

        btnSaveCloud.setOnClickListener {
            val key = etGeminiKey.text.toString().trim()
            val projectId = etFirebaseId.text.toString().trim()
            repository.sessionManager.setGeminiApiKey(key)
            if (projectId.isNotBlank()) {
                repository.sessionManager.setFirebaseProjectId(projectId)
            }
            Toast.makeText(requireContext(), "Saved AI & Firebase Cloud Sync configuration!", Toast.LENGTH_SHORT).show()
            updateCloudStatusText()
        }

        btnLogout.setOnClickListener {
            repository.logout()
            Toast.makeText(requireContext(), "Logged out of account", Toast.LENGTH_SHORT).show()
            val intent = Intent(requireContext(), MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }
    }

    private fun loadProfileData() {
        val user = repository.getUser()
        tvProfileName.text = user.name
        tvProfileEmail.text = user.email
        tvProfileLevel.text = "Level ${user.level} Scholar"

        val targetXp = user.level * 200
        tvProfileXpText.text = "${user.totalXp} / $targetXp XP"
        progressProfileXp.max = targetXp
        progressProfileXp.progress = minOf(user.totalXp, targetXp)

        // Select current level in spinner
        val levelIndex = when {
            user.educationLevel.contains("Middle") || user.educationLevel.contains("THCS") -> 0
            user.educationLevel.contains("College") || user.educationLevel.contains("University") || user.educationLevel.contains("Đại học") -> 2
            else -> 1
        }
        spinnerLevel.setSelection(levelIndex)

        // Select current style in spinner
        val styleIndex = when {
            user.explanationStyle.contains("Concise") || user.explanationStyle.contains("Ngắn gọn") -> 1
            user.explanationStyle.contains("Detailed") || user.explanationStyle.contains("Chi tiết") -> 2
            else -> 0
        }
        spinnerStyle.setSelection(styleIndex)

        etGeminiKey.setText(repository.sessionManager.getGeminiApiKey())
        etFirebaseId.setText(repository.sessionManager.getFirebaseProjectId())
        updateCloudStatusText()

        renderBadges()
        renderLeaderboard(user.name, user.totalXp)
    }

    private fun updateCloudStatusText() {
        val hasKey = repository.sessionManager.getGeminiApiKey().length >= 20
        val isOnline = repository.cloudSync.isOnline()
        val aiStatus = if (hasKey) "Gemini Live AI (Cloud)" else "AI Study Engine (Embedded)"
        val cloudStatus = if (isOnline) "Firebase Connected ☁️" else "Offline Mode (SQLite) 💾"
        tvCloudStatus.text = "AI: $aiStatus • Sync: $cloudStatus"
    }

    private fun renderBadges() {
        layoutBadges.removeAllViews()
        val badges = repository.getBadges()

        for (badge in badges) {
            val cardView = LayoutInflater.from(requireContext()).inflate(R.layout.item_badge_card, layoutBadges, false)
            val ivIcon = cardView.findViewById<ImageView>(R.id.iv_badge_icon)
            val tvTitle = cardView.findViewById<TextView>(R.id.tv_badge_title)
            val tvDesc = cardView.findViewById<TextView>(R.id.tv_badge_desc)
            val tvStatus = cardView.findViewById<TextView>(R.id.tv_badge_status)

            tvTitle.text = badge.title
            tvDesc.text = badge.description

            if (badge.isUnlocked) {
                ivIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.warning))
                tvStatus.text = "✓ Unlocked"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_ai)
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.badge_ai_text))
            } else {
                ivIcon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.text_muted))
                tvStatus.text = badge.progress
                tvStatus.setBackgroundResource(R.drawable.bg_chip_unselected)
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }

            layoutBadges.addView(cardView)
        }
    }

    private fun renderLeaderboard(currentUserName: String, currentUserXp: Int) {
        layoutLeaderboard.removeAllViews()

        val leaderboardEntries = listOf(
            Triple("1. Emily Lin", 1450, "Level 8"),
            Triple("2. Marcus Vance", 1120, "Level 6"),
            Triple("3. Ryan Howard", 940, "Level 5"),
            Triple("4. $currentUserName (You)", currentUserXp, "Level 4"),
            Triple("5. Sarah Connor", 680, "Level 4")
        )

        for ((name, xp, level) in leaderboardEntries) {
            val rowView = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(16, 16, 16, 16)
            }

            val tvName = TextView(requireContext()).apply {
                text = name
                textSize = 13f
                setTextColor(if (name.contains("(You)")) ContextCompat.getColor(requireContext(), R.color.primary) else ContextCompat.getColor(requireContext(), R.color.text_primary))
                if (name.contains("(You)")) {
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvXp = TextView(requireContext()).apply {
                text = "$xp XP • $level"
                textSize = 12f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.warning))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            rowView.addView(tvName)
            rowView.addView(tvXp)
            layoutLeaderboard.addView(rowView)
        }
    }
}
