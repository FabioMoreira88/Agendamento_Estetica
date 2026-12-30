import { ActivityIndicator, Pressable } from "react-native";
import { radius, TOUCH, type Theme } from "@/theme";
import { Text } from "./text";
import { themedStyles, useTheme } from "./theme-provider";

type Variant = "primary" | "outline" | "danger" | "link";

const inks = (colors: Theme["colors"]): Record<Variant, string> => ({
  primary: colors.onPrimary,
  outline: colors.text,
  danger: colors.onPrimary,
  link: colors.primary,
});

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
  const styles = useStyles();
  const ink = inks(useTheme().colors)[variant];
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
        <ActivityIndicator color={ink} accessibilityLabel="Aguarde" />
      ) : (
        <Text variant="strong" style={[styles.label, { color: ink }]}>
          {children}
        </Text>
      )}
    </Pressable>
  );
}

const useStyles = themedStyles(({ colors }) => ({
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
}));
