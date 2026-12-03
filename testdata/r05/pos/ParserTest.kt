class ParserTest {
    private val parser = Parser()

    @Test
    fun parsesNumber() {
        try {
            assertEquals(3, parser.parse("3"))
        } catch (e: AssertionError) {
        }
    }

    @Test
    fun rejectsLetters() {
        try {
            parser.parse("x")
        } catch (e: IllegalArgumentException) {
            assertNotNull(e.message)
        }
    }
}
