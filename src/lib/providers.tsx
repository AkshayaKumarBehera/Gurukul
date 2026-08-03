"use client";

import { useState } from "react";
import { Provider as ReduxProvider } from "react-redux";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ThemeProvider } from "next-themes";
import { TooltipProvider } from "@/components/ui/tooltip";
import { Toaster } from "@/components/ui/sonner";
import { makeStore } from "@/store/store";
import { AuthBootstrap } from "@/features/auth/auth-bootstrap";

/**
 * One Redux store and one React Query client per browser session, created
 * via useState's lazy initializer (called exactly once, unlike a ref
 * mutated during render) so Next.js's server-rendered first pass never
 * leaks state between requests.
 */
export function Providers({ children }: { children: React.ReactNode }) {
  const [store] = useState(() => makeStore());

  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 60 * 1000,
            refetchOnWindowFocus: false,
          },
        },
      })
  );

  return (
    <ReduxProvider store={store}>
      <QueryClientProvider client={queryClient}>
        <ThemeProvider attribute="class" defaultTheme="system" enableSystem disableTransitionOnChange>
          <TooltipProvider delay={200}>
            <AuthBootstrap />
            {children}
            <Toaster />
          </TooltipProvider>
        </ThemeProvider>
      </QueryClientProvider>
    </ReduxProvider>
  );
}
