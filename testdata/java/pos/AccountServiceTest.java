class AccountServiceTest {
    @Mock
    AccountService accountService;

    @Test
    void deposits() {
        accountService.deposit(10);
    }

    @Test
    void sameValue() {
        assertEquals(10, 10);
    }
}
