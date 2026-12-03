package atr

private val TEST_ANNOTATION =
    Regex("""@(?:org\.junit(?:\.jupiter\.api|\.jupiter\.params)?\.)?(?:Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b""")
private val KOTLIN_FUN = Regex("""\bfun\s+(?:<[^>\n]*>\s*)?(`[^`\n]+`|[A-Za-z_]\w*)\s*\(""")
private val JAVA_METHOD = Regex("""\bvoid\s+([A-Za-z_]\w*)\s*\(""")
private val GO_TEST = Regex("""\bfunc\s+(Test\w*)\s*\(\s*\w+\s+\*testing\.T\s*\)\s*\{""")
private val KOTEST_SPEC = Regex(""":\s*(?:String|Fun|Should|Describe|Behavior|Word|Free|Expect|Feature|Annotation)Spec\b""")
private val KOTEST_CALL = Regex("""\b(?:test|it|should|scenario|then)\s*\(\s*"((?:[^"\\\n]|\\.)*)"\s*\)\s*\{""")
private val KOTEST_STRING = Regex("""(?m)^[ \t]*"((?:[^"\\\n]|\\.)*)"\s*\{""")

private val ASSERT_LINE = Regex(
    """\b(?:assert\w*|fail)\s*(?:<[^>\n]*>\s*)?[({]""" +
        """|\b(?:assert|require)\.\w+\s*\(""" +
        """|\bshould[A-Z]\w*\b""" +
        """|\b(?:expect|check)[A-Z]\w*\s*\(""" +
        """|\bt\.(?:Error|Errorf|Fatal|Fatalf|Fail|FailNow|Run)\s*\(""",
)
private val GO_HELPER = Regex("""\b[a-z]\w*\s*\(\s*t\s*[,)]""")
private val NOT_NULL = Regex("""\bassertNotNull\s*\(|\bshouldNotBeNull\b|\.isNotNull\s*\(|\b(?:assert|require)\.NotNil\s*\(""")
private val ASSERT_THAT = Regex("""\bassertThat\s*\(""")
private val VERIFY_LINE = Regex(
    """\b(?:co)?verify(?:All|Order|Sequence)?\s*(?:\([^)\n]*\)\s*)?\{""" +
        """|\bverify\s*\(""" +
        """|\b(?:confirmVerified|verifyNoInteractions|verifyNoMoreInteractions|verifyZeroInteractions)\s*\(""",
)
private val STUB_LINE = Regex(
    """\b(?:co)?every\s*\{""" +
        """|\b(?:when|whenever)`?\s*\([^\n]*\)\s*\.then\w*\s*\(""" +
        """|\bgiven\s*\([^\n]*\)\s*\.will\w*\s*\(""" +
        """|\bdo(?:Return|Throw|Answer|Nothing)\s*\(""",
)
private val EVERY_EXPR = Regex("""\b(?:co)?every\s*\{(.+?)\}\s*(?:returns|answers|throws)\b""")
private val WHEN_CALL = Regex("""\b(?:when|whenever|given)`?\s*\(""")
private val ASSERT_CALL = Regex("""\b((?:assert|require)\.\w+|assert\w*)\s*(?:<[^>\n]*>\s*)?\(""")
private val INFIX = Regex("""\s(should[A-Z]\w*)\s+""")
private val CHAIN = Regex("""^\s*\.\s*(\w+)\s*\(""")
private val KOTLIN_LOCAL = Regex("""\b(?:val|var)\s+(\w+)\s*(?::[^=\n]+)?=\s*([^\n]+)""")
private val JAVA_LOCAL =
    Regex("""\b(?:var|[A-Z][\w.]*(?:<[^>\n]*>)?(?:\[\])?|int|long|double|float|boolean|char|byte|short)\s+(\w+)\s*=\s*([^;\n]+)""")
