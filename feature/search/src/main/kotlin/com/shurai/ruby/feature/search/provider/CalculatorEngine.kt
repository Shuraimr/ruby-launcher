// Pure-Kotlin recursive-descent BigDecimal calculator for instant math in search.
// Why custom parser: avoids external math libraries and gives exact BigDecimal arithmetic with Turkish decimal commas.
// Aramada anlık hesap için saf Kotlin özyinelemeli iniş BigDecimal hesap makinesi.
// Neden özel ayrıştırıcı: dış kütüphane gerektirmez, Türkçe ondalık virgülle kesin BigDecimal hesabı yapar.
package com.shurai.ruby.feature.search.provider

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object CalculatorEngine {

    private val MATH_CONTEXT = MathContext.DECIMAL128
    private val FRACTIONAL_POW_CONTEXT = MathContext(15, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal(100)
    private val SCIENTIFIC_UPPER = BigDecimal("1E15")
    private val SCIENTIFIC_LOWER = BigDecimal("1E-8")
    private const val MAX_EXPONENT = 1_000
    private const val MAX_RESULT_EXPONENT = 300
    private const val MAX_DEPTH = 64
    private const val MAX_FRACTION_DIGITS = 10

    private const val OPERATORS = "+-*/×÷^%"
    private const val ALLOWED_CHARS = "0123456789+-*/×÷^%(),."

    /**
     * Evaluates [rawQuery] when it consists solely of numbers, operators, parentheses, separators and spaces,
     * and contains at least one operator. Returns null for non-math queries or invalid/unsafe arithmetic.
     *
     * [rawQuery] yalnızca sayı, işleç, parantez, ayırıcı ve boşluktan oluşup en az bir işleç içeriyorsa
     * hesaplar. Matematik dışı sorgularda ya da hatalı/sıfıra bölme durumlarında null döner.
     */
    fun evaluate(rawQuery: String): BigDecimal? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return null

        var hasOperator = false
        for (ch in trimmed) {
            if (ch.isWhitespace()) continue
            if (ch !in ALLOWED_CHARS) return null
            if (ch in OPERATORS) hasOperator = true
        }
        if (!hasOperator) return null

        return runCatching {
            val tokens = tokenize(trimmed)
            if (tokens.isEmpty()) return null
            // Ignore bare signed numbers like "+90532" or "-5" (common when searching phone numbers).
            // Yalnızca işaretli tek sayıları ("+90532" ya da "-5" gibi) hesaplama olarak görme.
            if (tokens.size == 2 && (tokens[0] == Token.Plus || tokens[0] == Token.Minus) && tokens[1] is Token.Number) {
                return null
            }
            val parser = Parser(tokens)
            val result = parser.parseAll()
            val magnitudeExp = result.precision() - result.scale()
            if (result.compareTo(BigDecimal.ZERO) != 0 && abs(magnitudeExp) > MAX_RESULT_EXPONENT) {
                return null
            }
            if (result.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else result
        }.getOrNull()
    }

    /**
     * Formats [value] for the user's [locale] (e.g. "1.234,5" in Turkish, "1,234.5" in English).
     * [value] değerini kullanıcının [locale] biçimine göre yazar (örn. Türkçede "1.234,5").
     */
    fun format(value: BigDecimal, locale: Locale = Locale.getDefault()): String {
        val normalized = if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val magnitude = normalized.abs()
        if (magnitude.compareTo(BigDecimal.ZERO) != 0 &&
            (magnitude >= SCIENTIFIC_UPPER || magnitude < SCIENTIFIC_LOWER)
        ) {
            return DecimalFormat("0.######E0", symbols).apply {
                roundingMode = RoundingMode.HALF_UP
            }.format(normalized)
        }
        val rounded = normalized.setScale(MAX_FRACTION_DIGITS, RoundingMode.HALF_UP).stripTrailingZeros()
        val pattern = "#,##0." + "#".repeat(MAX_FRACTION_DIGITS)
        return DecimalFormat(pattern, symbols).apply {
            roundingMode = RoundingMode.HALF_UP
        }.format(rounded)
    }

    private sealed interface Token {
        data class Number(val value: BigDecimal) : Token
        data object Plus : Token
        data object Minus : Token
        data object Multiply : Token
        data object Divide : Token
        data object Power : Token
        data object Percent : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = ArrayList<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch in '0'..'9' || ch == ',' || ch == '.' -> {
                    val start = i
                    while (i < input.length && (input[i] in '0'..'9' || input[i] == ',' || input[i] == '.')) {
                        i++
                    }
                    tokens += Token.Number(parseNumber(input.substring(start, i)))
                }

                ch == '+' -> {
                    tokens += Token.Plus
                    i++
                }

                ch == '-' -> {
                    tokens += Token.Minus
                    i++
                }

                ch == '*' || ch == '×' -> {
                    tokens += Token.Multiply
                    i++
                }

                ch == '/' || ch == '÷' -> {
                    tokens += Token.Divide
                    i++
                }

                ch == '^' -> {
                    tokens += Token.Power
                    i++
                }

                ch == '%' -> {
                    tokens += Token.Percent
                    i++
                }

                ch == '(' -> {
                    tokens += Token.LParen
                    i++
                }

                ch == ')' -> {
                    tokens += Token.RParen
                    i++
                }

                else -> throw IllegalArgumentException("Unexpected char: $ch")
            }
        }
        return tokens
    }

    /**
     * Parses a number accepting both dot and Turkish comma decimals, as well as grouped thousands
     * (e.g. "3,5", "3.5", "1.234,5", "1,234.5", "1.234.567").
     *
     * Nokta ve Türkçe ondalık virgülü ile binlik gruplamayı (örn. "3,5", "1.234,5") ayrıştırır.
     */
    private fun parseNumber(raw: String): BigDecimal {
        if (raw.none { it in '0'..'9' }) throw IllegalArgumentException("No digits: $raw")
        val dots = raw.count { it == '.' }
        val commas = raw.count { it == ',' }

        val canonical = when {
            dots == 0 && commas == 0 -> raw
            dots == 1 && commas == 0 -> raw
            commas == 1 && dots == 0 -> raw.replace(',', '.')
            dots > 1 && commas == 0 -> stripThousands(raw, '.')
            commas > 1 && dots == 0 -> stripThousands(raw, ',')
            else -> {
                val lastDot = raw.lastIndexOf('.')
                val lastComma = raw.lastIndexOf(',')
                val (decSep, grpSep) = if (lastComma > lastDot) ',' to '.' else '.' to ','
                if (raw.count { it == decSep } != 1) throw IllegalArgumentException("Invalid separators: $raw")
                val decIdx = raw.indexOf(decSep)
                val intPart = raw.substring(0, decIdx)
                val fracPart = raw.substring(decIdx + 1)
                if (fracPart.isEmpty() || fracPart.any { it !in '0'..'9' }) {
                    throw IllegalArgumentException("Invalid fraction: $raw")
                }
                "${stripThousands(intPart, grpSep)}.$fracPart"
            }
        }
        return BigDecimal(canonical)
    }

    private fun stripThousands(part: String, sep: Char): String {
        val groups = part.split(sep)
        if (groups.size < 2) throw IllegalArgumentException("Invalid thousands: $part")
        if (groups[0].length !in 1..3 || groups[0].any { it !in '0'..'9' }) {
            throw IllegalArgumentException("Invalid leading group: $part")
        }
        for (idx in 1 until groups.size) {
            if (groups[idx].length != 3 || groups[idx].any { it !in '0'..'9' }) {
                throw IllegalArgumentException("Invalid thousands group: $part")
            }
        }
        return groups.joinToString("")
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0
        private var depth = 0

        fun parseAll(): BigDecimal {
            val result = parseExpression()
            if (pos != tokens.size) throw IllegalArgumentException("Trailing tokens at $pos")
            return result
        }

        private fun parseExpression(): BigDecimal {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    Token.Plus -> {
                        pos++
                        left = left.add(parseTerm(), MATH_CONTEXT)
                    }

                    Token.Minus -> {
                        pos++
                        left = left.subtract(parseTerm(), MATH_CONTEXT)
                    }

                    else -> return left
                }
            }
        }

        private fun parseTerm(): BigDecimal {
            var left = parseUnary()
            while (true) {
                when (peek()) {
                    Token.Multiply -> {
                        pos++
                        left = left.multiply(parseUnary(), MATH_CONTEXT)
                    }

                    Token.Divide -> {
                        pos++
                        val right = parseUnary()
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Division by zero")
                        left = left.divide(right, MATH_CONTEXT)
                    }

                    Token.Percent -> {
                        // Only reaches here when '%' is followed by an explicit operand (binary modulo, e.g. 10 % 3).
                        // Buraya yalnızca '%' sonrası açık bir terim varsa gelinir (ikili mod, örn. 10 % 3).
                        pos++
                        val right = parseUnary()
                        if (right.compareTo(BigDecimal.ZERO) == 0) throw ArithmeticException("Modulo by zero")
                        left = left.remainder(right, MATH_CONTEXT)
                    }

                    Token.LParen -> {
                        // Implicit multiplication before '(', e.g. 2(3+4). / Parantez öncesi örtük çarpma.
                        left = left.multiply(parseUnary(), MATH_CONTEXT)
                    }

                    else -> return left
                }
            }
        }

        private fun parseUnary(): BigDecimal = when (peek()) {
            Token.Plus -> {
                pos++
                parseUnary()
            }

            Token.Minus -> {
                pos++
                parseUnary().negate(MATH_CONTEXT)
            }

            else -> parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            if (peek() == Token.Power) {
                pos++
                val exponent = parseUnary()
                return pow(base, exponent)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            // Treat '%' as postfix /100 whenever it is NOT followed by a number or '('.
            // '%' ardından sayı ya da '(' gelmiyorsa sonek yüzde (/100) olarak işle.
            while (peek() == Token.Percent && !startsBinaryOperand(peek(1))) {
                pos++
                value = value.divide(HUNDRED, MATH_CONTEXT)
            }
            return value
        }

        private fun parsePrimary(): BigDecimal = when (val token = peek()) {
            is Token.Number -> {
                pos++
                token.value
            }

            Token.LParen -> {
                depth++
                if (depth > MAX_DEPTH) throw IllegalArgumentException("Nesting too deep")
                pos++
                val inner = parseExpression()
                if (peek() != Token.RParen) throw IllegalArgumentException("Missing closing paren")
                pos++
                depth--
                inner
            }

            else -> throw IllegalArgumentException("Expected value at $pos")
        }

        private fun pow(base: BigDecimal, exp: BigDecimal): BigDecimal {
            val cleanExp = exp.stripTrailingZeros()
            if (cleanExp.scale() <= 0) {
                val n = cleanExp.intValueExact()
                if (abs(n) > MAX_EXPONENT) throw ArithmeticException("Exponent too large")
                if (base.compareTo(BigDecimal.ZERO) == 0 && n < 0) throw ArithmeticException("Zero to negative power")
                return base.pow(n, MATH_CONTEXT)
            }
            if (base.compareTo(BigDecimal.ZERO) < 0) throw ArithmeticException("Negative base with fractional exponent")
            if (base.compareTo(BigDecimal.ZERO) == 0 && exp.compareTo(BigDecimal.ZERO) <= 0) {
                throw ArithmeticException("Undefined zero power")
            }
            val approx = Math.pow(base.toDouble(), exp.toDouble())
            if (!approx.isFinite()) throw ArithmeticException("Non-finite power result")
            return BigDecimal.valueOf(approx).round(FRACTIONAL_POW_CONTEXT)
        }

        private fun startsBinaryOperand(token: Token?): Boolean =
            token is Token.Number || token == Token.LParen

        private fun peek(offset: Int = 0): Token? = tokens.getOrNull(pos + offset)
    }
}
