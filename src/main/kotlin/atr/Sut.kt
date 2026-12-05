package atr

private val SUT_SUFFIXES = listOf("TestCase", "Tests", "Test", "Spec", "IT")
private val WORD = Regex("""\b\w+\b""")

/** The class under test of a test file, named after the file, and the variables that hold it. */
internal class Sut(
    private val src: Source,
) {
    val name: String? = sutName(src.path, src.lang)
    private val vars: Set<String> = collectVars()
    private val call: Regex = buildCall()

    /** True when [s] calls a method on the class under test. */
    fun mentionsDirectly(s: String): Boolean = call.containsMatchIn(s)

    /** True when [s] calls the class under test or reads a local that did. */
    fun mentions(
        s: String,
        locals: Set<String>,
    ): Boolean = mentionsDirectly(s) || WORD.findAll(s).any { it.value in locals }

    /** True when both sides of an equality come from the class under test. */
    fun comparesWithItself(
        expected: String?,
        actual: String?,
        locals: Set<String>,
    ): Boolean = expected != null && actual != null && mentions(expected, locals) && mentions(actual, locals)

    private fun collectVars(): Set<String> {
        val vars = linkedSetOf("sut", "subject", "underTest", "cut", "classUnderTest")
        val c = src.masked
        for (a in INJECT_ANNOTATION.findAll(c)) {
            DECL_NAME.find(src.declarationAfter(a.range.last + 1))?.let { d ->
                vars.add(d.groupValues[1].ifEmpty { d.groupValues[2] })
            }
        }
        val s = name ?: return vars
        vars.add(lowerCamel(s))
        val esc = Regex.escape(s)
        val patterns =
            listOf(
                Regex("""\b(\w+)\s*:\s*$esc\b(?![\w.])"""),
                Regex("""\b(?:val|var)\s+(\w+)\s*=\s*$esc\s*\("""),
                Regex("""\b$esc\s+(\w+)\s*[=;]"""),
                Regex("""\bvar\s+(\w+)\s*=\s*new\s+$esc\s*\("""),
            )
        for (p in patterns) for (g in p.findAll(c)) vars.add(g.groupValues[1])
        return vars
    }

    private fun buildCall(): Regex {
        val names = vars.joinToString("|") { Regex.escape(it) }
        val ctor = name?.let { """|\b(?:new\s+)?${Regex.escape(it)}\s*\([^()\n]*\)\s*\.\s*\w+\s*\(""" } ?: ""
        return Regex("""\b(?:$names)\s*\.\s*\w+\s*\($ctor""")
    }
}

/** The class under test named by a test file (`UserServiceTest.kt` -> `UserService`); none for Go. */
internal fun sutName(
    path: String,
    lang: Lang,
): String? {
    val base = path.substringAfterLast('/').substringBeforeLast('.')
    val suffix = SUT_SUFFIXES.firstOrNull { base.endsWith(it) && base.length > it.length }
    return if (lang == Lang.GO || suffix == null) null else base.removeSuffix(suffix)
}

/** [s] with its first character in lower case. */
internal fun lowerCamel(s: String): String = s.replaceFirstChar { it.lowercaseChar() }
