package com.example.aistudyapp.data.model

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val isUnlocked: Boolean = false,
    val progress: String = "0/1"
)
