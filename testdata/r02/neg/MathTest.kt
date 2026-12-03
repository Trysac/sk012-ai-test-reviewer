class MathTest {
    private val math = Math()

    @Test
    fun addsNumbers() {
        assertEquals(5, math.add(2, 3))
    }
}
