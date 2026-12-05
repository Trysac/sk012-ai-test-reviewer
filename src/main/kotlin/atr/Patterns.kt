package atr

// Patterns shared by the test finder, the assertion reader and the rules.
internal val TEST_ANNOTATION =
    Regex(
        """@(?:org\.junit(?:\.jupiter\.api|\.jupiter\.params)?\.)?(?:Te""" +
            """st|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b""",
    )
internal val KOTLIN_FUN = Regex("""\bfun\s+(?:<[^>\n]*>\s*)?(`[^`\n]+`|[A-Za-z_]\w*)\s*\(""")
internal val JAVA_METHOD = Regex("""\bvoid\s+([A-Za-z_]\w*)\s*\(""")
internal val GO_TEST = Regex("""\bfunc\s+(Test\w*)\s*\(\s*\w+\s+\*testing\.T\s*\)\s*\{""")
internal val KOTEST_SPEC =
    Regex(
        """:\s*(?:String|Fun|Should|Describe|Behavior""" +
            """|Word|Free|Expect|Feature|Annotation)Spec\b""",
    )
internal val KOTEST_CALL =
    Regex(
        """\b(?:test|it|should|scenario|then)\s""" +
            """*\(\s*"((?:[^"\\\n]|\\.)*)"\s*\)\s*\{""",
    )
internal val KOTEST_STRING = Regex("""(?m)^[ \t]*"((?:[^"\\\n]|\\.)*)"\s*\{""")

internal val ASSERT_LINE =
    Regex(
        """\b(?:assert\w*|fail)\s*(?:<[^>\n]*>\s*)?[({]""" +
            """|\b(?:assert|require)\.\w+\s*\(""" +
            """|\bshould[A-Z]\w*\b""" +
            """|\b(?:expect|check)[A-Z]\w*\s*\(""" +
            """|\bt\.(?:Error|Errorf|Fatal|Fatalf|Fail|FailNow|Run)\s*\(""",
    )
internal val GO_HELPER = Regex("""\b[a-z]\w*\s*\(\s*t\s*[,)]""")
internal val NOT_NULL =
    Regex(
        """\bassertNotNull\s*\(|\bshouldNotBeNull\b|\.is""" +
            """NotNull\s*\(|\b(?:assert|require)\.NotNil\s*\(""",
    )
internal val ASSERT_THAT = Regex("""\bassertThat\s*\(""")
internal val VERIFY_LINE =
    Regex(
        """\b(?:co)?verify(?:All|Order|Sequence)?\s*(?:\([^)\n]*\)\s*)?\{""" +
            """|\bverify\s*\(""" +
            """|\b(?:confirmVerified|verifyNoInteractions|verif""" +
            """yNoMoreInteractions|verifyZeroInteractions)\s*\(""",
    )
internal val STUB_LINE =
    Regex(
        """\b(?:co)?every\s*\{""" +
            """|\b(?:when|whenever)`?\s*\([^\n]*\)\s*\.then\w*\s*\(""" +
            """|\bgiven\s*\([^\n]*\)\s*\.will\w*\s*\(""" +
            """|\bdo(?:Return|Throw|Answer|Nothing)\s*\(""",
    )
internal val EVERY_EXPR = Regex("""\b(?:co)?every\s*\{(.+?)\}\s*(?:returns|answers|throws)\b""")
internal val WHEN_CALL = Regex("""\b(?:when|whenever|given)`?\s*\(""")
internal val ASSERT_CALL = Regex("""\b((?:assert|require)\.\w+|assert\w*)\s*(?:<[^>\n]*>\s*)?\(""")
internal val INFIX = Regex("""\s(should[A-Z]\w*)\s+""")
internal val CHAIN = Regex("""^\s*\.\s*(\w+)\s*\(""")
internal val KOTLIN_LOCAL = Regex("""\b(?:val|var)\s+(\w+)\s*(?::[^=\n]+)?=\s*([^\n]+)""")
internal val JAVA_LOCAL =
    Regex(
        """\b(?:var|[A-Z][\w.]*(?:<[^>\n]*>)?(?:\[\])?|int|long|doub""" +
            """le|float|boolean|char|byte|short)\s+(\w+)\s*=\s*([^;\n]+)""",
    )
internal val GO_LOCAL = Regex("""\b(\w+)(?:\s*,\s*\w+)*\s*:=\s*([^\n]+)""")
internal val TRY = Regex("""\btry\s*\{""")
internal val CATCH = Regex("""^\s*catch\s*\(""")
internal val THROW = Regex("""\bthrow\b""")
internal val FAIL_CALL = Regex("""\bfail\s*\(""")
internal val DISABLED = Regex("""@(?:Disabled|Ignore)\b""")
internal val REASON = Regex("""^\s*\(\s*(?:value\s*=\s*)?"([^"]*)"""")
internal val GO_SKIP = Regex("""\bt\.Skip(?:Now)?\s*\(\s*\)""")
internal val MOCK_ANNOTATION = Regex("""@(?:MockK|RelaxedMockK|SpyK|Mock|Spy|MockBean|SpyBean)\b""")
internal val INJECT_ANNOTATION = Regex("""@(?:InjectMocks|InjectMockKs)\b""")
internal val DECL_NAME = Regex("""\b(?:val|var)\s+(\w+)|\b[A-Z]\w*(?:<[^>\n]*>)?\s+(\w+)\s*[;=]""")
internal val NON_DESCRIPTIVE =
    Regex(
        "(?:test|t|it|should|works|itworks|check|foo|bar|baz|tmp|temp|example|sample|todo|newtest|mytest|" +
            "testcase|case|scenario|testit|testthis|testmethod|testfunction)\\d*",
    )

internal val EQUALS_FAMILY =
    setOf(
        "assertEquals",
        "assertSame",
        "assertArrayEquals",
        "assertContentEquals",
        "assertIterableEquals",
        "assert.Equal",
        "require.Equal",
        "assert.EqualValues",
        "require.EqualValues",
        "assert.Exactly",
        "require.Exactly",
        "assert.Same",
        "require.Same",
    )
internal val TRUE_FAMILY = setOf("assertTrue", "assert", "assert.True", "require.True")
internal val FALSE_FAMILY = setOf("assertFalse", "assert.False", "require.False")
internal val CHAIN_EQUALS = setOf("isEqualTo", "isSameAs")
internal val INFIX_EQUALS = setOf("shouldBe", "shouldEqual", "shouldBeEqualTo", "shouldBeSameInstanceAs")
internal val SWALLOWING = setOf("AssertionError", "AssertionFailedError", "Throwable", "Error", "ComparisonFailure")
