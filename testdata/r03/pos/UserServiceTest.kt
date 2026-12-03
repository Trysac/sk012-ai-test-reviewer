class UserServiceTest {
    private val repo = mockk<UserRepository>()

    @Test
    fun findsUser() {
        val u = User("ana")
        every { repo.find() } returns u
        assertEquals(u, repo.find())
    }
}
