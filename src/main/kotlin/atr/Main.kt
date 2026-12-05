package atr

import java.io.File
import kotlin.system.exitProcess

internal const val VERSION = "1.0.0"

internal class UsageError(
    message: String,
) : Exception(message)

internal const val USAGE = """usage: ai-test-reviewer scan [--format md|json] [--fail-on error|warn] [--coverage jacoco.xml] [--max-mock-ratio N] <paths...>
       ai-test-reviewer --version
Scans Kotlin, Java and Go test files. Exit codes: 0 clean, 1 findings at or over --fail-on, 2 usage or input error."""

private val SKIPPED_DIRS = setOf("build", "out", "target", "node_modules", "testdata", "vendor")
private val VALUE_FLAGS = setOf("--format", "--fail-on", "--coverage", "--max-mock-ratio")
private val FORMATS = setOf(null, "md", "json")
private val FAIL_ON = setOf(null, ERROR, WARN)
private val VERSION_ARGS = setOf("--version", "version")
private val HELP_ARGS = setOf("--help", "-h", "help")
private val TEST_FILE = Regex("""(?:Test|Tests|Spec|IT|TestCase)\.(?:kt|kts|java)$|_test\.go$""")

/** Parses the scan command line into [Options]. */
internal fun parseArgs(args: List<String>): Options {
    if (args.firstOrNull() != "scan") throw UsageError("expected the scan command")
    val (flags, paths) = splitArgs(args.drop(1))
    usageProblem(flags, paths)?.let { throw UsageError(it) }
    val defaults = Options(paths)
    return Options(
        paths,
        flags["--format"] ?: defaults.format,
        flags["--fail-on"] ?: defaults.failOn,
        flags["--coverage"],
        flags["--max-mock-ratio"]?.toInt() ?: defaults.maxMockRatio,
    )
}

/** Splits arguments into flag values (`--flag value` or `--flag=value`, the last one wins) and paths. */
private fun splitArgs(args: List<String>): Pair<Map<String, String>, List<String>> {
    val flags = HashMap<String, String>()
    val paths = ArrayList<String>()
    var i = 0
    while (i < args.size) {
        val a = args[i]
        val name = a.substringBefore('=')
        when {
            a in VALUE_FLAGS -> {
                if (i + 1 >= args.size) throw UsageError("$a needs a value")
                i++
                flags[a] = args[i]
            }

            '=' in a && name in VALUE_FLAGS -> {
                flags[name] = a.substringAfter('=')
            }

            a.startsWith("-") -> {
                throw UsageError("unknown flag $a")
            }

            else -> {
                paths.add(a)
            }
        }
        i++
    }
    return flags to paths
}

/** What is wrong with the parsed flags and paths, or null when nothing is. */
private fun usageProblem(
    flags: Map<String, String>,
    paths: List<String>,
): String? {
    val ratio = flags["--max-mock-ratio"]
    return when {
        ratio != null && ratio.toIntOrNull() == null -> "--max-mock-ratio needs a whole number"
        flags["--format"] !in FORMATS -> "--format must be md or json"
        flags["--fail-on"] !in FAIL_ON -> "--fail-on must be error or warn"
        ratio != null && ratio.toInt() < 1 -> "--max-mock-ratio must be 1 or more"
        paths.isEmpty() -> "no paths given"
        else -> null
    }
}

internal fun collectFiles(paths: List<String>): List<Pair<String, File>> {
    val found = sortedMapOf<String, File>()
    for (p in paths) {
        val f = File(p)
        if (!f.exists() || !f.canRead()) throw UsageError("cannot read $p")
        val shown = p.replace('\\', '/').trimEnd('/').ifEmpty { "/" }
        if (f.isFile) {
            if (langOf(f.name) ==
                null
            ) {
                throw UsageError(
                    "unsupported file $p: the CLI reads .kt, .java and " +
                        ".go; use the lite skill script for other languages",
                )
            }
            found[shown] = f
            continue
        }
        f
            .walkTopDown()
            .onEnter { d -> d == f || !(d.name.startsWith(".") || d.name in SKIPPED_DIRS) }
            .filter { it.isFile && TEST_FILE.containsMatchIn(it.name) }
            .forEach { found["$shown/" + it.relativeTo(f).invariantSeparatorsPath] = it }
    }
    return found.map { it.key to it.value }
}

/** Runs the CLI and returns the exit code; output goes to the two buffers. */
internal fun run(
    args: List<String>,
    out: StringBuilder,
    err: StringBuilder,
): Int {
    val info = infoText(args)
    if (info != null) {
        out.append(info).append('\n')
        return 0
    }
    return try {
        scan(parseArgs(args), out)
    } catch (e: UsageError) {
        err.append("error: ${e.message}\n").append(USAGE).append('\n')
        2
    } catch (e: CoverageError) {
        err.append("error: ${e.message}\n")
        2
    }
}

/** The text for `--version` or `--help`, or null for any other command line. */
private fun infoText(args: List<String>): String? {
    val only = args.singleOrNull()
    return when (only) {
        in VERSION_ARGS -> "ai-test-reviewer $VERSION"
        in HELP_ARGS -> USAGE
        else -> null
    }
}

/** Scans the files named by [opts], writes the report and returns the exit code. */
private fun scan(
    opts: Options,
    out: StringBuilder,
): Int {
    val files =
        collectFiles(opts.paths).map { (shown, file) ->
            val lang = langOf(file.name)!!
            Analyzer(Source(shown, file.readText(Charsets.UTF_8), lang), opts).run()
        }
    if (opts.coverage != null) {
        val cf = File(opts.coverage)
        if (!cf.isFile || !cf.canRead()) throw UsageError("cannot read coverage report ${opts.coverage}")
        applyCoverage(files, parseJacoco(cf.readText(Charsets.UTF_8)))
    }
    val report = Report(files)
    out.append(if (opts.format == "json") renderJson(report) else renderMarkdown(report))
    val failing = if (opts.failOn == WARN) report.errors + report.warnings else report.errors
    return if (failing > 0) 1 else 0
}

/** Command line entry point: runs the CLI and exits with its code. */
fun main(args: Array<String>) {
    val out = StringBuilder()
    val err = StringBuilder()
    val rc = run(args.toList(), out, err)
    System.out.write(out.toString().toByteArray(Charsets.UTF_8))
    System.out.flush()
    System.err.write(err.toString().toByteArray(Charsets.UTF_8))
    System.err.flush()
    exitProcess(rc)
}
