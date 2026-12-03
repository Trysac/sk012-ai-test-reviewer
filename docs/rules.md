# Rules

Every rule has a positive fixture (`testdata/rNN/pos`) that raises it and a negative fixture (`testdata/rNN/neg`) that scans clean. Line numbers in findings point at the test function, or at the assertion for R02, R03 and R08.

## SK012-R01 error: no assertion

A test that calls code and checks nothing passes whatever the code does.

```kotlin
@Test fun runsTheJob() { sut.run() }                         // R01
@Test fun runsTheJob() { assertEquals(Status.DONE, sut.run()) } // ok
```

Counts as an assertion: `assert*`, `fail(`, `assertThat`, AssertJ and Truth chains, Kotest `shouldX`, `expect*`, `check*`, `verify`, Go `t.Error*`, `t.Fatal*`, `t.Fail*`, `t.Run`, testify `assert.`/`require.`, a helper call that receives `t`, and JUnit 4 `@Test(expected = ...)`.

## SK012-R02 error: tautology

```kotlin
assertEquals(5, 5)          // R02
assertTrue(true)            // R02
3 shouldBe 3                // R02
assertEquals(5, math.add(2, 3)) // ok
```

## SK012-R03 error: asserting the stub

```kotlin
every { repo.find() } returns u
assertEquals(u, repo.find())         // R03: tests MockK, not the code
assertEquals("ANA", service.displayName()) // ok
```

Also `when(x).thenReturn(...)`, `whenever`, `given(...).willReturn`, and a local variable assigned from the stubbed call.

## SK012-R04 error: the class under test is mocked

The class under test comes from the file name: `ServiceTest.kt` tests `Service` (suffixes `Test`, `Tests`, `Spec`, `IT`, `TestCase`).

```kotlin
@MockK lateinit var service: Service   // R04 in ServiceTest
@MockK lateinit var prices: PriceRepository // ok
```

Also `mockk<Service>()`, `spyk(Service(...))`, `mock(Service.class)`, `@Mock`, `@Spy`.

## SK012-R05 error: swallowed failure

```kotlin
try { assertEquals(3, parser.parse("3")) } catch (e: AssertionError) { } // R05
try { parser.parse("x") } catch (e: IllegalArgumentException) { }       // R05: no fail()
assertThrows<IllegalArgumentException> { parser.parse("x") }            // ok
```

## SK012-R06 warn: not-null only

```kotlin
assertNotNull(order); assertNotNull(order.id)        // R06
assertNotNull(order); assertEquals("A1", order.code) // ok
```

## SK012-R07 warn: skip without a reason

```kotlin
@Disabled                                // R07
@Disabled("flaky until the clock is injected") // ok
```

Go: `t.Skip()` and `t.SkipNow()` without arguments.

## SK012-R08 error: expected value from the code under test

```kotlin
assertEquals(sut.price(100) * 0.9, sut.price(100, 0.1)) // R08
assertEquals(90.0, sut.price(100, 0.1))                 // ok
```

The subject is any of `sut`, `subject`, `underTest`, `cut`, the lower camel name of the class under test, `@InjectMocks` fields and variables of its type. R08 is not reported when R02 already fires on the same line.

## SK012-R09 warn: mock-heavy

Stubs plus verifies greater than `--max-mock-ratio` (default 3) times the number of assertions.

## SK012-R10 warn: non-descriptive name

Names of two characters or fewer, and names such as `test`, `test1`, `t`, `it`, `works`, `foo`, `testIt`.

## SK012-COV warn: fake coverage

With `--coverage`, a source file that JaCoCo reports as covered while its test file contains tests without assertions. See [usage.md](usage.md#coverage).
