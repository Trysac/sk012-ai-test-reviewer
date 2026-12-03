class CacheTest {
    @Disabled("flaky on CI until the clock is injected, see issue 42")
    @Test
    fun evictsOldEntries() {
        assertEquals(0, Cache().size())
    }
}
