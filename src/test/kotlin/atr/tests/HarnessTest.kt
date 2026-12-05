package atr.tests

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HarnessTest {
    @Test
    fun everyHarnessCheckPasses() {
        assertEquals(emptyList<String>(), runHarness())
    }
}
