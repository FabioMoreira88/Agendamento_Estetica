import { StyleSheet, Text as NativeText, type TextProps } from "react-native";
import { fonts } from "@/theme";
import { useTheme } from "./theme-provider";

type Variant = "title" | "heading" | "body" | "strong" | "small";

export function Text({
  variant = "body",
  tone = "text",
  style,
  ...props
}: TextProps & { variant?: Variant; tone?: "text" | "muted" | "primary" | "danger" }) {
  const { colors } = useTheme();
  return (
    <NativeText
      accessibilityRole={variant === "title" || variant === "heading" ? "header" : undefined}
      style={[styles[variant], { color: colors[tone] }, style]}
      {...props}
    />
  );
}

const styles = StyleSheet.create({
  title: { fontFamily: fonts.semibold, fontSize: 26, lineHeight: 32 },
  heading: { fontFamily: fonts.semibold, fontSize: 18, lineHeight: 24 },
  body: { fontFamily: fonts.regular, fontSize: 16, lineHeight: 23 },
  strong: { fontFamily: fonts.medium, fontSize: 16, lineHeight: 23 },
  small: { fontFamily: fonts.regular, fontSize: 14, lineHeight: 20 },
});
