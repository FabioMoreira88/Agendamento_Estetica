import { Stack } from "expo-router";
import { headerOptions } from "@/components/header-options";

export const unstable_settings = { initialRouteName: "(abas)" };

export default function ProfessionalLayout() {
  return (
    <Stack screenOptions={headerOptions}>
      <Stack.Screen name="(abas)" options={{ headerShown: false, title: "Agenda" }} />
      <Stack.Screen name="atendimento/[id]" options={{ title: "Atendimento" }} />
      <Stack.Screen name="cliente/[id]" options={{ title: "Cliente" }} />
      <Stack.Screen name="ficha/[id]" options={{ title: "Ficha de saúde" }} />
      <Stack.Screen name="bloquear" options={{ title: "Bloquear agenda" }} />
      <Stack.Screen name="pagamentos" options={{ title: "Comissões pagas" }} />
      <Stack.Screen name="conta/dados" options={{ title: "Seus dados" }} />
      <Stack.Screen name="conta/senha" options={{ title: "Trocar senha" }} />
    </Stack>
  );
}
