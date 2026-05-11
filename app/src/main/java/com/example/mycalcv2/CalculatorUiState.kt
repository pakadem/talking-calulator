package com.example.mycalcv2

data class CalculatorUiState(
    val expression: String = "",
    val result: String = "0",
    val isVoiceActive: Boolean = false,
    val error: String? = null
)