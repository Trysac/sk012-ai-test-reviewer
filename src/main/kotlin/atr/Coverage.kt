package atr

internal class CoverageError(
    message: String,
) : Exception(message)

/** Covered line count per source file name, read from a JaCoCo XML report. */
internal data class CoveredFile(
    val name: String,
    val coveredLines: Int,
)

private val SOURCEFILE = Regex("""<sourcefile\s+name="([^"]+)"\s*>([\s\S]*?)</sourcefile>""")
private val LINE = Regex("""<line\b([^>]*)>""")
private val CI = Regex("""\bci="(\d+)"""")

/**
 * Parses the report with regular expressions on purpose: an XML parser would try to load the
 * report's DOCTYPE, and this tool never touches the network.
 */
internal fun parseJacoco(xml: String): List<CoveredFile> {
    if (!xml.contains("<report")) throw CoverageError("not a JaCoCo XML report (no <report> element)")
    val byName = sortedMapOf<String, Int>()
    for (sf in SOURCEFILE.findAll(xml)) {
        val covered =
            LINE.findAll(sf.groupValues[2]).count { l ->
                (
                    CI
                        .find(l.groupValues[1])
                        ?.groupValues
                        ?.get(1)
                        ?.toIntOrNull() ?: 0
                ) > 0
            }
        byName.merge(sf.groupValues[1], covered, Int::plus)
    }
    return byName.map { CoveredFile(it.key, it.value) }
}

/**
 * SK012-COV: a source file with covered lines whose tests (matched by name, `Service.kt` and
 * `ServiceTest.kt`) include tests without any assertion. JaCoCo cannot say which test covered a
 * line, so the finding sits on the test file and says how many of its tests assert nothing.
 */
internal fun applyCoverage(
    files: List<FileResult>,
    covered: List<CoveredFile>,
) {
    for (cf in covered) {
        if (cf.coveredLines == 0) continue
        val base = cf.name.substringBeforeLast('.')
        for (f in files.filter { it.sut == base }) {
            val weak = f.tests.filter { it.assertsNothing }
            if (weak.isEmpty()) continue
            val message =
                if (weak.size == f.tests.size) {
                    "jacoco reports ${cf.coveredLines} covered lines in ${cf.name}, " +
                        "but no test in this file asserts anything: that coverage is fake"
                } else {
                    "jacoco reports ${cf.coveredLines} covered lines in ${cf.name}, but ${weak.size} " +
                        "of ${f.tests.size} tests here assert nothing: part of that coverage is fake"
                }
            f.findings.add(Finding("SK012-COV", WARN, weak.first().line, message))
        }
    }
}
