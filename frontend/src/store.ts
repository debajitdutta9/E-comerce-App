import { configureStore } from "@reduxjs/toolkit";
import authReducer from "./authSlice";
import cartReducer from "./cartSlice";
import wishlistReducer from "./wishlistSlice";

export const store = configureStore({
  reducer: {
    auth: authReducer,
    cart: cartReducer,
    wishlist: wishlistReducer,
  },
});

if (typeof window !== "undefined") {
  store.subscribe(() => {
    const state = store.getState();
    try {
      localStorage.setItem("shopnest-cart", JSON.stringify(state.cart.items));
      localStorage.setItem("shopnest-wishlist", JSON.stringify(state.wishlist.products));
      if (state.auth.token && state.auth.user) {
        localStorage.setItem("shopnest-session", JSON.stringify(state.auth));
      } else {
        localStorage.removeItem("shopnest-session");
      }
    } catch (error) {
      console.error("Could not persist SHOPNEST shopping data.", error);
    }
  });
}

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
