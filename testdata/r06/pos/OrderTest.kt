class OrderTest {
    @Test
    fun createsOrder() {
        val order = Order.create("A1")
        assertNotNull(order)
        assertNotNull(order.id)
    }
}
