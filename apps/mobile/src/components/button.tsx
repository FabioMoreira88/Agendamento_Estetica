import { ActivityIndicator, Pressable, StyleSheet } from "react-native";
import { colors, radius, TOUCH } from "@/theme";
import { Text } from "./text";

type Variant = "primary" | "outline" | "danger" | "link";

const INK: Record<Variant, string> = {
  primary: colors.onPrimary,
  outline: colors.text,
  danger: colors.onPrimary,
  link: colors.primary,
};

export function Button({
  children,
  onPress,
  variant = "primary",
  disabled,
  busy,
}: {
  children: string;
  onPress: () => void;
  variant?: Variant;
  disabled?: boolean;
  busy?: boolean;
}) {
  const blocked = disabled || busy;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityState={{ disabled: blocked, busy }}
      disabled={blocked}
      onPress={onPress}
      style={({ pressed }) => [styles.base, styles[variant], (pressed || disabled) && styles.faded]}
    >
      {busy ? (
        <ActivityIndicator color={INK[variant]} accessibilityLabel="Aguarde" />
      ) : (
        <Text variant="strong" style={[styles.label, { color: INK[variant] }]}>
          {children}
        </Text>
      )}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  base: {
    minHeight: TOUCH,
    borderRadius: radius,
    paddingHorizontal: 20,
    paddingVertical: 10,
    alignItems: "center",
    justifyContent: "center",
  },
  primary: { backgroundColor: colors.primary },
  outline: { backgroundColor: colors.card, borderWidth: 1, borderColor: colors.input },
  danger: { backgroundColor: colors.danger },
  link: { paddingHorizontal: 4 },
  faded: { opacity: 0.55 },
  label: { textAlign: "center" },
});
