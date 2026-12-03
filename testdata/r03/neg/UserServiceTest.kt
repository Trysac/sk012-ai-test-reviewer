class UserServiceTest {
    private val repo = mockk<UserRepository>()
    private val service = UserService(repo)

    @Test
    fun findsUser() {
        val u = User("ana")
        every { repo.find() } returns u
        assertEquals("ANA", service.displayName())
    }
}
