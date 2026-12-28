import Ionicons from "@expo/vector-icons/Ionicons";
import { useMutation } from "@tanstack/react-query";
import { useRouter, type Href } from "expo-router";
import { Pressable, StyleSheet, View } from "react-native";
import { Button } from "@/components/button";
import { Screen } from "@/components/screen";
import { useSession } from "@/components/session-provider";
import { Text } from "@/components/text";
import { colors, radius, TOUCH } from "@/theme";

const LINKS: { href: Href; label: string }[] = [
  { href: "/conta/dados", label: "Seus dados" },
  { href: "/conta/senha", label: "Trocar senha" },
  { href: "/conta/avisos", label: "Avisos" },
  { href: "/conta/termos", label: "Termos" },
  { href: "/conta/excluir", label: "Excluir conta" },
];

export default function ProfileScreen() {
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
        {LINKS.map(({ href, label }, index) => (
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
