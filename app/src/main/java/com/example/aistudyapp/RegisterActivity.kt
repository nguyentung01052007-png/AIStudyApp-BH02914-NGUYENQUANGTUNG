package com.example.aistudyapp

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.aistudyapp.data.repository.StudyRepository

class RegisterActivity : AppCompatActivity() {

    private var isPasswordVisible = false
    private lateinit var repository: StudyRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        repository = StudyRepository(this)
        setupViews()
    }

    private fun setupViews() {
        val btnBack = findViewById<View>(R.id.btn_back)
        val etFullname = findViewById<EditText>(R.id.et_fullname)
        val etRegEmail = findViewById<EditText>(R.id.et_student_email)
        val etRegPassword = findViewById<EditText>(R.id.et_reg_password)
        val ivRegTogglePassword = findViewById<ImageView>(R.id.iv_reg_toggle_password)
        val etConfirmPassword = findViewById<EditText>(R.id.et_confirm_password)
        val ivMatchStatus = findViewById<ImageView>(R.id.iv_match_status)

        val tvStrengthStatus = findViewById<TextView>(R.id.tv_strength_status)
        val bar1 = findViewById<View>(R.id.bar1)
        val bar2 = findViewById<View>(R.id.bar2)
        val bar3 = findViewById<View>(R.id.bar3)

        val icCritLength = findViewById<ImageView>(R.id.ic_crit_length)
        val tvCritLength = findViewById<TextView>(R.id.tv_crit_length)
        val icCritNumber = findViewById<ImageView>(R.id.ic_crit_number)
        val tvCritNumber = findViewById<TextView>(R.id.tv_crit_number)
        val icCritSpecial = findViewById<ImageView>(R.id.ic_crit_special)
        val tvCritSpecial = findViewById<TextView>(R.id.tv_crit_special)

        val btnRegister = findViewById<View>(R.id.btn_register)
        val layoutLoginNow = findViewById<View>(R.id.layout_login_now)

        btnBack?.setOnClickListener {
            finish()
        }

        ivRegTogglePassword?.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etRegPassword?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                ivRegTogglePassword.setColorFilter(getColor(R.color.primary))
            } else {
                etRegPassword?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                ivRegTogglePassword.setColorFilter(getColor(R.color.text_muted))
            }
            etRegPassword?.text?.let { text -> etRegPassword.setSelection(text.length) }
        }

        etRegPassword?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val pwd = s?.toString() ?: ""
                val hasLen = pwd.length >= 8
                val hasNum = pwd.any { it.isDigit() }
                val hasSpec = pwd.any { !it.isLetterOrDigit() }

                if (icCritLength != null && tvCritLength != null) updateCriterion(hasLen, icCritLength, tvCritLength)
                if (icCritNumber != null && tvCritNumber != null) updateCriterion(hasNum, icCritNumber, tvCritNumber)
                if (icCritSpecial != null && tvCritSpecial != null) updateCriterion(hasSpec, icCritSpecial, tvCritSpecial)

                val score = (if (hasLen) 1 else 0) + (if (hasNum) 1 else 0) + (if (hasSpec) 1 else 0)

                if (tvStrengthStatus != null && bar1 != null && bar2 != null && bar3 != null) {
                    if (pwd.isEmpty() || score <= 1) {
                        tvStrengthStatus.text = getString(R.string.pwd_strength_weak)
                        tvStrengthStatus.setTextColor(ContextCompat.getColor(this@RegisterActivity, R.color.error))
                        bar1.setBackgroundResource(R.drawable.bg_bar_red)
                        bar2.setBackgroundResource(R.drawable.bg_bar_inactive)
                        bar3.setBackgroundResource(R.drawable.bg_bar_inactive)
                    } else if (score == 2) {
                        tvStrengthStatus.text = getString(R.string.pwd_strength_medium)
                        tvStrengthStatus.setTextColor(ContextCompat.getColor(this@RegisterActivity, R.color.warning))
                        bar1.setBackgroundResource(R.drawable.bg_bar_amber)
                        bar2.setBackgroundResource(R.drawable.bg_bar_amber)
                        bar3.setBackgroundResource(R.drawable.bg_bar_inactive)
                    } else {
                        tvStrengthStatus.text = getString(R.string.pwd_strength_strong)
                        tvStrengthStatus.setTextColor(ContextCompat.getColor(this@RegisterActivity, R.color.success))
                        bar1.setBackgroundResource(R.drawable.bg_bar_green)
                        bar2.setBackgroundResource(R.drawable.bg_bar_green)
                        bar3.setBackgroundResource(R.drawable.bg_bar_green)
                    }
                }

                if (ivMatchStatus != null && etConfirmPassword != null) {
                    checkPasswordMatch(pwd, etConfirmPassword.text.toString(), ivMatchStatus)
                }
            }
        })

        etConfirmPassword?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (ivMatchStatus != null && etRegPassword != null) {
                    checkPasswordMatch(etRegPassword.text.toString(), s?.toString() ?: "", ivMatchStatus)
                }
            }
        })

        btnRegister?.setOnClickListener {
            val name = etFullname?.text?.toString()?.trim() ?: ""
            val email = etRegEmail?.text?.toString()?.trim() ?: ""
            val pwd = etRegPassword?.text?.toString() ?: ""
            val confirmPwd = etConfirmPassword?.text?.toString() ?: ""

            if (name.isBlank()) {
                Toast.makeText(this, "Enter your name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (email.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, "Enter a valid email (vd: student@brightpath.edu)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pwd.length < 8) {
                Toast.makeText(this, "Password to be atleast 8 character long", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (pwd != confirmPwd) {
                Toast.makeText(this, "Password isn't the same", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val success = repository.registerUser(name, email, pwd)
            if (success) {
                Toast.makeText(this, "Successfully made a account! customize your profile.", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, OnboardingActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "This email already been signed up. please log in!", Toast.LENGTH_SHORT).show()
            }
        }

        layoutLoginNow?.setOnClickListener {
            finish()
        }
    }

    private fun updateCriterion(isValid: Boolean, icon: ImageView, text: TextView) {
        val activeColor = ContextCompat.getColor(this, R.color.success)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_muted)

        if (isValid) {
            icon.imageTintList = ColorStateList.valueOf(activeColor)
            text.setTextColor(activeColor)
        } else {
            icon.imageTintList = ColorStateList.valueOf(inactiveColor)
            text.setTextColor(inactiveColor)
        }
    }

    private fun checkPasswordMatch(pwd: String, confirmPwd: String, icon: ImageView) {
        val activeColor = ContextCompat.getColor(this, R.color.success)
        val errorColor = ContextCompat.getColor(this, R.color.error)
        val inactiveColor = ContextCompat.getColor(this, R.color.text_muted)

        if (confirmPwd.isEmpty()) {
            icon.imageTintList = ColorStateList.valueOf(inactiveColor)
        } else if (pwd == confirmPwd) {
            icon.imageTintList = ColorStateList.valueOf(activeColor)
        } else {
            icon.imageTintList = ColorStateList.valueOf(errorColor)
        }
    }
}
