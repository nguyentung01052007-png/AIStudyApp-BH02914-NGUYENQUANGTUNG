package com.example.aistudyapp.data.local

import java.security.MessageDigest

object PasswordSecurity {

    private const val SALT = "AI_STUDY_MENTOR_2026_SECURE_SALT"

    fun hashPassword(password: String): String {
        val salted = password + SALT
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(salted.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(rawPassword: String, storedHash: String): Boolean {
        // Support legacy plain demo password check or hashed check
        if (rawPassword == storedHash) return true
        val computedHash = hashPassword(rawPassword)
        return computedHash.equals(storedHash, ignoreCase = true)
    }
}
