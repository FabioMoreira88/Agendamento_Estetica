import { Stack } from "expo-router";
import { ThemedStack } from "@/components/themed-stack";

export const unstable_settings = { initialRouteName: "entrar" };

export default function AccessLayout() {
  return (
    <ThemedStack>
      <Stack.Screen name="entrar" options={{ headerShown: false }} />
      <Stack.Screen name="criar-conta" options={{ title: "Criar conta" }} />
      <Stack.Screen name="recuperar-senha" options={{ title: "Recuperar senha" }} />
    </ThemedStack>
  );
}
