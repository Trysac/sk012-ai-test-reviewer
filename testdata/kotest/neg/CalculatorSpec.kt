class CalculatorSpec : StringSpec({
    "adds two numbers" {
        Calculator().add(1, 2) shouldBe 3
    }
})
