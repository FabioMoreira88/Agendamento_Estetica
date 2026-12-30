import { Stack } from "expo-router";
import { BookingDraftProvider } from "@/components/booking-draft";
import { PushWatcher } from "@/components/push-watcher";
import { ThemeProvider } from "@/components/theme-provider";
import { ThemedStack } from "@/components/themed-stack";

export const unstable_settings = { initialRouteName: "(abas)" };

export default function ClientLayout() {
  return (
    <BookingDraftProvider>
      <ThemeProvider>
        <PushWatcher />
        <ThemedStack>
          <Stack.Screen name="(abas)" options={{ headerShown: false, title: "Início" }} />
          <Stack.Screen name="agendar/index" options={{ title: "Escolha os serviços" }} />
          <Stack.Screen name="agendar/horario" options={{ title: "Escolha o horário" }} />
          <Stack.Screen name="agendar/confirmar" options={{ title: "Confira o pedido" }} />
          <Stack.Screen name="horario/[id]/index" options={{ title: "Seu horário" }} />
          <Stack.Screen name="horario/[id]/remarcar" options={{ title: "Remarcar" }} />
          <Stack.Screen name="historico" options={{ title: "Histórico" }} />
          <Stack.Screen name="conta/dados" options={{ title: "Seus dados" }} />
          <Stack.Screen name="conta/senha" options={{ title: "Trocar senha" }} />
          <Stack.Screen name="conta/avisos" options={{ title: "Avisos" }} />
          <Stack.Screen name="conta/termos" options={{ title: "Termos" }} />
          <Stack.Screen name="conta/excluir" options={{ title: "Excluir conta" }} />
        </ThemedStack>
      </ThemeProvider>
    </BookingDraftProvider>
  );
}
