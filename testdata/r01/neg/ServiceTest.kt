class ServiceTest {
    private val sut = Service()

    @Test
    fun runsTheJob() {
        assertEquals(Status.DONE, sut.run())
    }

    @Test(expected = IllegalStateException::class)
    fun failsWhenStopped() { sut.stop(); sut.run() }
}
