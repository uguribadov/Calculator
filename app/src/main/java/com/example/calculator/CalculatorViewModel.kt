package com.example.calculator

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class Calculation(
    val formula: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

class CalculatorViewModel : ViewModel() {

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    private val _realtimeResult = MutableStateFlow("")
    val realtimeResult: StateFlow<String> = _realtimeResult.asStateFlow()

    private val _isDegrees = MutableStateFlow(true)
    val isDegrees: StateFlow<Boolean> = _isDegrees.asStateFlow()

    private val _history = MutableStateFlow<List<Calculation>>(emptyList())
    val history: StateFlow<List<Calculation>> = _history.asStateFlow()

    private val _isAdvancedOpen = MutableStateFlow(false)
    val isAdvancedOpen: StateFlow<Boolean> = _isAdvancedOpen.asStateFlow()

    private val _isHistoryOpen = MutableStateFlow(false)
    val isHistoryOpen: StateFlow<Boolean> = _isHistoryOpen.asStateFlow()

    private val _isCalculated = MutableStateFlow(false)
    val isCalculated: StateFlow<Boolean> = _isCalculated.asStateFlow()

    fun onDigitClick(digit: String) {
        if (_isCalculated.value) {
            _input.value = digit
            _isCalculated.value = false
        } else {
            _input.value += digit
        }
        recalculate()
    }

    fun onOperatorClick(operator: String) {
        if (_isCalculated.value) {
            // Start a new calculation using the previous result
            val currentResult = _realtimeResult.value
            if (currentResult.isNotEmpty() && currentResult != "Error") {
                _input.value = currentResult + " " + operator + " "
            } else {
                _input.value = "0 " + operator + " "
            }
            _isCalculated.value = false
        } else {
            val curr = _input.value
            if (curr.isEmpty() && (operator == "-" || operator == "+")) {
                _input.value += operator
            } else if (curr.isNotEmpty()) {
                // If it ends with an operator already, replace it
                val trimmed = curr.trim()
                if (trimmed.endsWith("+") || trimmed.endsWith("-") || trimmed.endsWith("×") || trimmed.endsWith("÷") || trimmed.endsWith("^")) {
                    // Replace previous operator
                    val parts = trimmed.split(" ")
                    if (parts.size > 1) {
                        _input.value = parts.subList(0, parts.size - 1).joinToString(" ") + " " + operator + " "
                    } else {
                        _input.value = operator + " "
                    }
                } else {
                    _input.value += " " + operator + " "
                }
            }
        }
        recalculate()
    }

    fun onFunctionClick(funcName: String) {
        val funcStr = if (funcName == "sqrt") "sqrt(" else "$funcName("
        if (_isCalculated.value) {
            _input.value = funcStr
            _isCalculated.value = false
        } else {
            _input.value += funcStr
        }
        recalculate()
    }

    fun onConstantClick(constant: String) {
        if (_isCalculated.value) {
            _input.value = constant
            _isCalculated.value = false
        } else {
            _input.value += constant
        }
        recalculate()
    }

    fun onParenthesisClick(parenthesis: String) {
        if (_isCalculated.value) {
            _input.value = parenthesis
            _isCalculated.value = false
        } else {
            _input.value += parenthesis
        }
        recalculate()
    }

    fun onPercentageClick() {
        if (_isCalculated.value) {
            val currentResult = _realtimeResult.value
            if (currentResult.isNotEmpty() && currentResult != "Error") {
                _input.value = currentResult + "%"
            }
            _isCalculated.value = false
        } else if (_input.value.isNotEmpty()) {
            _input.value += "%"
        }
        recalculate()
    }

    fun onDecimalClick() {
        if (_isCalculated.value) {
            _input.value = "0."
            _isCalculated.value = false
        } else {
            val curr = _input.value
            // Find the last token to see if it already contains a decimal point
            val lastToken = curr.split(" ", "(", "+", "-", "×", "÷", "^").lastOrNull() ?: ""
            if (!lastToken.contains(".")) {
                if (lastToken.isEmpty() || lastToken.endsWith("%") || lastToken.endsWith("π") || lastToken.endsWith("e")) {
                    _input.value += "0."
                } else {
                    _input.value += "."
                }
            }
        }
        recalculate()
    }

    fun onClearClick() {
        _input.value = ""
        _realtimeResult.value = ""
        _isCalculated.value = false
    }

    fun onBackspaceClick() {
        if (_isCalculated.value) {
            _input.value = ""
            _realtimeResult.value = ""
            _isCalculated.value = false
            return
        }

        val curr = _input.value
        if (curr.isEmpty()) return

        // Check for functions to delete them atomically
        val functions = listOf("sin(", "cos(", "tan(", "log(", "sqrt(", "ln(")
        var deleted = false
        for (func in functions) {
            if (curr.endsWith(func)) {
                _input.value = curr.substring(0, curr.length - func.length)
                deleted = true
                break
            }
        }

        if (!deleted) {
            // Also check for spaced operators e.g. " + "
            if (curr.endsWith(" ")) {
                val trimmed = curr.trimEnd()
                if (trimmed.endsWith("+") || trimmed.endsWith("-") || trimmed.endsWith("×") || trimmed.endsWith("÷") || trimmed.endsWith("^")) {
                    // Remove operator and spaces around it
                    _input.value = curr.substring(0, curr.length - 3)
                    deleted = true
                }
            }
        }

        if (!deleted) {
            _input.value = curr.substring(0, curr.length - 1)
        }

        recalculate()
    }

    fun onEqualClick() {
        val formula = _input.value
        if (formula.isEmpty()) return

        try {
            val resultValue = MathParser.evaluate(formula, _isDegrees.value)
            val formattedResult = formatResult(resultValue)
            _realtimeResult.value = formattedResult
            
            // Add calculation to history if not duplicate of the last entry
            val currentHistory = _history.value
            val isDuplicate = currentHistory.firstOrNull()?.let { 
                it.formula == formula && it.result == formattedResult 
            } ?: false
            
            if (!isDuplicate) {
                _history.value = listOf(Calculation(formula, formattedResult)) + currentHistory
            }
            
            _isCalculated.value = true
        } catch (e: Exception) {
            _realtimeResult.value = "Error"
        }
    }

    fun toggleDegrees() {
        _isDegrees.value = !_isDegrees.value
        recalculate()
    }

    fun toggleAdvanced() {
        _isAdvancedOpen.value = !_isAdvancedOpen.value
    }

    fun setAdvancedOpen(open: Boolean) {
        _isAdvancedOpen.value = open
    }

    fun toggleHistory() {
        _isHistoryOpen.value = !_isHistoryOpen.value
    }

    fun clearHistory() {
        _history.value = emptyList()
    }

    fun selectHistoryItem(calculation: Calculation) {
        _input.value = calculation.formula
        _realtimeResult.value = calculation.result
        _isCalculated.value = true
        _isHistoryOpen.value = false
    }

    private fun recalculate() {
        val formula = _input.value
        if (formula.isEmpty()) {
            _realtimeResult.value = ""
            return
        }
        try {
            val resultValue = MathParser.evaluate(formula, _isDegrees.value)
            _realtimeResult.value = formatResult(resultValue)
        } catch (e: Exception) {
            // Do not show error during typing unless it's a critical error or final evaluation
            // Just keep the last successful preview or leave it blank
        }
    }

    private fun formatResult(value: Double): String {
        if (value.isNaN()) return "Error"
        if (value.isInfinite()) return "Infinity"

        // If integer or effectively an integer, drop .0
        if (value % 1.0 == 0.0 && value < 1e12 && value > -1e12) {
            return value.toLong().toString()
        }

        // Limit to 8 decimal places and remove trailing zeros
        val formatted = String.format(Locale.US, "%.8f", value)
        if (formatted.contains(".")) {
            var trimmed = formatted.dropLastWhile { it == '0' }
            if (trimmed.endsWith(".")) {
                trimmed = trimmed.dropLast(1)
            }
            return trimmed
        }
        return formatted
    }
}
