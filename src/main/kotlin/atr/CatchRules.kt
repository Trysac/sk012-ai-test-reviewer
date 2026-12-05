package atr

private const val CATCH_LOOKAHEAD = 200

private class Catch(
    val start: Int,
    val types: List<String>,
    val block: String,
    val end: Int,
)

/** SK012-R05: catch blocks that make a test unable to fail. */
internal class CatchRules(
    private val src: Source,
) {
    private val m = src.masked

    /** (offset, message) of each R05 finding in test [t]; at most one per try block. */
    fun check(t: TestCase): List<Pair<Int, String>> =
        TRY
            .findAll(m.substring(0, t.bodyEnd), t.bodyStart)
            .mapNotNull { tr ->
                val open = tr.range.last
                val close = src.matchClose(open)
                if (close < 0 || close > t.bodyEnd) null else firstBadCatch(t, m.substring(open, close), close + 1)
            }.toList()

    private fun firstBadCatch(
        t: TestCase,
        tryBlock: String,
        after: Int,
    ): Pair<Int, String>? {
        var found: Pair<Int, String>? = null
        var c = catchAt(after)
        while (found == null && c != null) {
            found = verdict(t, tryBlock, c)
            c = catchAt(c.end + 1)
        }
        return found
    }

    private fun catchAt(k: Int): Catch? {
        val c = CATCH.find(m.substring(k, minOf(m.length, k + CATCH_LOOKAHEAD)))
        val pOpen = c?.let { k + it.range.last }
        val pClose = pOpen?.let { src.matchClose(it) } ?: -1
        val bOpen = if (pClose < 0) -1 else m.indexOf('{', pClose)
        val bClose = if (bOpen < 0) -1 else src.matchClose(bOpen)
        return if (c == null || pOpen == null || bClose < 0) {
            null
        } else {
            Catch(
                k + c.range.first,
                catchTypes(src.code.substring(pOpen + 1, pClose)),
                m.substring(bOpen, bClose),
                bClose,
            )
        }
    }

    private fun verdict(
        t: TestCase,
        tryBlock: String,
        c: Catch,
    ): Pair<Int, String>? {
        val swallowed = c.types.firstOrNull { it in SWALLOWING }
        return when {
            THROW.containsMatchIn(c.block) -> {
                null
            }

            swallowed != null -> {
                c.start to "catch of $swallowed swallows assertion failures: test ${t.name} can never fail"
            }

            !FAIL_CALL.containsMatchIn(tryBlock) -> {
                c.start to
                    "${c.types.joinToString("|")} caught without fail() in the try block: " +
                    "test ${t.name} passes when nothing is thrown; use assertThrows"
            }

            else -> {
                null
            }
        }
    }

    private fun catchTypes(param: String): List<String> {
        val p = param.trim()
        val typeText = if (src.lang == Lang.KOTLIN) p.substringAfter(':', "") else p.substringBeforeLast(' ', p)
        return typeText
            .removePrefix("final ")
            .split('|')
            .map { it.trim().substringAfterLast('.') }
            .filter { it.isNotEmpty() }
    }
}
