import "@/lib/session";
import { Figtree_400Regular } from "@expo-google-fonts/figtree/400Regular";
import { Figtree_500Medium } from "@expo-google-fonts/figtree/500Medium";
import { Figtree_600SemiBold } from "@expo-google-fonts/figtree/600SemiBold";
import { focusManager, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useFonts } from "expo-font";
import { Stack } from "expo-router";
import * as SplashScreen from "expo-splash-screen";
import { StatusBar } from "expo-status-bar";
import { useEffect, useState } from "react";
import { AppState } from "react-native";
import { Button } from "@/components/button";
import { Notice } from "@/components/feedback";
import { Screen } from "@/components/screen";
import { SessionProvider, useSession } from "@/components/session-provider";
import { toProblem } from "@/lib/problem";
import { DEFAULT_THEME } from "@/theme";

SplashScreen.preventAutoHideAsync();

/** Só vale repetir sozinho o que pode dar certo depois, como uma queda de rede. */
const retry = (count: number, error: unknown) => {
  const { status } = toProblem(error);
  return count < 2 && (status === 0 || status >= 500);
};

export default function RootLayout() {
  const [queryClient] = useState(
    () => new QueryClient({ defaultOptions: { queries: { staleTime: 30_000, retry } } }),
  );
  const [fontsLoaded, fontsError] = useFonts({ Figtree_400Regular, Figtree_500Medium, Figtree_600SemiBold });

  // Ao voltar para o aplicativo, a recepção pode já ter respondido.
  useEffect(() => {
    const subscription = AppState.addEventListener("change", (state) => focusManager.setFocused(state === "active"));
    return () => subscription.remove();
  }, []);

  return (
    <QueryClientProvider client={queryClient}>
      <SessionProvider>
        <StatusBar style="dark" />
        <Routes ready={fontsLoaded || !!fontsError} />
      </SessionProvider>
    </QueryClientProvider>
  );
}

function Routes({ ready }: { ready: boolean }) {
  const { status, isClient, professional, retry: tryAgain } = useSession();
  const waiting = !ready || status === "loading";

  useEffect(() => {
    if (!waiting) SplashScreen.hideAsync();
  }, [waiting]);

  if (waiting) return null;
  if (status === "offline") {
    return (
      <Screen top>
        <Notice tone="danger">{toProblem(undefined).detail}</Notice>
        <Button onPress={tryAgain}>Tentar de novo</Button>
      </Screen>
    );
  }
  return (
    <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: DEFAULT_THEME.colors.canvas } }}>
      <Stack.Protected guard={status === "in" && isClient}>
        <Stack.Screen name="(cliente)" />
      </Stack.Protected>
      <Stack.Protected guard={status === "in" && !!professional}>
        <Stack.Screen name="profissional" />
      </Stack.Protected>
      <Stack.Protected guard={status === "in" && !isClient && !professional}>
        <Stack.Screen name="equipe" />
      </Stack.Protected>
      <Stack.Protected guard={status === "out"}>
        <Stack.Screen name="(acesso)" />
      </Stack.Protected>
    </Stack>
  );
}
