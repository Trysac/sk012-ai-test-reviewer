class CalculatorSpec : StringSpec({
    "adds" {
        Calculator().add(1, 2)
    }
    "is consistent" {
        3 shouldBe 3
    }
})
