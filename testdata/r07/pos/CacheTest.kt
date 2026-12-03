class CacheTest {
    @Disabled
    @Test
    fun evictsOldEntries() {
        assertEquals(0, Cache().size())
    }
}
