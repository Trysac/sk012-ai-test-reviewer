package atr

private const val STUB_LOOKAHEAD = 60
private const val DEFAULT_MAX_MOCK_RATIO = 3
private val THEN_CALL = Regex("""^\s*\.\s*(?:then|will)\w*\s*\(""")

internal data class Options(
    val paths: List<String>,
    val format: String = "md",
    val failOn: String = ERROR,
    val coverage: String? = null,
    val maxMockRatio: Int = DEFAULT_MAX_MOCK_RATIO,
)

/** Analyzes one source file. Never compiles or runs it. */
internal class Analyzer(
    private val src: Source,
    private val opts: Options,
) {
    private val findings = ArrayList<Finding>()
    private val sut = Sut(src)

    fun run(): FileResult {
        val tests = TestFinder(src).find()
        mockRules()
        disabledRules()
        for (t in tests) testRules(t)
        return FileResult(src.path, sut.name, tests, findings)
    }

    private fun add(
        rule: String,
        severity: String,
        offset: Int,
        message: String,
    ) {
        findings.add(Finding(rule, severity, src.lineOf(offset), message))
    }

    /** SK012-R04: the class under test is a mock or a spy. */
    private fun mockRules() {
        val s = sut.name ?: return
        val m = src.masked
        val declared = Regex("""\b(?:${Regex.escape(s)}|${Regex.escape(lowerCamel(s))})\b""")
        val message = "the class under test $s is a mock or spy: the test exercises the mock, not $s"
        for (a in MOCK_ANNOTATION.findAll(m)) {
            if (declared.containsMatchIn(
                    src.declarationAfter(a.range.last + 1),
                )
            ) {
                add("SK012-R04", ERROR, a.range.first, message)
            }
        }
        for (c in mockCalls(Regex.escape(s)).findAll(m)) add("SK012-R04", ERROR, c.range.first, message)
    }

    /** SK012-R07: disabled or skipped tests without a reason. */
    private fun disabledRules() {
        val m = src.masked
        for (d in DISABLED.findAll(m)) {
            val reason = REASON.find(src.code.substring(d.range.last + 1))?.groupValues?.get(1)
            if (reason.isNullOrBlank()) {
                add("SK012-R07", WARN, d.range.first, "${d.value} without a reason: say why and when it comes back")
            }
        }
        if (src.lang == Lang.GO) {
            for (s in GO_SKIP.findAll(m)) {
                add("SK012-R07", WARN, s.range.first, "t.Skip() without a reason: say why and when it comes back")
            }
        }
    }

    private fun testRules(t: TestCase) {
        val notNullLines = countLines(t)
        val at = src.offsetOf(t.line)
        if (t.assertsNothing) {
            add("SK012-R01", ERROR, at, "test ${t.name} has no assertion: it passes whatever the code does")
        }
        if (t.asserts > 0 && notNullLines == t.asserts && t.verifies == 0) {
            add("SK012-R06", WARN, at, "test ${t.name} only checks that a value is not null: assert the value itself")
        }
        val mockOps = t.stubs + t.verifies
        if (mockOps > opts.maxMockRatio * maxOf(t.asserts, 1)) {
            add(
                "SK012-R09",
                WARN,
                at,
                "test ${t.name} has $mockOps mock operations for ${t.asserts} " +
                    "assertions (ratio over ${opts.maxMockRatio}): it mostly tests the mocks",
            )
        }
        if (isNonDescriptive(t.name)) {
            add("SK012-R10", WARN, at, "test name '${t.name}' does not say what behavior it checks")
        }
        for ((offset, message) in CatchRules(src).check(t)) add("SK012-R05", ERROR, offset, message)
        assertionRules(t)
    }

    /** Counts assertions, verifies and stubs of [t]; returns how many assertion lines only check not-null. */
    private fun countLines(t: TestCase): Int {
        var notNullLines = 0
        for (line in src.masked.substring(t.bodyStart, t.bodyEnd).split('\n')) {
            if (isAssertLine(line, src.lang)) {
                t.asserts++
                if (onlyNotNull(line)) notNullLines++
            }
            if (VERIFY_LINE.containsMatchIn(line)) t.verifies++
            if (STUB_LINE.containsMatchIn(line)) t.stubs++
        }
        return notNullLines
    }

    /** SK012-R02, R03 and R08: what each assertion compares. */
    private fun assertionRules(t: TestCase) {
        val locals = localValues(t)
        val stubbed = stubbedValues(t)
        val aliases = locals.filterValues { norm(it) in stubbed }.keys
        val sutLocals = locals.filterValues { sut.mentionsDirectly(it) }.keys
        for (a in AssertionReader(src).read(t)) {
            val at = src.offsetOf(a.line)
            val (expected, actual) = expectedActual(a)
            if ((a.args + a.chainArgs).map { norm(it) }.any { it in stubbed || it in aliases }) {
                add(
                    "SK012-R03",
                    ERROR,
                    at,
                    "assertion checks a value the test just stubbed: the mock is testing the mock",
                )
            }
            val tautology = tautology(a, expected, actual)
            if (tautology != null) {
                add("SK012-R02", ERROR, at, tautology)
            } else if (sut.comparesWithItself(expected, actual, sutLocals)) {
                add(
                    "SK012-R08",
                    ERROR,
                    at,
                    "expected value is computed by calling the code under test: " +
                        "the assertion compares the code with itself",
                )
            }
        }
    }

    /** Local variable name to its initializer text, for the locals declared in [t]. */
    private fun localValues(t: TestCase): Map<String, String> {
        val re =
            when (src.lang) {
                Lang.KOTLIN -> KOTLIN_LOCAL
                Lang.JAVA -> JAVA_LOCAL
                Lang.GO -> GO_LOCAL
            }
        val locals = LinkedHashMap<String, String>()
        for (g in re.findAll(src.masked.substring(0, t.bodyEnd), t.bodyStart)) {
            val r = g.groups[2]!!.range
            locals[g.groupValues[1]] =
                src.code
                    .substring(r.first, r.last + 1)
                    .trim()
                    .removeSuffix(";")
        }
        return locals
    }

    /** Normalized expressions that [t] stubs with `every { }` or `when(...).then...`. */
    private fun stubbedValues(t: TestCase): Set<String> {
        val m = src.masked
        val stubbed = HashSet<String>()
        for (g in EVERY_EXPR.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val r = g.groups[1]!!.range
            stubbed.add(norm(src.code.substring(r.first, r.last + 1)))
        }
        for (w in WHEN_CALL.findAll(m.substring(0, t.bodyEnd), t.bodyStart)) {
            val open = w.range.last
            val close = src.matchClose(open)
            val inBody = close >= 0 && close <= t.bodyEnd
            if (inBody && THEN_CALL.containsMatchIn(m.substring(close + 1, minOf(m.length, close + STUB_LOOKAHEAD)))) {
                src.args(open, close).firstOrNull()?.let { stubbed.add(norm(it)) }
            }
        }
        return stubbed
    }
}

