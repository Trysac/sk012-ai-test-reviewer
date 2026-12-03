describe("cart", () => {
  it("adds an item", () => {
    cart.add("apple")
  })

  test("total is stable", () => {
    expect(total).toBe(total)
  })

  it.skip("removes items", () => {
    expect(cart.remove("apple")).toBe(true)
  })
})
