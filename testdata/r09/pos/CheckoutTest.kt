class CheckoutTest {
    private val cart = mockk<Cart>()
    private val pay = mockk<Payments>()
    private val mail = mockk<Mailer>()
    private val checkout = Checkout(cart, pay, mail)

    @Test
    fun checksOut() {
        every { cart.total() } returns 10
        every { cart.items() } returns listOf("a")
        every { pay.charge(10) } returns true
        every { mail.send(any()) } returns Unit
        checkout.run()
        verify { pay.charge(10) }
        verify { mail.send(any()) }
        assertEquals(Status.PAID, checkout.status())
    }
}
