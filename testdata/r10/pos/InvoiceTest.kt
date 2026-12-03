class InvoiceTest {
    @Test
    fun test1() {
        assertEquals(2, Invoice(2).lines())
    }

    @Test
    fun works() {
        assertEquals(0, Invoice(0).lines())
    }
}
