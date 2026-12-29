"use client";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useState } from "react";
import { Toaster } from "sonner";
import { toProblem } from "@/lib/problem";
import { useTheme } from "@/lib/theme";

export function Providers({ children }: { children: React.ReactNode }) {
  const theme = useTheme();
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            staleTime: 30_000,
            // Só vale tentar de novo quando o servidor falhou, não quando ele recusou a chamada.
            retry: (count, error) => count < 2 && toProblem(error).code === "INTERNAL_ERROR",
          },
        },
      }),
  );

  return (
    <QueryClientProvider client={queryClient}>
      {children}
      <Toaster
        theme={theme === "escuro" ? "dark" : "light"}
        position="bottom-right"
        richColors
        closeButton
        containerAriaLabel="Avisos"
      />
    </QueryClientProvider>
  );
}
