import Ionicons from "@expo/vector-icons/Ionicons";
import { useMutation } from "@tanstack/react-query";
import { useRouter, type Href } from "expo-router";
import type { ComponentProps } from "react";
import { Pressable, View } from "react-native";
import { Button } from "./button";
import { Screen } from "./screen";
import { useSession } from "./session-provider";
import { Text } from "./text";
import { radius, TOUCH } from "@/theme";
import { themedStyles, useTheme } from "./theme-provider";

export type AccountLink = { href: Href; label: string; icon: ComponentProps<typeof Ionicons>["name"] };

export function AccountMenu({ links }: { links: AccountLink[] }) {
  const styles = useStyles();
  const { colors } = useTheme();
  const router = useRouter();
  const { profile, leave } = useSession();
  const exit = useMutation({ mutationFn: leave });
  return (
    <Screen top>
      <View style={styles.person}>
        <View style={styles.initial} aria-hidden>
          <Text variant="title" style={styles.letter}>
            {profile?.name.charAt(0).toUpperCase()}
          </Text>
        </View>
        <View style={styles.grow}>
          <Text variant="title">{profile?.name}</Text>
          <Text tone="muted">{profile?.email}</Text>
        </View>
      </View>
      <View style={styles.list}>
        {links.map(({ href, label, icon }, index) => (
          <Pressable
            key={label}
            accessibilityRole="link"
            onPress={() => router.push(href)}
            style={({ pressed }) => [styles.link, index > 0 && styles.divided, pressed && styles.pressed]}
          >
            <View style={styles.icon}>
              <Ionicons name={icon} size={20} color={colors.primary} />
            </View>
            <Text style={styles.grow}>{label}</Text>
            <Ionicons name="chevron-forward" size={18} color={colors.muted} />
          </Pressable>
        ))}
      </View>
      <Button variant="outline" busy={exit.isPending} onPress={() => exit.mutate()}>
        Sair
      </Button>
    </Screen>
  );
}

const useStyles = themedStyles(({ colors }) => ({
  person: { flexDirection: "row", alignItems: "center", gap: 14 },
  initial: {
    width: 60,
    height: 60,
    borderRadius: 30,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.primary,
  },
  letter: { color: colors.onPrimary },
  grow: { flex: 1 },
  icon: {
    width: 36,
    height: 36,
    borderRadius: 10,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: colors.secondary,
  },
  list: {
    backgroundColor: colors.card,
    borderRadius: radius,
    borderWidth: 1,
    borderColor: colors.border,
    overflow: "hidden",
  },
  link: {
    minHeight: TOUCH + 10,
    paddingHorizontal: 16,
    flexDirection: "row",
    alignItems: "center",
    gap: 12,
  },
  divided: { borderTopWidth: 1, borderColor: colors.border },
  pressed: { backgroundColor: colors.secondary },
}));
