class ServiceTest {
    private val sut = Service()

    @Test
    fun runReturnsDone() {
        assertEquals(Status.DONE, sut.run())
    }
}
