package jp.rankoi.tesma.data.seed

/**
 * 最小 JSON パーサ（依存ゼロ）。
 * object / array / string / number / boolean / null をサポートする。
 * tesma_seed.json の解析専用に使う。
 */
object SeedJson {

    fun parse(text: String): Any? {
        val parser = Parser(text)
        val value = parser.parseValue()
        parser.skipWhitespace()
        if (!parser.eof()) error("TERILING CONTENT AT ${parser.pos}")
        return value
    }

    @Suppress("UNCHECKED_CAST")
    fun asMap(value: Any?): Map<String, Any?> = value as? Map<String, Any?> ?: emptyMap()

    @Suppress("UNCHECKED_CAST")
    fun asList(value: Any?): List<Any?> = value as? List<Any?> ?: emptyList()

    fun asString(value: Any?): String = when (value) {
        is String -> value
        is Long -> value.toString()
        is Double ->
            if (value == Math.floor(value) && !value.isInfinite()) value.toLong().toString()
            else value.toString()
        is Boolean -> value.toString()
        else -> ""
    }

    fun asLong(value: Any?): Long? = when (value) {
        is Long -> value
        is Double -> value.toLong()
        is String -> value.trim().toLongOrNull()
        else -> null
    }

    private class Parser(private val src: String) {
        var pos = 0
            private set

        fun eof(): Boolean = pos >= src.length

        fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            if (eof()) error("UNEXPECTED END OF INPUT")
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseKeyword("true", true)
                'f' -> parseKeyword("false", false)
                'n' -> parseKeyword("null", null)
                else -> parseNumber()
            }
        }

        private fun parseKeyword(keyword: String, value: Any?): Any? {
            if (!src.startsWith(keyword, pos)) error("INVALID KEYWORD AT $pos")
            pos += keyword.length
            return value
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            val result = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                result[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> error("INVALID OBJECT AT $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val result = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> error("INVALID ARRAY AT $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (eof()) error("UNTERMINATED STRING")
                when (src[pos]) {
                    '"' -> {
                        pos++
                        return sb.toString()
                    }
                    '\\' -> {
                        pos++
                        if (eof()) error("UNTERMINATED ESCAPE")
                        when (src[pos]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos + 1, pos + 5)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> error("INVALID ESCAPE \\${src[pos]}")
                        }
                        pos++
                    }
                    else -> sb.append(src[pos++])
                }
            }
        }

        private fun parseNumber(): Any {
            val start = pos
            if (peek() == '-') pos++
            while (!eof() && src[pos].isDigit()) pos++
            var isFloat = false
            if (!eof() && src[pos] == '.') {
                isFloat = true
                pos++
                while (!eof() && src[pos].isDigit()) pos++
            }
            if (!eof() && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (!eof() && (src[pos] == '+' || src[pos] == '-')) pos++
                while (!eof() && src[pos].isDigit()) pos++
            }
            val text = src.substring(start, pos)
            return if (isFloat) text.toDouble() else text.toLong()
        }

        private fun peek(): Char = if (eof()) '\u0000' else src[pos]

        private fun expect(c: Char) {
            if (eof() || src[pos] != c) error("EXPECTED '$c' AT $pos")
            pos++
        }
    }
}