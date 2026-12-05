package atr

internal const val ERROR = "error"
internal const val WARN = "warn"

/** A file starts at this score; each error and each warning takes off its cost. */
private const val FULL_SCORE = 100
private const val ERROR_COST = 25
private const val WARN_COST = 10

internal data class Finding(
    val rule: String,
    val severity: String,
    val line: Int,
    val message: String,
)

/** One test function and the counts the rules need. */
internal class TestCase(
    val name: String,
    val line: Int,
    val bodyStart: Int,
    val bodyEnd: Int,
    val expectsViaAnnotation: Boolean,
) {
    var asserts = 0
    var verifies = 0
    var stubs = 0
    val assertsNothing: Boolean get() = asserts == 0 && verifies == 0 && !expectsViaAnnotation
}

internal class FileResult(
    val path: String,
    val sut: String?,
    val tests: List<TestCase>,
    val findings: MutableList<Finding>,
) {
    val errors: Int get() = findings.count { it.severity == ERROR }
    val warnings: Int get() = findings.count { it.severity == WARN }
    val score: Int get() = maxOf(0, FULL_SCORE - ERROR_COST * errors - WARN_COST * warnings)

    fun sorted(): List<Finding> = findings.sortedWith(compareBy({ it.line }, { it.rule }, { it.message }))
}

internal class Report(
    val files: List<FileResult>,
) {
    val errors: Int get() = files.sumOf { it.errors }
    val warnings: Int get() = files.sumOf { it.warnings }
    val tests: Int get() = files.sumOf { it.tests.size }
    val verdict: String get() =
        when {
            errors > 0 -> "reject"
            warnings > 0 -> "review"
            else -> "approve"
        }
}
