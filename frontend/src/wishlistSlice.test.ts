// Runtime validation coverage for: saved-product wishlist behavior.
import { describe, expect, it } from "vitest";
import reducer, { toggleWishlist } from "./wishlistSlice";
import type { Product } from "./types";

const product: Product = {
  id: 21,
  name: "Soft throw",
  slug: "soft-throw",
  description: "A comfortable home layer.",
  sku: "SN-021",
  brand: "SHOPNEST",
  brandSlug: "shopnest",
  category: "Home & Kitchen",
  categorySlug: "home-kitchen",
  imageUrl: "https://images.example.test/throw.jpg",
  price: 1400,
  discountPrice: null,
  stockQuantity: 8,
  rating: 4.2,
  reviewCount: 6,
  sizes: [],
  colors: [],
  specifications: {},
  featured: false,
  bestSeller: false,
};

describe("wishlist interactions", () => {
  it("adds a product once and removes it on the next toggle", () => {
    let state = reducer(undefined, toggleWishlist(product));
    expect(state.products.map((item) => item.id)).toEqual([21]);

    state = reducer(state, toggleWishlist(product));
    expect(state.products).toEqual([]);
  });
});
