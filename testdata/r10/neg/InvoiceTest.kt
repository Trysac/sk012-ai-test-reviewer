class InvoiceTest {
    @Test
    fun `counts one line per item`() {
        assertEquals(2, Invoice(2).lines())
    }
}
