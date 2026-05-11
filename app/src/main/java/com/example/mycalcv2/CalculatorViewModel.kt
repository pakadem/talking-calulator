package com.example.mycalcv2

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import net.objecthunter.exp4j.ExpressionBuilder

class CalculatorViewModel : ViewModel() {
    // TODO: Replace with your actual Gemini API Key
    private val GEMINI_API_KEY = "AIzaSyCLTcoJDAAV53bwx4up6pBshCjlAwnyXZg"
    
    private val generativeModel = GenerativeModel(
        modelName = "gemini-1.5-flash",
        apiKey = GEMINI_API_KEY
    )

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private val _speechEvents = MutableSharedFlow<String>()
    val speechEvents: SharedFlow<String> = _speechEvents.asSharedFlow()

    fun onButtonClick(label: String) {
        when (label) {
            "C" -> clear()
            "DEL" -> delete()
            "=" -> evaluate { result -> emitSpeech("The result is $result") }
            "±" -> toggleSign()
            "%" -> appendPercentage()
            else -> appendExpression(label)
        }
    }

    private fun emitSpeech(text: String) {
        viewModelScope.launch {
            _speechEvents.emit(text)
        }
    }

    private fun appendExpression(value: String) {
        _uiState.update { it.copy(expression = it.expression + value, error = null) }
    }

    private fun clear() {
        _uiState.update { CalculatorUiState() }
    }

    private fun delete() {
        _uiState.update {
            if (it.expression.isNotEmpty()) {
                it.copy(expression = it.expression.dropLast(1))
            } else it
        }
    }

    private fun toggleSign() {
        _uiState.update { state ->
            val expr = state.expression
            if (expr.isEmpty()) {
                state.copy(expression = "-")
            } else {
                state.copy(expression = if (expr.startsWith("-")) expr.substring(1) else "-$expr")
            }
        }
    }

    private fun appendPercentage() {
        _uiState.update { it.copy(expression = it.expression + "/100") }
    }

    fun evaluate(onSuccess: (String) -> Unit = {}) {
        val currentExpr = _uiState.value.expression
        if (currentExpr.isEmpty()) return

        try {
            val expression = ExpressionBuilder(currentExpr.replace("×", "*").replace("÷", "/")).build()
            val result = expression.evaluate()
            val resultString = if (result % 1.0 == 0.0) {
                result.toLong().toString()
            } else {
                result.toString()
            }
            _uiState.update { it.copy(result = resultString, expression = resultString) }
            onSuccess(resultString)
        } catch (e: Exception) {
            _uiState.update { it.copy(error = "Invalid Expression") }
            emitSpeech("Invalid expression")
        }
    }

    fun handleVoiceInput(command: String) {
        if (GEMINI_API_KEY.isEmpty()) {
            // Fallback to simple parsing if no API key is provided
            handleVoiceInputFallback(command)
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isVoiceActive = true, expression = "Thinking...") }
                
                val prompt = "Translate the following calculator voice command into a mathematical expression. " +
                        "If the command implies an operation on the current result (like 'add five'), use the placeholder 'ANS' to represent the current result. " +
                        "Return ONLY the mathematical expression, no text. " +
                        "Examples: 'Five times ten' -> '5*10', 'Add twenty to that' -> 'ANS+20', 'What is 100 divided by 4' -> '100/4'. " +
                        "Command: $command"
                
                val response = generativeModel.generateContent(prompt)
                val expression = response.text?.trim() ?: ""
                
                if (expression.isNotEmpty()) {
                    val finalExpr = if (expression.contains("ANS")) {
                        expression.replace("ANS", _uiState.value.result)
                    } else {
                        expression
                    }
                    
                    _uiState.update { it.copy(expression = finalExpr, isVoiceActive = false) }
                    evaluate { result -> emitSpeech("The result is $result") }
                } else {
                    _uiState.update { it.copy(isVoiceActive = false) }
                    emitSpeech("I didn't understand that command.")
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isVoiceActive = false, error = e.localizedMessage) }
                handleVoiceInputFallback(command)
            }
        }
    }

    private fun handleVoiceInputFallback(command: String) {
        var processed = command.lowercase()
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("add", "+")
            .replace("subtract", "-")
            .replace("zero", "0")
            .replace("one", "1")
            .replace("two", "2")
            .replace("three", "3")
            .replace("four", "4")
            .replace("five", "5")
            .replace("six", "6")
            .replace("seven", "7")
            .replace("eight", "8")
            .replace("nine", "9")
            .replace("point", ".")
            .replace(" ", "")

        if (processed.contains("tocurrent")) {
             val value = processed.replace("+", "").replace("tocurrent", "")
             _uiState.update { it.copy(expression = it.result + "+" + value) }
        } else {
            _uiState.update { it.copy(expression = processed) }
        }
        
        evaluate { result -> emitSpeech("The result is $result") }
    }

    
    fun setVoiceActive(active: Boolean) {
        _uiState.update { it.copy(isVoiceActive = active) }
    }
}
