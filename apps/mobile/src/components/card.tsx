import type { ReactNode } from "react";
import { Pressable, View } from "react-native";
import type { Tone } from "@/lib/booking";
import { radius, type Theme } from "@/theme";
import { Text } from "./text";
import { themedStyles, useTheme } from "./theme-provider";

export function Card({ children, onPress, label }: { children: ReactNode; onPress?: () => void; label?: string }) {
  const styles = useStyles();
  if (!onPress) return <View style={styles.card}>{children}</View>;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={label}
      onPress={onPress}
      style={({ pressed }) => [styles.card, pressed && styles.pressed]}
    >
      {children}
    </Pressable>
  );
}

/** Nome à esquerda e valor à direita. */
export function Row({ label, value, strong }: { label: string; value: string; strong?: boolean }) {
  const styles = useStyles();
  return (
    <View style={styles.row}>
      <Text variant={strong ? "strong" : "body"} tone={strong ? "text" : "muted"} style={styles.grow}>
        {label}
      </Text>
      <Text variant={strong ? "strong" : "body"} style={styles.value}>
        {value}
      </Text>
    </View>
  );
}

const badgeTones = (colors: Theme["colors"]): Record<Tone, { backgroundColor: string; color: string }> => ({
  good: { backgroundColor: "#e3f1ea", color: colors.success },
  waiting: { backgroundColor: "#fbeed6", color: "#744a05" },
  bad: { backgroundColor: "#fbe7e6", color: colors.danger },
  neutral: { backgroundColor: colors.secondary, color: colors.onSecondary },
});

export function Badge({ children, tone }: { children: string; tone: Tone }) {
  const styles = useStyles();
  const { backgroundColor, color } = badgeTones(useTheme().colors)[tone];
  return (
    <View style={[styles.badge, { backgroundColor }]}>
      <Text variant="small" style={{ color }}>
        {children}
      </Text>
    </View>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  card: {
    backgroundColor: colors.card,
    borderRadius: radius,
    borderWidth: 1,
    borderColor: colors.border,
    padding: 16,
    gap: 8,
  },
  pressed: { backgroundColor: colors.secondary },
  row: { flexDirection: "row", gap: 16, justifyContent: "space-between" },
  grow: { flex: 1 },
  value: { textAlign: "right", flexShrink: 1 },
  badge: { alignSelf: "flex-start", borderRadius: 999, paddingHorizontal: 10, paddingVertical: 3 },
}));
