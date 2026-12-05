package atr.tests

import atr.Analyzer
import atr.CoverageError
import atr.Lang
import atr.Options
import atr.Source
import atr.parseJacoco
import atr.run
import kotlin.system.exitProcess

/** Self-contained test runner: runs under JUnit (HarnessTest) and under plain kotlinc (scripts/check.sh). */
private var passed = 0
private val failures = ArrayList<String>()

private fun check(
    name: String,
    body: () -> Unit,
) {
    try {
        body()
        passed++
    } catch (e: Throwable) {
        failures.add("$name: ${e.message}")
    }
}

private fun expect(
    cond: Boolean,
    msg: () -> String,
) {
    if (!cond) throw AssertionError(msg())
}

private class Result(
    val code: Int,
    val out: String,
    val err: String,
)

private fun cli(vararg args: String): Result {
    val out = StringBuilder()
    val err = StringBuilder()
    val code = run(args.toList(), out, err)
    return Result(code, out.toString(), err.toString())
}

private fun rules(json: String): List<String> =
    Regex(""""rule": "([A-Z0-9-]+)"""").findAll(json).map { it.groupValues[1] }.toList()

private fun scanText(
    name: String,
    text: String,
    lang: Lang = Lang.KOTLIN,
): List<String> = Analyzer(Source(name, text, lang), Options(listOf(name))).run().findings.map { it.rule }

private const val TD = "testdata"

/** Runs every harness check and returns the failures (empty when all pass). */
internal fun runHarness(): List<String> {
    passed = 0
    failures.clear()
    ruleFixtures()
    specCases()
    parsingChecks()
    exitCodeChecks()
    outputChecks()
    return failures.toList()
}

/** Every rule: the positive fixture raises it, the negative fixture is clean. */
private fun ruleFixtures() {
    // Every rule: the positive fixture raises it, the negative fixture is clean.
    val expected =
        mapOf(
            "r01" to "SK012-R01",
            "r02" to "SK012-R02",
            "r03" to "SK012-R03",
            "r04" to "SK012-R04",
            "r05" to "SK012-R05",
            "r06" to "SK012-R06",
            "r07" to "SK012-R07",
            "r08" to "SK012-R08",
            "r09" to "SK012-R09",
            "r10" to "SK012-R10",
        )
    for ((dir, rule) in expected) {
        check("$dir positive raises $rule") {
            val r = cli("scan", "--format", "json", "$TD/$dir/pos")
            expect(rule in rules(r.out)) { "missing $rule in ${rules(r.out)}" }
        }
        check("$dir negative is clean") {
            val r = cli("scan", "--format", "json", "--fail-on", "warn", "$TD/$dir/neg")
            expect(r.code == 0 && rules(r.out).isEmpty()) { "rc=${r.code} rules=${rules(r.out)}" }
        }
    }
    for (lang in listOf("java", "go", "kotest")) {
        check("$lang positive has findings") {
            val r = cli("scan", "--format", "json", "$TD/$lang/pos")
            expect(r.code == 1 && "SK012-R01" in rules(r.out)) { "rc=${r.code} rules=${rules(r.out)}" }
        }
        check("$lang negative is clean") {
            val r = cli("scan", "--format", "json", "--fail-on", "warn", "$TD/$lang/neg")
            expect(r.code == 0 && rules(r.out).isEmpty()) { "rc=${r.code} rules=${rules(r.out)}" }
        }
    }
}

/** The seven minimum cases of the spec, inline. */
private fun specCases() {
    check("case 1: test without assertion") {
        expect(
            "SK012-R01" in
                scanText(
                    "ServiceTest.kt",
                    "class ServiceTest {\n@Test " +
                        "fun runs() { sut.run() }\n}",
                ),
        ) { "no R01" }
    }
    check("case 2: assertEquals(5, 5)") {
        expect(
            "SK012-R02" in
                scanText(
                    "MathTest.kt",
                    "class MathTest {\n@Test fun " +
                        "same() { assertEquals(5, 5) }\n}",
                ),
        ) { "no R02" }
    }
    check("case 3: asserting the stubbed value") {
        val t =
            "class UserTest {\n@Test fun finds() {\nevery { " +
                "repo.find() } returns u\nassertEquals(u, repo.find())\n}\n}"
        expect("SK012-R03" in scanText("UserTest.kt", t)) { "no R03" }
    }
    check("case 4: mocking the class under test") {
        val t =
            "class ServiceTest {\n@MockK lateinit var service: Service\n" +
                "@Test fun x1() { assertEquals(1, other.value()) }\n}"
        expect("SK012-R04" in scanText("ServiceTest.kt", t)) { "no R04" }
    }
    check("case 5: catching AssertionError") {
        val t =
            "class ParserTest {\n@Test fun parses() {\ntry { " +
                "assertEquals(1, p.parse()) } catch (e: AssertionError) {}\n}\n}"
        expect("SK012-R05" in scanText("ParserTest.kt", t)) { "no R05" }
    }
    check("case 6: real assertions exit 0") {
        val r = cli("scan", "$TD/clean")
        expect(r.code == 0 && r.out.contains("No findings.")) { "rc=${r.code}\n${r.out}" }
    }
    check("case 7: coverage from a test without assertions is flagged") {
        val r = cli("scan", "--format", "json", "--coverage", "$TD/coverage/jacoco.xml", "$TD/coverage/pos")
        expect("SK012-COV" in rules(r.out)) { "no SK012-COV in ${rules(r.out)}" }
        val n = cli("scan", "--format", "json", "--coverage", "$TD/coverage/jacoco.xml", "$TD/coverage/neg")
        expect(n.code == 0 && rules(n.out).isEmpty()) { "negative coverage case: ${rules(n.out)}" }
    }
}

private fun parsingChecks() {
    check("comments and strings do not count as assertions") {
        val t =
            "class AT {\n@Test fun noCheck() {\n// assertEquals(1, " +
                "2)\nval s = \"assertTrue(x)\"\nrun()\n}\n}"
        expect("SK012-R01" in scanText("AT.kt", t)) { "R01 expected" }
    }
    check("JUnit 4 expected exception counts as an assertion") {
        val t = "class AT {\n@Test(expected = IllegalStateException::class) fun fails() { run() }\n}"
        expect("SK012-R01" !in scanText("AT.kt", t)) { "R01 not expected" }
    }
    check("Go helper taking t counts as an assertion") {
        val t = "package a\nfunc TestX(t *testing.T) {\n\tcheckSum(t, 3)\n}\n"
        expect(scanText("a_test.go", t, Lang.GO).isEmpty()) { "expected clean" }
    }
    check("CRLF input gives the same lines as LF") {
        val lf = "class AT {\n@Test fun noCheck() {\nrun()\n}\n}\n"
        val a = Analyzer(Source("AT.kt", lf, Lang.KOTLIN), Options(listOf("x"))).run().findings
        val b = Analyzer(Source("AT.kt", lf.replace("\n", "\r\n"), Lang.KOTLIN), Options(listOf("x"))).run().findings
        expect(a == b) { "$a vs $b" }
    }
    check("max mock ratio flag changes R09") {
        val r = cli("scan", "--format", "json", "--max-mock-ratio", "10", "$TD/r09/pos")
        expect("SK012-R09" !in rules(r.out)) { "R09 should be silenced" }
    }
}

private fun exitCodeChecks() {
    check("warnings exit 0 by default and 1 with --fail-on warn") {
        expect(cli("scan", "$TD/r07/pos").code == 0) { "default" }
        expect(cli("scan", "--fail-on", "warn", "$TD/r07/pos").code == 1) { "fail-on warn" }
    }
    check("missing path exits 2") { expect(cli("scan", "$TD/nope").code == 2) { "rc" } }
    check("unknown flag exits 2") { expect(cli("scan", "--bogus", TD).code == 2) { "rc" } }
    check("bad format exits 2") { expect(cli("scan", "--format", "xml", TD).code == 2) { "rc" } }
    check("no command exits 2") { expect(cli().code == 2) { "rc" } }
    check("unsupported file exits 2 and points to the lite script") {
        val r = cli("scan", "$TD/lite/pos/thing.test.ts")
        expect(r.code == 2 && r.err.contains("lite")) { r.err }
    }
    check("non-JaCoCo coverage exits 2") {
        expect(cli("scan", "--coverage", "$TD/coverage/not-jacoco.xml", "$TD/clean").code == 2) { "rc" }
    }
    check("parseJacoco counts covered lines and rejects other XML") {
        val c =
            parseJacoco(
                "<report><sourcefile name=\"A.kt\"><line nr=\"1\" " +
                    "ci=\"2\"/><line nr=\"2\" ci=\"0\"/></sourcefile></report>",
            )
        expect(c.size == 1 && c[0].coveredLines == 1) { "$c" }
        val error = runCatching { parseJacoco("<coverage/>") }.exceptionOrNull()
        expect(error is CoverageError) { "no error" }
    }
    check("version and help exit 0") {
        expect(cli("--version").out.trim() == "ai-test-reviewer 1.0.0") { "version" }
        expect(cli("--help").code == 0) { "help" }
    }
}

private fun outputChecks() {
    check("walk skips build and dot folders and non-test files") {
        val r = cli("scan", "--format", "json", "$TD/clean")
        expect(!r.out.contains("build/") && !r.out.contains(".cache") && !r.out.contains("Helper")) { r.out }
    }
    check("JSON has files, summary and verdict") {
        val r = cli("scan", "--format", "json", "$TD/r02/pos")
        expect(
            r.out.contains("\"verdict\": \"reject\"") && r.out.contains("\"summary\"") &&
                r.out.contains("\"score\": 50"),
        ) { r.out }
    }
    check("verdict review on warnings only") {
        expect(cli("scan", "--format", "json", "$TD/r07/pos").out.contains("\"verdict\": \"review\"")) { "verdict" }
    }
    check("output is deterministic") {
        val a = cli("scan", "--format", "json", TD)
        val b = cli("scan", "--format", "json", TD)
        expect(a.out == b.out && a.out.isNotEmpty()) { "outputs differ" }
    }
    check("markdown escapes pipes") {
        val m =
            atr.renderMarkdown(
                atr.Report(
                    listOf(
                        atr.FileResult(
                            "a|b.kt",
                            "a",
                            emptyList(),
                            mutableListOf(atr.Finding("SK012-R01", "error", 1, "x|y")),
                        ),
                    ),
                ),
            )
        expect(m.contains("a\\|b.kt") && m.contains("x\\|y")) { m }
    }
}

/** Entry point for scripts/check.sh, which builds the harness with kotlinc only. */
fun main() {
    val failed = runHarness()
    println("passed $passed, failed ${failed.size}")
    failed.forEach { println("FAIL $it") }
    exitProcess(if (failed.isEmpty()) 0 else 1)
}
