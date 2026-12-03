class ServiceTest {
    private val sut = Service()

    @Test
    fun coversRun() {
        sut.run()
    }

    @Test
    fun runReturnsDone() {
        assertEquals(Status.DONE, sut.run())
    }
}
