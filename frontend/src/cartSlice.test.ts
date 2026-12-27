// Runtime validation coverage for: persistent cart interactions.
import { describe, expect, it } from "vitest";
import reducer, { addToCart, removeFromCart, setCartQuantity } from "./cartSlice";
import type { Product } from "./types";

const product: Product = {
  id: 12,
  name: "Everyday bag",
  slug: "everyday-bag",
  description: "A practical daily carry.",
  sku: "SN-012",
  brand: "SHOPNEST",
  brandSlug: "shopnest",
  category: "Accessories",
  categorySlug: "accessories",
  imageUrl: "https://images.example.test/bag.jpg",
  price: 1000,
  discountPrice: 800,
  stockQuantity: 3,
  rating: 4.5,
  reviewCount: 14,
  sizes: ["M"],
  colors: ["Sage", "Ivory"],
  specifications: {},
  featured: false,
  bestSeller: true,
};

describe("cart interactions", () => {
  it("merges the same product variant and caps quantity at available stock", () => {
    let state = reducer(undefined, addToCart({ product, size: "M", color: "Sage" }));
    state = reducer(state, addToCart({ product, size: "M", color: "Sage" }));
    state = reducer(state, setCartQuantity({ lineKey: "12:M:Sage", quantity: 20 }));

    expect(state.items).toHaveLength(1);
    expect(state.items[0].quantity).toBe(3);
  });

  it("keeps different variants separate and removes a line when quantity reaches zero", () => {
    let state = reducer(undefined, addToCart({ product, size: "M", color: "Sage" }));
    state = reducer(state, addToCart({ product, size: "M", color: "Ivory" }));
    expect(state.items).toHaveLength(2);

    state = reducer(state, setCartQuantity({ lineKey: "12:M:Sage", quantity: 0 }));
    expect(state.items.map((item) => item.color)).toEqual(["Ivory"]);

    state = reducer(state, removeFromCart("12:M:Ivory"));
    expect(state.items).toHaveLength(0);
  });
});
