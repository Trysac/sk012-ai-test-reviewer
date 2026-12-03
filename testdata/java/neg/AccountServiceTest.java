class AccountServiceTest {
    @Mock
    AccountRepository repository;

    @InjectMocks
    AccountService accountService;

    @Test
    void deposits() {
        when(repository.balance()).thenReturn(5);
        assertEquals(15, accountService.deposit(10));
    }

    @Test
    void rejectsNegative() {
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(-1));
    }
}
