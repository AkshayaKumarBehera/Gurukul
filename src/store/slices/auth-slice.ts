import { createSlice, type PayloadAction } from "@reduxjs/toolkit";
import type { AuthUser } from "@/lib/mappers";

interface AuthState {
  user: AuthUser | null;
  status: "idle" | "authenticating" | "authenticated" | "error";
  error: string | null;
  /** True while GET /auth/me is rehydrating the session on first load. */
  bootstrapping: boolean;
}

const initialState: AuthState = {
  user: null,
  status: "idle",
  error: null,
  bootstrapping: true,
};

const authSlice = createSlice({
  name: "auth",
  initialState,
  reducers: {
    signInStart(state) {
      state.status = "authenticating";
      state.error = null;
    },
    signInSuccess(state, action: PayloadAction<AuthUser>) {
      state.status = "authenticated";
      state.user = action.payload;
    },
    signInFailure(state, action: PayloadAction<string>) {
      state.status = "error";
      state.error = action.payload;
    },
    signOut(state) {
      state.user = null;
      state.status = "idle";
      state.error = null;
    },
    bootstrapFinished(state) {
      state.bootstrapping = false;
    },
  },
});

export const { signInStart, signInSuccess, signInFailure, signOut, bootstrapFinished } =
  authSlice.actions;
export default authSlice.reducer;