/** Calls that create a mock or spy of the class whose escaped name is [esc]. */
private fun mockCalls(esc: String): Regex =
    Regex(
        """\b(?:mockk|spyk|relaxedMockk|mock|spy)\s*<\s*$esc\s*>""" +
            """|\b(?:mockk|spyk|mock|spy|Mockito\.mock|Mockito\.spy)\s*\(\s*(?:new\s+)?$esc\b""" +
            """|:\s*$esc\s*=\s*(?:mockk|spyk|mock|spy)\s*[(<]""",
    )

private fun isAssertLine(
    line: String,
    lang: Lang,
): Boolean = ASSERT_LINE.containsMatchIn(line) || (lang == Lang.GO && GO_HELPER.containsMatchIn(line))

/** True when the assertion on [line] checks only that something is not null. */
private fun onlyNotNull(line: String): Boolean =
    NOT_NULL.containsMatchIn(line) &&
        !ASSERT_LINE.containsMatchIn(ASSERT_THAT.replace(NOT_NULL.replace(line, " "), " "))

/** True when a test name says nothing about the behavior it checks (`test1`, `works`). */
internal fun isNonDescriptive(name: String): Boolean {
    val n = name.lowercase().filter { it.isLetterOrDigit() }
    return n.length <= 2 || NON_DESCRIPTIVE.matches(n)
}
