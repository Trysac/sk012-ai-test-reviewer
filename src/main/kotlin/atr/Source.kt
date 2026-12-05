package atr

private const val TRIPLE_LEN = 3

internal enum class Lang { KOTLIN, JAVA, GO }

internal fun langOf(name: String): Lang? =
    when {
        name.endsWith(".kt") || name.endsWith(".kts") -> Lang.KOTLIN
        name.endsWith(".java") -> Lang.JAVA
        name.endsWith(".go") -> Lang.GO
        else -> null
    }

/**
 * A source file with two views of the same length as the text:
 * [code] has comments blanked, [masked] also blanks the contents of string and char literals.
 * Structure (braces, calls) is found on [masked]; argument text is sliced from [code].
 */
internal class Source(
    val path: String,
    raw: String,
    val lang: Lang,
) {
    val text: String = raw.replace("\r\n", "\n")
    val code: String
    val masked: String
    private val lineStarts: IntArray

    init {
        val c = StringBuilder(text)
        val m = StringBuilder(text)
        val n = text.length

        fun blank(
            sb: StringBuilder,
            from: Int,
            to: Int,
        ) {
            for (k in from until minOf(to, n)) if (sb[k] != '\n') sb.setCharAt(k, ' ')
        }
        var i = 0
        while (i < n) {
            val ch = text[i]
            if (ch == '/' && i + 1 < n && text[i + 1] == '/') {
                val e = text.indexOf('\n', i)
                val end = if (e < 0) n else e
                blank(c, i, end)
                blank(m, i, end)
                i = end
            } else if (ch == '/' && i + 1 < n && text[i + 1] == '*') {
                val e = text.indexOf("*/", i + 2)
                val end = if (e < 0) n else e + 2
                blank(c, i, end)
                blank(m, i, end)
                i = end
            } else if (ch == '"' && lang != Lang.GO && text.startsWith("\"\"\"", i)) {
                val e = text.indexOf("\"\"\"", i + TRIPLE_LEN)
                val inner = if (e < 0) n else e
                var end = if (e < 0) n else e + TRIPLE_LEN
                while (end < n && text[end] == '"') end++
                blank(m, i + TRIPLE_LEN, inner)
                i = end
            } else if (ch == '"' || ch == '\'') {
                var j = i + 1
                while (j < n && text[j] != ch && text[j] != '\n') {
                    if (text[j] == '\\') j++
                    j++
                }
                blank(m, i + 1, j)
                i = minOf(n, j + 1)
            } else if (ch == '`' && lang == Lang.GO) {
                val e = text.indexOf('`', i + 1)
                val inner = if (e < 0) n else e
                blank(m, i + 1, inner)
                i = if (e < 0) n else e + 1
            } else {
                i++
            }
        }
        code = c.toString()
        masked = m.toString()
        val starts = ArrayList<Int>()
        starts.add(0)
        for (k in text.indices) if (text[k] == '\n') starts.add(k + 1)
        lineStarts = starts.toIntArray()
    }

    /** 1-based line number of a character offset. */
    fun lineOf(offset: Int): Int {
        var idx = lineStarts.binarySearch(offset)
        if (idx < 0) idx = -idx - 2
        return idx + 1
    }

    /** Offset of the first character of a 1-based line. */
    fun offsetOf(line: Int): Int = lineStarts[(line - 1).coerceIn(0, lineStarts.size - 1)]

    /** Index of the bracket that closes the one at [open], or -1. */
    fun matchClose(open: Int): Int {
        var depth = 0
        for (k in open until masked.length) {
            when (masked[k]) {
                '(', '{', '[' -> {
                    depth++
                }

                ')', '}', ']' -> {
                    depth--
                    if (depth == 0) return k
                }
            }
        }
        return -1
    }

    /** Top-level comma separated arguments between [open] and [close], sliced from [code]. */
    fun args(
        open: Int,
        close: Int,
    ): List<String> {
        val out = ArrayList<String>()
        var depth = 0
        var start = open + 1
        for (k in open + 1 until close) {
            when (masked[k]) {
                '(', '{', '[' -> {
                    depth++
                }

                ')', '}', ']' -> {
                    depth--
                }

                ',' -> {
                    if (depth == 0) {
                        out.add(code.substring(start, k).trim())
                        start = k + 1
                    }
                }
            }
        }
        val last = code.substring(start, close).trim()
        if (last.isNotEmpty() || out.isNotEmpty()) out.add(last)
        return out
    }
}

/** Removes all whitespace so that `a ( b )` and `a(b)` compare equal. */
internal fun norm(s: String): String = s.filterNot { it.isWhitespace() }

/** The declaration that follows an annotation: the rest of its line, or the next line if that rest is empty. */
internal fun Source.declarationAfter(from: Int): String {
    val m = masked
    var start = from
    if (start < m.length && m[start] == '(') start = matchClose(start).let { if (it < 0) start else it + 1 }
    var end = m.indexOf('\n', start).let { if (it < 0) m.length else it }
    if (m.substring(start, end).isBlank() && end < m.length) {
        start = end + 1
        end = m.indexOf('\n', start).let { if (it < 0) m.length else it }
    }
    return code.substring(start, end)
}
