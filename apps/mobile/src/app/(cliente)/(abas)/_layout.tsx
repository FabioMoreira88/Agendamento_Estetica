import Ionicons from "@expo/vector-icons/Ionicons";
import { Tabs } from "expo-router/js-tabs";
import type { ComponentProps } from "react";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { colors, fonts } from "@/theme";

const TABS: { name: string; title: string; icon: ComponentProps<typeof Ionicons>["name"] }[] = [
  { name: "index", title: "Início", icon: "calendar-outline" },
  { name: "pacotes", title: "Pacotes", icon: "gift-outline" },
  { name: "pagamentos", title: "Pagamentos", icon: "receipt-outline" },
  { name: "perfil", title: "Perfil", icon: "person-outline" },
];

/** Cabe o ícone e o nome da aba, sem contar a barra do aparelho. */
const BAR_HEIGHT = 60;

export default function TabsLayout() {
  const insets = useSafeAreaInsets();
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: colors.primary,
        tabBarInactiveTintColor: colors.muted,
        tabBarLabelStyle: { fontFamily: fonts.medium, fontSize: 12 },
        tabBarStyle: {
          height: BAR_HEIGHT + insets.bottom,
          paddingTop: 4,
          backgroundColor: colors.card,
          borderTopColor: colors.border,
        },
      }}
    >
      {TABS.map(({ name, title, icon }) => (
        <Tabs.Screen
          key={name}
          name={name}
          options={{
            title,
            tabBarIcon: ({ color, size }) => <Ionicons name={icon} color={color as string} size={size} />,
          }}
        />
      ))}
    </Tabs>
  );
}
