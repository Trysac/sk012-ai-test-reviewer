class PricingTest {
    private val sut = Pricing()

    @Test
    fun appliesDiscount() {
        assertEquals(sut.price(100) * 0.9, sut.price(100, 0.1))
    }
}
