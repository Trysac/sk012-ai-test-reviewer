class ParserTest {
    private val parser = Parser()

    @Test
    fun parsesNumber() {
        assertEquals(3, parser.parse("3"))
    }

    @Test
    fun rejectsLetters() {
        try {
            parser.parse("x")
            fail("expected an exception")
        } catch (e: IllegalArgumentException) {
            assertEquals("not a number: x", e.message)
        }
    }
}
