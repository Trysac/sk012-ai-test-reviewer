class OrderTest {
    @Test
    fun createsOrder() {
        val order = Order.create("A1")
        assertNotNull(order)
        assertEquals("A1", order.code)
    }
}
