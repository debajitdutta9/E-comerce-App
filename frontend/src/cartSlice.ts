import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { ApiCart, Product } from "./types";

export interface CartLine {
  product: Product;
  quantity: number;
  size?: string;
  color?: string;
}

export interface AddToCartPayload {
  product: Product;
  size?: string;
  color?: string;
}

function readCart(): CartLine[] {
  if (typeof localStorage === "undefined") return [];
  try {
    const stored = localStorage.getItem("shopnest-cart");
    if (!stored) return [];
    const value: unknown = JSON.parse(stored);
    if (!Array.isArray(value)) throw new Error("Saved cart must be an array.");
    return value as CartLine[];
  } catch (error) {
    console.warn("Could not restore the saved SHOPNEST cart.", error);
    return [];
  }
}

const cartSlice = createSlice({
  name: "cart",
  initialState: { items: readCart(), serverCart: null as ApiCart | null },
  reducers: {
    addToCart(state, action: PayloadAction<AddToCartPayload>) {
      const { product, size, color } = action.payload;
      const line = state.items.find((item) =>
        item.product.id === product.id && item.size === size && item.color === color);
      if (line) {
        line.quantity = Math.min(line.quantity + 1, product.stockQuantity);
      } else if (product.stockQuantity > 0) {
        state.items.push({ product, quantity: 1, size, color });
      }
    },
    setCartQuantity(state, action: PayloadAction<{ lineKey: string; quantity: number }>) {
      const line = state.items.find((item) => lineKey(item) === action.payload.lineKey);
      if (!line) return;
      if (action.payload.quantity < 1) {
        state.items = state.items.filter((item) => lineKey(item) !== action.payload.lineKey);
      } else {
        line.quantity = Math.min(action.payload.quantity, line.product.stockQuantity);
      }
    },
    removeFromCart(state, action: PayloadAction<string>) {
      state.items = state.items.filter((item) => lineKey(item) !== action.payload);
    },
    clearCart(state) {
      state.items = [];
    },
    setServerCart(state, action: PayloadAction<ApiCart | null>) {
      state.serverCart = action.payload;
    },
  },
});

export function lineKey(item: Pick<CartLine, "product" | "size" | "color">): string {
  return `${item.product.id}:${item.size ?? ""}:${item.color ?? ""}`;
}

export const { addToCart, setCartQuantity, removeFromCart, clearCart, setServerCart } = cartSlice.actions;
export default cartSlice.reducer;
