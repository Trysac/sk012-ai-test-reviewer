class PricingTest {
    private val sut = Pricing()

    @Test
    fun appliesDiscount() {
        assertEquals(90.0, sut.price(100, 0.1))
    }
}
