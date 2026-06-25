package com.example.calculator

import kotlin.math.*

object MathParser {
    fun evaluate(str: String, useDegrees: Boolean = true): Double {
        if (str.isBlank()) return 0.0
        
        val cleanStr = preprocess(str)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "3.141592653589793")
            .replace("e", "2.718281828459045")
            
        return ParserState(cleanStr, useDegrees).parse()
    }

    private class ParserState(val str: String, val useDegrees: Boolean) {
        var pos = -1
        var ch = -1

        fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw RuntimeException("Unexpected character: " + str[pos].toChar())
            return x
        }

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                if (eat('+'.code)) x += parseTerm()
                else if (eat('-'.code)) x -= parseTerm()
                else break
            }
            return x
        }

        fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                if (eat('*'.code)) x *= parseFactor()
                else if (eat('/'.code)) {
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    x /= divisor
                }
                else break
            }
            return x
        }

        fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw RuntimeException("Missing closing parenthesis")
            } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
                while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
                val numStr = str.substring(startPos, pos)
                x = numStr.toDoubleOrNull() ?: 0.0
            } else if (ch >= 'a'.code && ch <= 'z'.code) {
                while (ch >= 'a'.code && ch <= 'z'.code) nextChar()
                val func = str.substring(startPos, pos)
                if (eat('('.code)) {
                    val arg = parseExpression()
                    if (!eat(')'.code)) throw RuntimeException("Missing closing parenthesis for $func")
                    x = when (func) {
                        "sin" -> if (useDegrees) sin(Math.toRadians(arg)) else sin(arg)
                        "cos" -> if (useDegrees) cos(Math.toRadians(arg)) else cos(arg)
                        "tan" -> if (useDegrees) tan(Math.toRadians(arg)) else tan(arg)
                        "sqrt" -> {
                            if (arg < 0.0) throw ArithmeticException("Square root of negative number")
                            sqrt(arg)
                        }
                        "log" -> log10(arg)
                        "ln" -> ln(arg)
                        else -> throw RuntimeException("Unknown function: $func")
                    }
                } else {
                    throw RuntimeException("Missing '(' after $func")
                }
            } else {
                throw RuntimeException("Unexpected character: ${if (ch == -1) "EOF" else ch.toChar().toString()}")
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }

            while (eat('%'.code)) {
                x /= 100.0
            }

            return x
        }
    }

    private fun preprocess(str: String): String {
        // Automatically close open parentheses at the end to allow partial evaluation
        var closedStr = str
        var openCount = 0
        for (i in closedStr.indices) {
            if (closedStr[i] == '(') openCount++
            else if (closedStr[i] == ')') openCount--
        }
        while (openCount > 0) {
            closedStr += ")"
            openCount--
        }

        // Add implicit multiplication (e.g., "2(3)" -> "2*(3)", "2π" -> "2*π", "π(" -> "π*(", ")(" -> ")*(")
        val result = StringBuilder()
        for (i in closedStr.indices) {
            val curr = closedStr[i]
            result.append(curr)
            if (i < closedStr.length - 1) {
                val next = closedStr[i + 1]
                
                // Conditions for implicit multiplication
                val isCurrDigitOrDotOrConstOrPercent = curr.isDigit() || curr == '.' || curr == 'π' || curr == 'e' || curr == '%' || curr == ')'
                val isNextDigitOrDotOrConstOrFuncOrOpen = next.isDigit() || next == 'π' || next == 'e' || next == '(' || 
                        (next.isLetter() && next != 'e' && next != 'p') // avoid internal characters of constants
                
                if (isCurrDigitOrDotOrConstOrPercent && isNextDigitOrDotOrConstOrFuncOrOpen) {
                    val isPartOfSameNumber = (curr.isDigit() || curr == '.') && (next.isDigit() || next == '.')
                    if (!isPartOfSameNumber) {
                        result.append("*")
                    }
                }
            }
        }
        return result.toString()
    }
}
