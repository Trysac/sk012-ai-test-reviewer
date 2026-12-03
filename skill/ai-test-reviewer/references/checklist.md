# Anti-pattern checklist

Read each test once with these questions. A "yes" is a finding.

## Errors

- **R01 no assertion.** Does the test call the code and stop? A test without an assert, expect, verify, `t.Error`/`t.Fatal` or an expected exception passes even when the code is wrong.
- **R02 tautology.** Are both sides of an equality the same expression? `assertEquals(5, 5)`, `assertTrue(true)`, `x shouldBe x`, `expect(a).toBe(a)`.
- **R03 asserting the stub.** Is the asserted value the one a stub returns? `every { repo.find() } returns u` then `assertEquals(u, repo.find())` tests the mocking library.
- **R04 mocked subject.** Is the class named in the test file (`ServiceTest` tests `Service`) declared with `@MockK`, `@Mock`, `@Spy`, `mockk<Service>()` or `mock(Service.class)`?
- **R05 swallowed failure.** Does a `catch` take `AssertionError`, `Throwable` or `Error` without rethrowing? Does a try block expect an exception without `fail()` after the call?
- **R08 self-computed expectation.** Do both expected and actual come from the code under test? `assertEquals(sut.price(100) * 0.9, sut.price(100, 0.1))` repeats the code instead of stating the answer.

## Warnings

- **R06 not-null only.** Are all assertions `assertNotNull` or `shouldNotBeNull` with nothing on the value?
- **R07 silent skip.** `@Disabled`, `@Ignore`, `t.Skip()`, `it.skip` without a reason.
- **R09 mock-heavy.** More than three stubs or verifies per real assertion: the test checks wiring, not behavior.
- **R10 vague name.** `test1`, `t`, `works`, `foo`: the name should say what behavior is expected.

## Fixing

Replace the weak line with one assertion on an observable result: a return value, a state change, an emitted event or a thrown exception with its message. If no such result exists, delete the test and say so in the report.
