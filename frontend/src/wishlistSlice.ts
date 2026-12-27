import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { Product } from "./types";

function readWishlist(): Product[] {
  if (typeof localStorage === "undefined") return [];
  try {
    const stored = localStorage.getItem("shopnest-wishlist");
    if (!stored) return [];
    const value: unknown = JSON.parse(stored);
    if (!Array.isArray(value)) throw new Error("Saved wishlist must be an array.");
    return value as Product[];
  } catch (error) {
    console.warn("Could not restore the saved SHOPNEST wishlist.", error);
    return [];
  }
}

const wishlistSlice = createSlice({
  name: "wishlist",
  initialState: { products: readWishlist(), serverProducts: null as Product[] | null },
  reducers: {
    toggleWishlist(state, action: PayloadAction<Product>) {
      const index = state.products.findIndex((product) => product.id === action.payload.id);
      if (index >= 0) {
        state.products.splice(index, 1);
      } else {
        state.products.push(action.payload);
      }
    },
    setServerWishlist(state, action: PayloadAction<Product[] | null>) {
      state.serverProducts = action.payload;
    },
    clearWishlist(state) {
      state.products = [];
    },
  },
});

export const { toggleWishlist, setServerWishlist, clearWishlist } = wishlistSlice.actions;
export default wishlistSlice.reducer;
