class CheckoutTest {
    private val pay = mockk<Payments>()
    private val checkout = Checkout(pay)

    @Test
    fun checksOut() {
        every { pay.charge(10) } returns true
        checkout.run(10)
        verify { pay.charge(10) }
        assertEquals(Status.PAID, checkout.status())
    }
}
