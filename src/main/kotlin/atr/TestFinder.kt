package atr

private val EXPECTED_ATTR = Regex("""\bexpected\s*=""")

/** Finds the test functions of one source file. */
internal class TestFinder(
    private val src: Source,
) {
    private val m = src.masked

    fun find(): List<TestCase> {
        val out = if (src.lang == Lang.GO) goTests() else annotatedTests()
        return out.sortedBy { it.bodyStart }
    }

    private fun goTests(): List<TestCase> =
        GO_TEST
            .findAll(m)
            .mapNotNull { g ->
                val open = g.range.last
                val close = src.matchClose(open)
                if (close >
                    open
                ) {
                    TestCase(g.groupValues[1], src.lineOf(g.range.first), open + 1, close, false)
                } else {
                    null
                }
            }.toList()

    private fun annotatedTests(): List<TestCase> {
        val out = TEST_ANNOTATION.findAll(m).mapNotNull { testAfterAnnotation(it) }.toList()
        return if (src.lang == Lang.KOTLIN && KOTEST_SPEC.containsMatchIn(m)) out + kotestTests() else out
    }

    private fun testAfterAnnotation(a: MatchResult): TestCase? =
        annotationEnd(a)?.let { (from, expects) ->
            declaration(from)?.let { (f, parenClose) ->
                bodyRange(parenClose + 1)?.let { (start, end) ->
                    TestCase(f.groupValues[1].trim('`'), src.lineOf(f.range.first), start, end, expects)
                }
            }
        }

    /** Where the declaration search starts after annotation [a], and whether it sets `expected =`. */
    private fun annotationEnd(a: MatchResult): Pair<Int, Boolean>? {
        val from = a.range.last + 1
        val afterAnno = m.indexOfFirst(from) { !it.isWhitespace() }
        if (afterAnno < 0 || m[afterAnno] != '(') return from to false
        val close = src.matchClose(afterAnno)
        return if (close < 0) null else close + 1 to EXPECTED_ATTR.containsMatchIn(m.substring(afterAnno, close))
    }

    /** The test function declared after [from], with the offset of its closing parenthesis. */
    private fun declaration(from: Int): Pair<MatchResult, Int>? {
        val re = if (src.lang == Lang.KOTLIN) KOTLIN_FUN else JAVA_METHOD
        val f = re.find(m, from)?.takeIf { f -> m.substring(from, f.range.first).none { it in "{};" } }
        val close = f?.let { src.matchClose(it.range.last) } ?: -1
        return if (f == null || close < 0) null else f to close
    }

    /** Body offsets (start, end) of a function whose parameter list ends before [k]. */
    private fun bodyRange(k: Int): Pair<Int, Int>? {
        val brace = m.indexOf('{', k)
        val eq = m.indexOf('=', k)
        val eqFirst = brace < 0 || eq < brace
        val expressionBody = eq >= 0 && eqFirst && '\n' !in m.substring(k, eq)
        if (!expressionBody) return blockAt(brace)
        // Kotlin expression body: `= runTest { ... }` or a single expression on the line
        val lineEnd = m.indexOf('\n', eq).let { if (it < 0) m.length else it }
        return if (brace in eq until lineEnd) blockAt(brace) else eq + 1 to lineEnd
    }

    private fun blockAt(brace: Int): Pair<Int, Int>? {
        val close = if (brace < 0) -1 else src.matchClose(brace)
        return if (close < 0) null else brace + 1 to close
    }

    private fun kotestTests(): List<TestCase> {
        val out = ArrayList<TestCase>()
        for (re in listOf(KOTEST_CALL, KOTEST_STRING)) {
            for (g in re.findAll(m)) {
                val open = g.range.last
                val close = src.matchClose(open)
                if (close < 0) continue
                val nameRange = g.groups[1]!!.range
                val name = src.code.substring(nameRange.first, nameRange.last + 1)
                out.add(TestCase(name, src.lineOf(g.range.first), open + 1, close, false))
            }
        }
        // a container such as `"cart" { "adds" { ... } }` holds tests: keep only the innermost
        return out.filter { o -> out.none { i -> i !== o && i.bodyStart > o.bodyStart && i.bodyEnd < o.bodyEnd } }
    }
}

private inline fun String.indexOfFirst(
    from: Int,
    pred: (Char) -> Boolean,
): Int {
    for (k in from until length) if (pred(this[k])) return k
    return -1
}