private val GO_LOCAL = Regex("""\b(\w+)(?:\s*,\s*\w+)*\s*:=\s*([^\n]+)""")
private val TRY = Regex("""\btry\s*\{""")
private val CATCH = Regex("""^\s*catch\s*\(""")
private val THROW = Regex("""\bthrow\b""")
private val FAIL_CALL = Regex("""\bfail\s*\(""")
private val DISABLED = Regex("""@(?:Disabled|Ignore)\b""")
private val REASON = Regex("""^\s*\(\s*(?:value\s*=\s*)?"([^"]*)"""")
private val GO_SKIP = Regex("""\bt\.Skip(?:Now)?\s*\(\s*\)""")
private val MOCK_ANNOTATION = Regex("""@(?:MockK|RelaxedMockK|SpyK|Mock|Spy|MockBean|SpyBean)\b""")
private val INJECT_ANNOTATION = Regex("""@(?:InjectMocks|InjectMockKs)\b""")
private val DECL_NAME = Regex("""\b(?:val|var)\s+(\w+)|\b[A-Z]\w*(?:<[^>\n]*>)?\s+(\w+)\s*[;=]""")
private val NON_DESCRIPTIVE = Regex(
    "(?:test|t|it|should|works|itworks|check|foo|bar|baz|tmp|temp|example|sample|todo|newtest|mytest|" +
        "testcase|case|scenario|testit|testthis|testmethod|testfunction)\\d*",
)

private val EQUALS_FAMILY = setOf(
    "assertEquals", "assertSame", "assertArrayEquals", "assertContentEquals", "assertIterableEquals",
    "assert.Equal", "require.Equal", "assert.EqualValues", "require.EqualValues", "assert.Exactly",
    "require.Exactly", "assert.Same", "require.Same",
)
private val TRUE_FAMILY = setOf("assertTrue", "assert", "assert.True", "require.True")
private val FALSE_FAMILY = setOf("assertFalse", "assert.False", "require.False")
private val CHAIN_EQUALS = setOf("isEqualTo", "isSameAs")
private val INFIX_EQUALS = setOf("shouldBe", "shouldEqual", "shouldBeEqualTo", "shouldBeSameInstanceAs")
private val SWALLOWING = setOf("AssertionError", "AssertionFailedError", "Throwable", "Error", "ComparisonFailure")

private class Assertion(
    val line: Int,
    val name: String,
    val args: List<String>,
    val chain: String?,
    val chainArgs: List<String>,
)

data class Options(
    val paths: List<String>,
    val format: String = "md",
    val failOn: String = ERROR,
    val coverage: String? = null,
    val maxMockRatio: Int = 3,
)

/** Analyzes one source file. Never compiles or runs it. */
class Analyzer(private val src: Source, private val opts: Options) {
    private val findings = ArrayList<Finding>()
    private val sut: String? = sutName(src.path, src.lang)
    private val sutVars: Set<String> = collectSutVars()
    private val sutCall: Regex? = buildSutCall()

    fun run(): FileResult {
        val tests = findTests()
        fileRules()
        for (t in tests) testRules(t)
        return FileResult(src.path, sut, tests, findings)
    }

    private fun add(rule: String, severity: String, offset: Int, message: String) {
        findings.add(Finding(rule, severity, src.lineOf(offset), message))
    }

    // ---- discovery -------------------------------------------------------------------------

    private fun findTests(): List<TestCase> {
        val out = ArrayList<TestCase>()
        val m = src.masked
        when (src.lang) {
            Lang.GO -> for (g in GO_TEST.findAll(m)) {
                val open = g.range.last
                val close = src.matchClose(open)
                if (close > open) out.add(TestCase(g.groupValues[1], src.lineOf(g.range.first), open + 1, close, false))
            }
            else -> {
                for (a in TEST_ANNOTATION.findAll(m)) testAfterAnnotation(a)?.let { out.add(it) }
                if (src.lang == Lang.KOTLIN && KOTEST_SPEC.containsMatchIn(m)) out.addAll(kotestTests())
            }
        }
        return out.sortedBy { it.bodyStart }
    }

    private fun testAfterAnnotation(a: MatchResult): TestCase? {
        val m = src.masked
        var from = a.range.last + 1
        var expects = false
        val afterAnno = m.indexOfFirst(from) { !it.isWhitespace() }
        if (afterAnno >= 0 && m[afterAnno] == '(') {
            val close = src.matchClose(afterAnno)
            if (close < 0) return null
            expects = Regex("""\bexpected\s*=""").containsMatchIn(m.substring(afterAnno, close))
            from = close + 1
        }
        val re = if (src.lang == Lang.KOTLIN) KOTLIN_FUN else JAVA_METHOD
        val f = re.find(m, from) ?: return null
        if (m.substring(from, f.range.first).any { it == '{' || it == '}' || it == ';' }) return null
        val parenOpen = f.range.last
        val parenClose = src.matchClose(parenOpen)
        if (parenClose < 0) return null
        val name = f.groupValues[1].trim('`')
        var k = parenClose + 1
        val brace = m.indexOf('{', k)
        val eq = m.indexOf('=', k)
        if (eq >= 0 && (brace < 0 || eq < brace) && !m.substring(k, eq).contains('\n')) {
            // Kotlin expression body: `= runTest { ... }` or a single expression on the line
            val lineEnd = m.indexOf('\n', eq).let { if (it < 0) m.length else it }
            if (brace in eq until lineEnd) {
                val close = src.matchClose(brace)
                if (close < 0) return null
                return TestCase(name, src.lineOf(f.range.first), brace + 1, close, expects)
            }
            return TestCase(name, src.lineOf(f.range.first), eq + 1, lineEnd, expects)
        }
        if (brace < 0) return null
        k = brace
        val close = src.matchClose(k)
        if (close < 0) return null
        return TestCase(name, src.lineOf(f.range.first), k + 1, close, expects)
    }

    private fun kotestTests(): List<TestCase> {
        val out = ArrayList<TestCase>()
        for (re in listOf(KOTEST_CALL, KOTEST_STRING)) {
            for (g in re.findAll(src.masked)) {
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

    // ---- file level rules: R04, R07 --------------------------------------------------------

    private fun fileRules() {
        val m = src.masked
        if (sut != null) {
            val esc = Regex.escape(sut)
            val lower = Regex.escape(lowerCamel(sut))
            val declared = Regex("""\b(?:$esc|$lower)\b""")
            for (a in MOCK_ANNOTATION.findAll(m)) {
                if (declared.containsMatchIn(declarationAfter(a.range.last + 1))) {
                    add("SK012-R04", ERROR, a.range.first, "the class under test $sut is a mock or spy: the test exercises the mock, not $sut")
                }
            }
            val calls = Regex(
                """\b(?:mockk|spyk|relaxedMockk|mock|spy)\s*<\s*$esc\s*>""" +
                    """|\b(?:mockk|spyk|mock|spy|Mockito\.mock|Mockito\.spy)\s*\(\s*(?:new\s+)?$esc\b""" +
                    """|:\s*$esc\s*=\s*(?:mockk|spyk|mock|spy)\s*[(<]""",
            )
            for (c in calls.findAll(m)) {
                add("SK012-R04", ERROR, c.range.first, "the class under test $sut is a mock or spy: the test exercises the mock, not $sut")
            }
        }
        for (d in DISABLED.findAll(m)) {
            val reason = REASON.find(src.code.substring(d.range.last + 1))?.groupValues?.get(1)
            if (reason.isNullOrBlank()) {
                add("SK012-R07", WARN, d.range.first, "${d.value} without a reason: say why and when it comes back")
            }
        }
        if (src.lang == Lang.GO) {
            for (s in GO_SKIP.findAll(m)) add("SK012-R07", WARN, s.range.first, "t.Skip() without a reason: say why and when it comes back")
        }
    }

    /** The declaration that follows an annotation: the rest of its line, or the next line if that rest is empty. */
    private fun declarationAfter(from: Int): String {
        val m = src.masked
        var start = from
        if (start < m.length && m[start] == '(') start = src.matchClose(start).let { if (it < 0) start else it + 1 }
        var end = m.indexOf('\n', start).let { if (it < 0) m.length else it }
        if (m.substring(start, end).isBlank() && end < m.length) {
            start = end + 1
            end = m.indexOf('\n', start).let { if (it < 0) m.length else it }
        }
        return src.code.substring(start, end)
    }

    // ---- test level rules: R01–R03, R05, R06, R08–R10 -------------------------------------

    private fun testRules(t: TestCase) {
        val m = src.masked
        val body = m.substring(t.bodyStart, t.bodyEnd)
        var notNullLines = 0
        var pos = t.bodyStart
        for (line in body.split('\n')) {
            val isAssert = ASSERT_LINE.containsMatchIn(line) || (src.lang == Lang.GO && GO_HELPER.containsMatchIn(line))
            if (isAssert) {
                t.asserts++
                if (NOT_NULL.containsMatchIn(line)) {
                    val rest = ASSERT_THAT.replace(NOT_NULL.replace(line, " "), " ")
                    if (!ASSERT_LINE.containsMatchIn(rest)) notNullLines++
                }
            }
            if (VERIFY_LINE.containsMatchIn(line)) t.verifies++
            if (STUB_LINE.containsMatchIn(line)) t.stubs++
            pos += line.length + 1
        }

        if (t.assertsNothing) {
            add("SK012-R01", ERROR, offsetOfLine(t.line), "test ${t.name} has no assertion: it passes whatever the code does")
        }
        if (t.asserts > 0 && notNullLines == t.asserts && t.verifies == 0) {
            add("SK012-R06", WARN, offsetOfLine(t.line), "test ${t.name} only checks that a value is not null: assert the value itself")
        }
        val mockOps = t.stubs + t.verifies
        if (mockOps > opts.maxMockRatio * maxOf(t.asserts, 1)) {
            add(
                "SK012-R09", WARN, offsetOfLine(t.line),
                "test ${t.name} has $mockOps mock operations for ${t.asserts} assertions (ratio over ${opts.maxMockRatio}): it mostly tests the mocks",
            )
        }
        if (isNonDescriptive(t.name)) {
            add("SK012-R10", WARN, offsetOfLine(t.line), "test name '${t.name}' does not say what behavior it checks")
        }
        catchRules(t)
        assertionRules(t)
    }

    private fun offsetOfLine(line: Int): Int = src.offsetOf(line)

    private fun catchRules(t: TestCase) {
        val m = src.masked
        for (tr in TRY.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val open = tr.range.last
            val close = src.matchClose(open)
            if (close < 0 || close > t.bodyEnd) continue
            val tryBlock = m.substring(open, close)
            var k = close + 1
            while (true) {
                val c = CATCH.find(m.substring(k, minOf(m.length, k + 200))) ?: break
                val pOpen = k + c.range.last
                val pClose = src.matchClose(pOpen)
                if (pClose < 0) break
                val param = src.code.substring(pOpen + 1, pClose)
                val types = catchTypes(param)
                val bOpen = m.indexOf('{', pClose)
                if (bOpen < 0) break
                val bClose = src.matchClose(bOpen)
                if (bClose < 0) break
                val catchBlock = m.substring(bOpen, bClose)
                if (!THROW.containsMatchIn(catchBlock)) {
                    val swallowed = types.firstOrNull { it in SWALLOWING }
                    if (swallowed != null) {
                        add("SK012-R05", ERROR, k + c.range.first, "catch of $swallowed swallows assertion failures: test ${t.name} can never fail")
                        break
                    }
                    if (!FAIL_CALL.containsMatchIn(tryBlock)) {
                        add(
                            "SK012-R05", ERROR, k + c.range.first,
                            "${types.joinToString("|")} caught without fail() in the try block: test ${t.name} passes when nothing is thrown; use assertThrows",
                        )
                        break
                    }
                }
                k = bClose + 1
            }
        }
    }

    private fun catchTypes(param: String): List<String> {
        val p = param.trim()
        val typeText = if (src.lang == Lang.KOTLIN) p.substringAfter(':', "") else p.substringBeforeLast(' ', p)
        return typeText.removePrefix("final ").split('|').map { it.trim().substringAfterLast('.') }.filter { it.isNotEmpty() }
    }

    private fun assertionRules(t: TestCase) {
        val m = src.masked
        val stubbed = HashSet<String>()
        val locals = LinkedHashMap<String, String>()
        for (g in localRegex().findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val r = g.groups[2]!!.range
            locals[g.groupValues[1]] = src.code.substring(r.first, r.last + 1).trim().removeSuffix(";")
        }
        for (g in EVERY_EXPR.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val r = g.groups[1]!!.range
            stubbed.add(norm(src.code.substring(r.first, r.last + 1)))
        }
        for (w in WHEN_CALL.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val open = w.range.last
            val close = src.matchClose(open)
            if (close < 0 || close > t.bodyEnd) continue
            if (Regex("""^\s*\.\s*(?:then|will)\w*\s*\(""").containsMatchIn(m.substring(close + 1, minOf(m.length, close + 60)))) {
                src.args(open, close).firstOrNull()?.let { stubbed.add(norm(it)) }
            }
        }
        val aliases = locals.filterValues { norm(it) in stubbed }.keys
        val sutLocals = locals.filterValues { mentionsSutDirectly(it) }.keys

        for (a in assertions(t)) {
            val (expected, actual) = expectedActual(a)
            val operands = (a.args + a.chainArgs).map { norm(it) }
            if (operands.any { it in stubbed || it in aliases }) {
                add("SK012-R03", ERROR, offsetOfLine(a.line), "assertion checks a value the test just stubbed: the mock is testing the mock")
            }
            val tautology = tautology(a, expected, actual)
            if (tautology != null) {
                add("SK012-R02", ERROR, offsetOfLine(a.line), tautology)
            } else if (expected != null && actual != null && mentionsSut(expected, sutLocals) && mentionsSut(actual, sutLocals)) {
                add("SK012-R08", ERROR, offsetOfLine(a.line), "expected value is computed by calling the code under test: the assertion compares the code with itself")
            }
        }
    }

    private fun localRegex(): Regex = when (src.lang) {
        Lang.KOTLIN -> KOTLIN_LOCAL
        Lang.JAVA -> JAVA_LOCAL
        Lang.GO -> GO_LOCAL
    }

    private fun assertions(t: TestCase): List<Assertion> {
        val m = src.masked
        val out = ArrayList<Assertion>()
        for (c in ASSERT_CALL.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val open = c.range.last
            val close = src.matchClose(open)
            if (close < 0 || close > t.bodyEnd) continue
            var args = src.args(open, close)
            val name = c.groupValues[1]
            if (src.lang == Lang.GO && args.firstOrNull() == "t") args = args.drop(1)
            if (args.size >= 2 && args[0].startsWith("\"") && (name in EQUALS_FAMILY && args.size >= 3 || name in TRUE_FAMILY + FALSE_FAMILY && args.size == 2)) {
                args = args.drop(1) // JUnit 4 style leading message
            }
            var chain: String? = null
            var chainArgs = emptyList<String>()
            val ch = CHAIN.find(m.substring(close + 1, minOf(m.length, close + 200)))
            if (ch != null) {
                chain = ch.groupValues[1]
                val cOpen = close + 1 + ch.range.last
                val cClose = src.matchClose(cOpen)
                if (cClose > 0) chainArgs = src.args(cOpen, cClose)
            }
            out.add(Assertion(src.lineOf(c.range.first), name, args, chain, chainArgs))
        }
        if (src.lang == Lang.KOTLIN) {
            var lineStart = t.bodyStart
            for (line in m.substring(t.bodyStart, t.bodyEnd).split('\n')) {
                val i = INFIX.find(line)
                if (i != null && line.substring(0, i.range.first).isNotBlank()) {
                    val left = src.code.substring(lineStart, lineStart + i.range.first).trim()
                    val right = src.code.substring(lineStart + i.range.last + 1, lineStart + line.length).trim()
                    out.add(Assertion(src.lineOf(lineStart), i.groupValues[1], listOf(left), "infix", listOf(right)))
                }
                lineStart += line.length + 1
            }
        }
        return out
    }

    /** (expected, actual) for equality style assertions, else (null, null). */
    private fun expectedActual(a: Assertion): Pair<String?, String?> = when {
        a.chain == "infix" && a.name in INFIX_EQUALS -> a.chainArgs.firstOrNull() to a.args.firstOrNull()
        a.name in EQUALS_FAMILY && a.args.size >= 2 -> a.args[0] to a.args[1]
        a.name == "assertThat" && a.chain in CHAIN_EQUALS -> a.chainArgs.firstOrNull() to a.args.firstOrNull()
        else -> null to null
    }

    private fun tautology(a: Assertion, expected: String?, actual: String?): String? {
        if (expected != null && actual != null && norm(expected).isNotEmpty() && norm(expected) == norm(actual)) {
            return "assertion compares ${actual.trim()} with itself: it can never fail"
        }
        val cond = a.args.firstOrNull()?.let { norm(it) }
        if (a.name in TRUE_FAMILY && cond == "true" || a.name in FALSE_FAMILY && cond == "false") {
            return "${a.name}($cond) can never fail"
        }
        if (a.name == "assertThat" && (a.chain == "isTrue" && cond == "true" || a.chain == "isFalse" && cond == "false")) {
            return "assertThat($cond).${a.chain}() can never fail"
        }
        return null
    }

    private fun mentionsSutDirectly(s: String): Boolean = sutCall?.containsMatchIn(s) == true

    private fun mentionsSut(s: String, sutLocals: Set<String>): Boolean =
        mentionsSutDirectly(s) || Regex("""\b\w+\b""").findAll(s).any { it.value in sutLocals }

    // ---- helpers ---------------------------------------------------------------------------

    private fun collectSutVars(): Set<String> {
        val vars = linkedSetOf("sut", "subject", "underTest", "cut", "classUnderTest")
        val c = src.masked
        for (a in INJECT_ANNOTATION.findAll(c)) {
            DECL_NAME.find(declarationAfter(a.range.last + 1))?.let { d -> vars.add(d.groupValues[1].ifEmpty { d.groupValues[2] }) }
        }
        val s = sut ?: return vars
        vars.add(lowerCamel(s))
        val esc = Regex.escape(s)
        val patterns = listOf(
            Regex("""\b(\w+)\s*:\s*$esc\b(?![\w.])"""),
            Regex("""\b(?:val|var)\s+(\w+)\s*=\s*$esc\s*\("""),
            Regex("""\b$esc\s+(\w+)\s*[=;]"""),
            Regex("""\bvar\s+(\w+)\s*=\s*new\s+$esc\s*\("""),
        )
        for (p in patterns) for (g in p.findAll(c)) vars.add(g.groupValues[1])
        return vars
    }

    private fun buildSutCall(): Regex {
        val names = sutVars.joinToString("|") { Regex.escape(it) }
        val ctor = sut?.let { """|\b(?:new\s+)?${Regex.escape(it)}\s*\([^()\n]*\)\s*\.\s*\w+\s*\(""" } ?: ""
        return Regex("""\b(?:$names)\s*\.\s*\w+\s*\($ctor""")
    }

    companion object {
        fun sutName(path: String, lang: Lang): String? {
            if (lang == Lang.GO) return null
            val base = path.substringAfterLast('/').substringBeforeLast('.')
            for (suffix in listOf("TestCase", "Tests", "Test", "Spec", "IT")) {
                if (base.endsWith(suffix) && base.length > suffix.length) return base.removeSuffix(suffix)
            }
            return null
        }

        fun lowerCamel(s: String): String = s.replaceFirstChar { it.lowercaseChar() }

        fun isNonDescriptive(name: String): Boolean {
            val n = name.lowercase().filter { it.isLetterOrDigit() }
            return n.length <= 2 || NON_DESCRIPTIVE.matches(n)
        }
    }
}

private inline fun String.indexOfFirst(from: Int, pred: (Char) -> Boolean): Int {
    for (k in from until length) if (pred(this[k])) return k
    return -1
}
