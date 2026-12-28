import { colors, fonts } from "@/theme";

export const headerOptions = {
  headerTintColor: colors.primary,
  headerTitleStyle: { fontFamily: fonts.semibold, color: colors.text },
  headerStyle: { backgroundColor: colors.canvas },
  headerShadowVisible: false,
  headerBackButtonDisplayMode: "minimal",
  contentStyle: { backgroundColor: colors.canvas },
} as const;
