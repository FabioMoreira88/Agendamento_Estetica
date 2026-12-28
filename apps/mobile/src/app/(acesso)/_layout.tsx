import { Stack } from "expo-router";
import { headerOptions } from "@/components/header-options";

export const unstable_settings = { initialRouteName: "entrar" };

export default function AccessLayout() {
  return (
    <Stack screenOptions={headerOptions}>
      <Stack.Screen name="entrar" options={{ headerShown: false }} />
      <Stack.Screen name="criar-conta" options={{ title: "Criar conta" }} />
      <Stack.Screen name="recuperar-senha" options={{ title: "Recuperar senha" }} />
    </Stack>
  );
}
