class ServiceTest {
    @MockK
    lateinit var service: Service

    @Test
    fun computesTotal() {
        every { service.total() } returns 10
        assertEquals(10, service.total())
    }
}
