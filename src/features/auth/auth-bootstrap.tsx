"use client";

import { useEffect } from "react";
import { useAppDispatch } from "@/store/hooks";
import { signInSuccess, bootstrapFinished } from "@/store/slices/auth-slice";
import { tokenStore } from "@/lib/token-store";
import { fetchCurrentUser } from "./api";

/**
 * Runs once on first client render. A page refresh loses the Redux store
 * but not the tokens in localStorage — this exchanges a still-valid access
 * (or refresh) token for the current user via GET /auth/me so the session
 * survives a reload instead of silently dropping back to "logged out".
 */
export function AuthBootstrap() {
  const dispatch = useAppDispatch();

  useEffect(() => {
    let cancelled = false;

    async function bootstrap() {
      if (!tokenStore.getAccessToken() && !tokenStore.getRefreshToken()) {
        if (!cancelled) dispatch(bootstrapFinished());
        return;
      }
      try {
        const user = await fetchCurrentUser();
        // Re-mirror roles into the cookie here too: it's how the app stays
        // consistent if the cookie expired/was cleared independently of the
        // localStorage tokens (different storage, different lifetimes) —
        // this is the only other place a session gets (re)confirmed.
        tokenStore.setRoles(user.roles);
        if (!cancelled) dispatch(signInSuccess(user));
      } catch {
        tokenStore.clear();
      } finally {
        if (!cancelled) dispatch(bootstrapFinished());
      }
    }

    bootstrap();
    return () => {
      cancelled = true;
    };
  }, [dispatch]);

  return null;
}
