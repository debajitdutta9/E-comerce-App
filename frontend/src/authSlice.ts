import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { AuthSession, User } from "./types";

interface AuthState {
  token: string | null;
  user: User | null;
}

function readSession(): AuthState {
  try {
    const stored = localStorage.getItem("shopnest-session");
    if (!stored) return { token: null, user: null };
    const session: AuthSession = JSON.parse(stored) as AuthSession;
    if (!session.token || !session.user?.id) throw new Error("Saved session is incomplete.");
    return { token: session.token, user: session.user };
  } catch (error) {
    console.warn("Could not restore the SHOPNEST sign-in session.", error);
    return { token: null, user: null };
  }
}

const authSlice = createSlice({
  name: "auth",
  initialState: readSession(),
  reducers: {
    setSession(_state, action: PayloadAction<AuthSession>) {
      return { token: action.payload.token, user: action.payload.user };
    },
    updateUser(state, action: PayloadAction<User>) {
      state.user = action.payload;
    },
    clearSession() {
      return { token: null, user: null };
    },
  },
});

export const { setSession, updateUser, clearSession } = authSlice.actions;
export default authSlice.reducer;
