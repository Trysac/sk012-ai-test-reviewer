class ServiceTest {
    @MockK
    lateinit var prices: PriceRepository

    @Test
    fun computesTotal() {
        every { prices.all() } returns listOf(4, 6)
        assertEquals(10, Service(prices).total())
    }
}
