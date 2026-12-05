package atr

/** Equality assertions with this many arguments or more may start with a message (JUnit 4). */
private const val MESSAGE_FIRST_ARGS = 3
private const val CHAIN_LOOKAHEAD = 200

/** One assertion call: its name, arguments and an optional fluent chain such as `.isEqualTo(x)`. */
internal class Assertion(
    val line: Int,
    val name: String,
    val args: List<String>,
    val chain: String?,
    val chainArgs: List<String>,
)

/** Reads the assertions of one test body. */
internal class AssertionReader(
    private val src: Source,
) {
    private val m = src.masked

    fun read(t: TestCase): List<Assertion> {
        val calls =
            ASSERT_CALL
                .findAll(m.substring(0, t.bodyEnd), t.bodyStart)
                .mapNotNull { callAssertion(it, t) }
                .toList()
        return if (src.lang == Lang.KOTLIN) calls + infixAssertions(t) else calls
    }

    private fun callAssertion(
        c: MatchResult,
        t: TestCase,
    ): Assertion? {
        val open = c.range.last
        val close = src.matchClose(open)
        if (close < 0 || close > t.bodyEnd) return null
        val name = c.groupValues[1]
        val (chain, chainArgs) = chainAfter(close)
        return Assertion(src.lineOf(c.range.first), name, callArgs(name, open, close), chain, chainArgs)
    }

    private fun callArgs(
        name: String,
        open: Int,
        close: Int,
    ): List<String> {
        var args = src.args(open, close)
        if (src.lang == Lang.GO && args.firstOrNull() == "t") args = args.drop(1)
        val messageFirst =
            (name in EQUALS_FAMILY && args.size >= MESSAGE_FIRST_ARGS) ||
                (name in TRUE_FAMILY + FALSE_FAMILY && args.size == 2)
        // JUnit 4 style leading message
        return if (args.size >= 2 && args[0].startsWith("\"") && messageFirst) args.drop(1) else args
    }

    private fun chainAfter(close: Int): Pair<String?, List<String>> {
        val ch = CHAIN.find(m.substring(close + 1, minOf(m.length, close + CHAIN_LOOKAHEAD)))
        val cOpen = ch?.let { close + 1 + it.range.last }
        val cClose = cOpen?.let { src.matchClose(it) } ?: -1
        val chainArgs = if (cOpen != null && cClose > 0) src.args(cOpen, cClose) else emptyList()
        return ch?.groupValues?.get(1) to chainArgs
    }

    private fun infixAssertions(t: TestCase): List<Assertion> {
        val out = ArrayList<Assertion>()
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
        return out
    }
}

/** (expected, actual) for equality style assertions, else (null, null). */
internal fun expectedActual(a: Assertion): Pair<String?, String?> =
    when {
        a.chain == "infix" && a.name in INFIX_EQUALS -> a.chainArgs.firstOrNull() to a.args.firstOrNull()
        a.name in EQUALS_FAMILY && a.args.size >= 2 -> a.args[0] to a.args[1]
        a.name == "assertThat" && a.chain in CHAIN_EQUALS -> a.chainArgs.firstOrNull() to a.args.firstOrNull()
        else -> null to null
    }

/** Why assertion [a] can never fail, or null when it can. */
internal fun tautology(
    a: Assertion,
    expected: String?,
    actual: String?,
): String? {
    val cond = a.args.firstOrNull()?.let { norm(it) }
    return when {
        sameOperands(expected, actual) -> "assertion compares ${actual?.trim()} with itself: it can never fail"
        constantCondition(a.name, cond) -> "${a.name}($cond) can never fail"
        a.name == "assertThat" && constantChain(a.chain, cond) -> "assertThat($cond).${a.chain}() can never fail"
        else -> null
    }
}

private fun sameOperands(
    expected: String?,
    actual: String?,
): Boolean {
    val e = expected?.let { norm(it) }
    return !e.isNullOrEmpty() && actual != null && e == norm(actual)
}

private fun constantCondition(
    name: String,
    cond: String?,
): Boolean = (name in TRUE_FAMILY && cond == "true") || (name in FALSE_FAMILY && cond == "false")

private fun constantChain(
    chain: String?,
    cond: String?,
): Boolean = (chain == "isTrue" && cond == "true") || (chain == "isFalse" && cond == "false")
