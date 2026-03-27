package com.example.tasks.dto

data class ErrorResponse(
    val message: String,
    val errors: List<String> = emptyList()
)
