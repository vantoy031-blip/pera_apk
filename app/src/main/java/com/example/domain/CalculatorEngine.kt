package com.example.domain

import java.math.BigDecimal

/**
 * Deterministic standalone calculator engine supporting:
 * +, -, ×, ÷, %, decimal, multiple chained operations, undo/clear, and safe error handling.
 * Completely independent from financial records until user explicitly taps "Use in Transaction".
 */
data class CalculatorState(
    val display: String = "0",
    val expressionPreview: String = "",
    val error: String? = null,
    val lastNumericValue: BigDecimal? = null,
    val history: List<String> = emptyList()
)

class CalculatorEngine {
    private var currentInput: String = "0"
    private var accumulator: BigDecimal? = null
    private var pendingOperator: String? = null
    private var resetOnNextDigit: Boolean = false
    private var errorMessage: String? = null
    private var historyList: MutableList<String> = mutableListOf()
    private val undoStack = ArrayDeque<String>()

    fun state(): CalculatorState {
        val preview = buildString {
            val acc = accumulator
            val op = pendingOperator
            if (acc != null && op != null) {
                append(CalculationEngine.formatDecimal(acc))
                append(" ")
                append(op)
            }
        }
        val formattedDisplay = if (errorMessage != null) {
            errorMessage!!
        } else {
            val parsed = runCatching { BigDecimal(currentInput) }.getOrNull()
            if (parsed != null && !currentInput.endsWith(".")) {
                if (currentInput.contains(".") && currentInput.endsWith("0")) {
                    currentInput
                } else {
                    CalculationEngine.formatDecimal(parsed)
                }
            } else {
                currentInput
            }
        }
        val lastVal = if (errorMessage == null) runCatching { BigDecimal(currentInput) }.getOrNull() else null
        return CalculatorState(
            display = formattedDisplay,
            expressionPreview = preview,
            error = errorMessage,
            lastNumericValue = lastVal,
            history = historyList.toList()
        )
    }

    private fun pushUndo() {
        if (undoStack.size > 20) undoStack.removeFirst()
        undoStack.addLast("$currentInput|${accumulator?.toPlainString() ?: ""}|${pendingOperator ?: ""}|$resetOnNextDigit")
    }

    fun onUndo(): CalculatorState {
        if (undoStack.isEmpty()) return state()
        val snap = undoStack.removeLast().split("|")
        if (snap.size == 4) {
            currentInput = snap[0]
            accumulator = snap[1].takeIf { it.isNotEmpty() }?.let { BigDecimal(it) }
            pendingOperator = snap[2].takeIf { it.isNotEmpty() }
            resetOnNextDigit = snap[3].toBoolean()
            errorMessage = null
        }
        return state()
    }

    fun onDigit(digit: String): CalculatorState {
        if (errorMessage != null) {
            pushUndo()
            clearInternal()
        } else if (resetOnNextDigit) {
            pushUndo()
            currentInput = if (digit == ".") "0." else digit
            resetOnNextDigit = false
            return state()
        } else if (digit == ".") {
            if (currentInput.contains(".")) return state()
            pushUndo()
            currentInput += "."
            return state()
        } else if (currentInput.replace("-", "").replace(".", "").length >= 15) {
            return state()
        } else {
            pushUndo()
        }
        currentInput = if (currentInput == "0") digit else currentInput + digit
        return state()
    }

    fun onBackspace(): CalculatorState {
        if (errorMessage != null) {
            pushUndo()
            clearInternal()
            return state()
        }
        if (resetOnNextDigit || currentInput == "0") return state()
        pushUndo()
        currentInput = if (currentInput.length <= 1 || (currentInput.length == 2 && currentInput.startsWith("-"))) {
            "0"
        } else {
            currentInput.dropLast(1)
        }
        return state()
    }

    fun onClear(): CalculatorState {
        if (currentInput == "0" && accumulator == null && pendingOperator == null && errorMessage == null) {
            return state()
        }
        pushUndo()
        clearInternal()
        return state()
    }

    private fun clearInternal() {
        currentInput = "0"
        accumulator = null
        pendingOperator = null
        resetOnNextDigit = false
        errorMessage = null
    }

    fun onOperator(op: String): CalculatorState {
        if (errorMessage != null) return state()
        val current = runCatching { BigDecimal(currentInput) }.getOrNull() ?: return state()
        pushUndo()
        if (accumulator != null && pendingOperator != null && !resetOnNextDigit) {
            val result = executeBinary(accumulator!!, current, pendingOperator!!)
            if (result == null) {
                errorMessage = "শূন্য দিয়ে ভাগ করা যায় না!"
                return state()
            }
            accumulator = result
            currentInput = result.stripTrailingZeros().toPlainString()
        } else {
            accumulator = current
        }
        pendingOperator = op
        resetOnNextDigit = true
        return state()
    }

    fun onPercent(): CalculatorState {
        if (errorMessage != null) return state()
        val current = runCatching { BigDecimal(currentInput) }.getOrNull() ?: return state()
        pushUndo()
        val acc = accumulator
        val op = pendingOperator
        val result = if (acc != null && (op == "+" || op == "-")) {
            CalculationEngine.percentageOf(current, acc)
        } else {
            CalculationEngine.divide(current, BigDecimal(100)) ?: BigDecimal.ZERO
        }
        currentInput = result.stripTrailingZeros().toPlainString()
        resetOnNextDigit = true
        return state()
    }

    fun onEquals(): CalculatorState {
        if (errorMessage != null) return state()
        val acc = accumulator ?: return state()
        val op = pendingOperator ?: return state()
        val current = runCatching { BigDecimal(currentInput) }.getOrNull() ?: return state()
        pushUndo()
        val result = executeBinary(acc, current, op)
        if (result == null) {
            errorMessage = "শূন্য দিয়ে ভাগ করা যায় না!"
            return state()
        }
        val line = "${CalculationEngine.formatDecimal(acc)} $op ${CalculationEngine.formatDecimal(current)} = ${CalculationEngine.formatDecimal(result)}"
        historyList.add(0, line)
        if (historyList.size > 15) historyList.removeAt(historyList.lastIndex)
        currentInput = if (result.compareTo(BigDecimal.ZERO) == 0) "0" else result.stripTrailingZeros().toPlainString()
        accumulator = null
        pendingOperator = null
        resetOnNextDigit = true
        return state()
    }

    private fun executeBinary(a: BigDecimal, b: BigDecimal, op: String): BigDecimal? {
        return when (op) {
            "+" -> CalculationEngine.add(a, b)
            "-" -> CalculationEngine.subtract(a, b)
            "×", "*" -> CalculationEngine.multiply(a, b)
            "÷", "/" -> CalculationEngine.divide(a, b)
            else -> b
        }
    }
}
