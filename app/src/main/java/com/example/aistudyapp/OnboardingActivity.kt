package com.example.aistudyapp

import android.content.Intent
import android.os.Bundle
import android.widget.CheckBox
import android.widget.RadioGroup
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.aistudyapp.data.repository.StudyRepository

class OnboardingActivity : AppCompatActivity() {

    private lateinit var repository: StudyRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_onboarding)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = StudyRepository(this)

        val rgEducation = findViewById<RadioGroup>(R.id.rg_education_level)
        val cbMath = findViewById<CheckBox>(R.id.cb_math)
        val cbPhysics = findViewById<CheckBox>(R.id.cb_physics)
        val cbCs = findViewById<CheckBox>(R.id.cb_cs)
        val cbChemistry = findViewById<CheckBox>(R.id.cb_chemistry)
        val rgStyle = findViewById<RadioGroup>(R.id.rg_style)
        val btnSave = findViewById<RelativeLayout>(R.id.btn_save_onboarding)

        btnSave.setOnClickListener {
            val selectedEducationId = rgEducation.checkedRadioButtonId
            val educationLevel = when (selectedEducationId) {
                R.id.rb_thcs -> "THCS"
                R.id.rb_undergrad -> "Collage"
                else -> "THPT"
            }

            val subjectsList = mutableListOf<String>()
            if (cbMath.isChecked) subjectsList.add("Math")
            if (cbPhysics.isChecked) subjectsList.add("Physic")
            if (cbChemistry.isChecked) subjectsList.add("Chemistry")
            if (cbCs.isChecked) subjectsList.add("Computer Science")

            val targetSubjects = if (subjectsList.isNotEmpty()) {
                subjectsList.joinToString(", ")
            } else {
                "General"
            }

            val selectedStyleId = rgStyle.checkedRadioButtonId
            val style = when (selectedStyleId) {
                R.id.rb_concise -> "Short with Equation"
                R.id.rb_visual -> "Detailed explanation"
                else -> "Explanation Step by Step"
            }

            // Save user preferences
            val currentUser = repository.getUser()
            repository.updateUserProfile(
                name = currentUser.name,
                email = currentUser.email,
                level = educationLevel,
                subjects = targetSubjects,
                style = style
            )

            Toast.makeText(this, "Sucessfully Saved", Toast.LENGTH_SHORT).show()

            // Navigate to main DashboardActivity
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}
