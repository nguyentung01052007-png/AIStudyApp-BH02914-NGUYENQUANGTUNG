package com.example.aistudyapp

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.aistudyapp.data.repository.StudyRepository

class MainActivity : AppCompatActivity() {

    private var isPasswordVisible = false
    private lateinit var repository: StudyRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = StudyRepository(this)

        //  If user is already logged in navigate to Dashboard
        if (repository.sessionManager.isLoggedIn()) {
            val intent = Intent(this, DashboardActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        val etIdentifier = findViewById<EditText>(R.id.et_identifier)
        val etPassword = findViewById<EditText>(R.id.et_password)
        val ivTogglePassword = findViewById<ImageView>(R.id.iv_toggle_password)
        val btnLogin = findViewById<View>(R.id.btn_login)
        val tvRegister = findViewById<View>(R.id.tv_register)

        // fill demo account email
        if (etIdentifier?.text.isNullOrBlank()) {
            etIdentifier?.setText("student@brightpath.edu")
        }

        // Toggle password visibility
        ivTogglePassword?.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                ivTogglePassword.setColorFilter(getColor(R.color.primary))
            } else {
                etPassword?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                ivTogglePassword.setColorFilter(getColor(R.color.text_muted))
            }
            etPassword?.text?.let { text -> etPassword.setSelection(text.length) }
        }

        // Login
        btnLogin?.setOnClickListener {
            val email = etIdentifier?.text?.toString()?.trim() ?: ""
            val password = etPassword?.text?.toString() ?: ""

            if (email.isBlank()) {
                Toast.makeText(this, "enter a email or a username", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val loggedInUser = repository.loginUser(email, password)
            if (loggedInUser != null) {
                Toast.makeText(this, "Logged in completed welcome ${loggedInUser.name}", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, DashboardActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Email or password is incorrect check again", Toast.LENGTH_SHORT).show()
            }
        }

        // Navigate to RegisterActivity (FR-AUTH-01)
        tvRegister?.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }
}
