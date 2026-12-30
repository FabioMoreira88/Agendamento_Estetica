import { Stack } from "expo-router";
import type { ReactNode } from "react";
import { fonts } from "@/theme";
import { useTheme } from "./theme-provider";

/** Telas empilhadas com o cabeçalho na cor da unidade. */
export function ThemedStack({ children }: { children: ReactNode }) {
  const { colors } = useTheme();
  return (
    <Stack
      screenOptions={{
        headerTintColor: colors.primary,
        headerTitleStyle: { fontFamily: fonts.semibold, color: colors.text },
        headerStyle: { backgroundColor: colors.canvas },
        headerShadowVisible: false,
        headerBackButtonDisplayMode: "minimal",
        contentStyle: { backgroundColor: colors.canvas },
      }}
    >
      {children}
    </Stack>
  );
}
