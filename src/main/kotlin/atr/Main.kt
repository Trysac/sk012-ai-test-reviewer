package atr

import java.io.File
import kotlin.system.exitProcess

const val VERSION = "1.0.0"

class UsageError(message: String) : Exception(message)

const val USAGE = """usage: ai-test-reviewer scan [--format md|json] [--fail-on error|warn] [--coverage jacoco.xml] [--max-mock-ratio N] <paths...>
       ai-test-reviewer --version
Scans Kotlin, Java and Go test files. Exit codes: 0 clean, 1 findings at or over --fail-on, 2 usage or input error."""

private val SKIPPED_DIRS = setOf("build", "out", "target", "node_modules", "testdata", "vendor")
private val TEST_FILE = Regex("""(?:Test|Tests|Spec|IT|TestCase)\.(?:kt|kts|java)$|_test\.go$""")

fun parseArgs(args: List<String>): Options {
    if (args.isEmpty() || args[0] != "scan") throw UsageError("expected the scan command")
    val paths = ArrayList<String>()
    var format = "md"
    var failOn = ERROR
    var coverage: String? = null
    var ratio = 3
    var i = 1
    fun value(flag: String): String {
        if (i + 1 >= args.size) throw UsageError("$flag needs a value")
        i++
        return args[i]
    }
    while (i < args.size) {
        val a = args[i]
        when {
            a == "--format" -> format = value(a)
            a.startsWith("--format=") -> format = a.substringAfter('=')
            a == "--fail-on" -> failOn = value(a)
            a.startsWith("--fail-on=") -> failOn = a.substringAfter('=')
            a == "--coverage" -> coverage = value(a)
            a.startsWith("--coverage=") -> coverage = a.substringAfter('=')
            a == "--max-mock-ratio" -> ratio = value(a).toIntOrNull() ?: throw UsageError("--max-mock-ratio needs a whole number")
            a.startsWith("--max-mock-ratio=") -> ratio = a.substringAfter('=').toIntOrNull() ?: throw UsageError("--max-mock-ratio needs a whole number")
            a.startsWith("-") -> throw UsageError("unknown flag $a")
            else -> paths.add(a)
        }
        i++
    }
    if (format != "md" && format != "json") throw UsageError("--format must be md or json")
    if (failOn != ERROR && failOn != WARN) throw UsageError("--fail-on must be error or warn")
    if (ratio < 1) throw UsageError("--max-mock-ratio must be 1 or more")
    if (paths.isEmpty()) throw UsageError("no paths given")
    return Options(paths, format, failOn, coverage, ratio)
}

fun collectFiles(paths: List<String>): List<Pair<String, File>> {
    val found = sortedMapOf<String, File>()
    for (p in paths) {
        val f = File(p)
        if (!f.exists() || !f.canRead()) throw UsageError("cannot read $p")
        val shown = p.replace('\\', '/').trimEnd('/').ifEmpty { "/" }
        if (f.isFile) {
            if (langOf(f.name) == null) throw UsageError("unsupported file $p: the CLI reads .kt, .java and .go; use the lite skill script for other languages")
            found[shown] = f
            continue
        }
        f.walkTopDown()
            .onEnter { d -> d == f || !(d.name.startsWith(".") || d.name in SKIPPED_DIRS) }
            .filter { it.isFile && TEST_FILE.containsMatchIn(it.name) }
            .forEach { found["$shown/" + it.relativeTo(f).invariantSeparatorsPath] = it }
    }
    return found.map { it.key to it.value }
}

/** Runs the CLI and returns the exit code; output goes to the two buffers. */
fun run(args: List<String>, out: StringBuilder, err: StringBuilder): Int {
    if (args.size == 1 && (args[0] == "--version" || args[0] == "version")) {
        out.append("ai-test-reviewer $VERSION\n"); return 0
    }
    if (args.size == 1 && (args[0] == "--help" || args[0] == "-h" || args[0] == "help")) {
        out.append(USAGE).append('\n'); return 0
    }
    return try {
        val opts = parseArgs(args)
        val files = collectFiles(opts.paths).map { (shown, file) ->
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
        if (failing > 0) 1 else 0
    } catch (e: UsageError) {
        err.append("error: ${e.message}\n").append(USAGE).append('\n'); 2
    } catch (e: CoverageError) {
        err.append("error: ${e.message}\n"); 2
    }
}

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
