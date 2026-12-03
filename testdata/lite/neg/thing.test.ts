describe("cart", () => {
  it("adds an item", () => {
    cart.add("apple")
    expect(cart.size()).toBe(1)
  })

  test("labels differ", () => {
    expect(label("a")).toEqual("A")
    assertEquals("a", "b".lower())
  })

  it.skip("removes items", () => { // blocked until the store mock lands
    expect(cart.remove("apple")).toBe(true)
  })
})
