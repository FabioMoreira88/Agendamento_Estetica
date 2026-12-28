import Ionicons from "@expo/vector-icons/Ionicons";
import { useMutation } from "@tanstack/react-query";
import { useRouter, type Href } from "expo-router";
import { Pressable, StyleSheet, View } from "react-native";
import { Button } from "./button";
import { Screen } from "./screen";
import { useSession } from "./session-provider";
import { Text } from "./text";
import { colors, radius, TOUCH } from "@/theme";

export function AccountMenu({ links }: { links: { href: Href; label: string }[] }) {
  const router = useRouter();
  const { profile, leave } = useSession();
  const exit = useMutation({ mutationFn: leave });
  return (
    <Screen top>
      <View>
        <Text variant="title">{profile?.name}</Text>
        <Text tone="muted">{profile?.email}</Text>
      </View>
      <View style={styles.list}>
        {links.map(({ href, label }, index) => (
          <Pressable
            key={label}
            accessibilityRole="link"
            onPress={() => router.push(href)}
            style={({ pressed }) => [styles.link, index > 0 && styles.divided, pressed && styles.pressed]}
          >
            <Text>{label}</Text>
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

const styles = StyleSheet.create({
  list: {
    backgroundColor: colors.card,
    borderRadius: radius,
    borderWidth: 1,
    borderColor: colors.border,
    overflow: "hidden",
  },
  link: {
    minHeight: TOUCH + 4,
    paddingHorizontal: 16,
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
  },
  divided: { borderTopWidth: 1, borderColor: colors.border },
  pressed: { backgroundColor: colors.secondary },
});
